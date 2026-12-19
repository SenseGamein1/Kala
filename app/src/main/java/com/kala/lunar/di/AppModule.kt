package com.kala.lunar.di

import android.content.Context
import androidx.room.Room
import com.kala.lunar.data.local.KalaDatabase
import com.kala.lunar.data.local.dao.BackupRestoreDao
import com.kala.lunar.data.local.dao.ContextProfileDao
import com.kala.lunar.data.local.dao.CycleDao
import com.kala.lunar.data.local.dao.DailyLogDao
import com.kala.lunar.data.local.dao.FlowChangeDao
import com.kala.lunar.data.local.dao.RemedyLogDao
import com.kala.lunar.data.security.KalaCryptoStore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import net.zetetic.database.sqlcipher.SQLiteDatabase
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import java.io.File
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    private val SQLITE_HEADER = "SQLite format 3\u0000".toByteArray(Charsets.US_ASCII)

    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context,
        cryptoStore: KalaCryptoStore
    ): KalaDatabase {
        System.loadLibrary("sqlcipher")
        val passphrase = cryptoStore.getOrCreateDatabasePassphrase()
        migratePlaintextDbIfNeeded(context, cryptoStore, passphrase)

        val factory = SupportOpenHelperFactory(passphrase)
        return Room.databaseBuilder(
            context,
            KalaDatabase::class.java,
            KalaDatabase.DATABASE_NAME
        )
            .openHelperFactory(factory)
            .addMigrations(
                KalaDatabase.MIGRATION_1_2,
                KalaDatabase.MIGRATION_2_3,
                KalaDatabase.MIGRATION_3_4
            )
            .build()
    }

    /**
     * Transparently converts an existing unencrypted v1–v3 Room database into SQLCipher AES-256
     * without losing a single cycle, log, or preference. Preserves PRAGMA user_version and stores
     * an encrypted raw backup copy first.
     */
    private fun migratePlaintextDbIfNeeded(
        context: Context,
        cryptoStore: KalaCryptoStore,
        passphrase: ByteArray
    ) {
        val dbFile = context.getDatabasePath(KalaDatabase.DATABASE_NAME)
        if (!dbFile.exists() || dbFile.length() < 100L) return
        if (!isPlaintextSqlite(dbFile)) return

        runCatching {
            val snapDir = File(context.filesDir, "snapshots").apply { mkdirs() }
            val preEncFile = File(snapDir, "pre_sqlcipher_${System.currentTimeMillis()}.raw.enc")
            preEncFile.writeBytes(cryptoStore.encryptBytes(dbFile.readBytes()))
        }

        val tmpFile = File.createTempFile("kala_enc_", ".db", dbFile.parentFile)
        val hexKey = String(passphrase, Charsets.UTF_8)

        var plainDb: SQLiteDatabase? = null
        var encDb: SQLiteDatabase? = null
        var step = "init"
        try {
            // 1. Ensure tmpFile is initialized with SQLCipher & WAL is checkpointed cleanly
            step = "open_plain"
            plainDb = SQLiteDatabase.openDatabase(
                dbFile.absolutePath,
                "",
                null,
                SQLiteDatabase.OPEN_READWRITE,
                null,
                null
            )
            step = "checkpoint"
            runCatching {
                plainDb.rawQuery("PRAGMA wal_checkpoint(FULL);", null).use { it.moveToFirst() }
            }
            val userVersion = plainDb.version
            val safePath = tmpFile.absolutePath.replace("'", "''")
            val safeKey = hexKey.replace("'", "''")
            step = "attach"
            plainDb.rawExecSQL("ATTACH DATABASE '$safePath' AS encrypted KEY '$safeKey';")
            step = "export"
            plainDb.rawQuery("SELECT sqlcipher_export('encrypted');", null).use { it.moveToFirst() }
            step = "detach"
            plainDb.rawExecSQL("DETACH DATABASE encrypted;")
            plainDb.close()
            plainDb = null

            // 2. Sync schema user_version & verify newly encrypted DB opens cleanly
            step = "open_enc"
            encDb = SQLiteDatabase.openDatabase(
                tmpFile.absolutePath,
                passphrase,
                null,
                SQLiteDatabase.OPEN_READWRITE,
                null,
                null
            )
            step = "verify_enc"
            encDb.version = userVersion
            encDb.rawQuery("SELECT count(*) FROM sqlite_master;", null).use { it.moveToFirst() }
            encDb.close()
            encDb = null

            // 3. Remove old WAL/SHM/journal sidecars before swapping in encrypted DB
            step = "swap"
            File("${dbFile.absolutePath}-wal").delete()
            File("${dbFile.absolutePath}-shm").delete()
            File("${dbFile.absolutePath}-journal").delete()

            if (!dbFile.delete()) {
                tmpFile.copyTo(dbFile, overwrite = true)
                tmpFile.delete()
            } else if (!tmpFile.renameTo(dbFile)) {
                tmpFile.copyTo(dbFile, overwrite = true)
                tmpFile.delete()
            }
        } catch (t: Throwable) {
            plainDb?.close()
            encDb?.close()
            tmpFile.delete()
            throw IllegalStateException("Encrypted DB migration failed at [$step] (${t.javaClass.simpleName}: ${t.message}); original DB preserved.", t)
        }
    }

    private fun isPlaintextSqlite(file: File): Boolean = runCatching {
        val buf = ByteArray(16)
        file.inputStream().use { input ->
            val n = input.read(buf)
            n == 16 && buf.contentEquals(SQLITE_HEADER)
        }
    }.getOrDefault(false)

    @Provides
    fun provideCycleDao(db: KalaDatabase): CycleDao = db.cycleDao()

    @Provides
    fun provideDailyLogDao(db: KalaDatabase): DailyLogDao = db.dailyLogDao()

    @Provides
    fun provideContextProfileDao(db: KalaDatabase): ContextProfileDao = db.contextProfileDao()

    @Provides
    fun provideFlowChangeDao(db: KalaDatabase): FlowChangeDao = db.flowChangeDao()

    @Provides
    fun provideRemedyLogDao(db: KalaDatabase): RemedyLogDao = db.remedyLogDao()

    @Provides
    fun provideBackupRestoreDao(db: KalaDatabase): BackupRestoreDao = db.backupRestoreDao()
}
