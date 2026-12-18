package com.kala.lunar.domain.ai

import com.kala.lunar.domain.astronomy.MeeusLunarCalculator
import com.kala.lunar.domain.cycle.AdaptiveCyclePredictor
import com.kala.lunar.domain.model.ClotSize
import com.kala.lunar.domain.model.ContextProfile
import com.kala.lunar.domain.model.CycleRecord
import com.kala.lunar.domain.model.ProposedActionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class LocalNlpParserTest {

    private val today = LocalDate.of(2026, 12, 18).toEpochDay()
    private val profile = ContextProfile()
    private val cycles = listOf(CycleRecord(id = 1, startEpochDay = today - 28))
    private val pred = AdaptiveCyclePredictor.predict(cycles, emptyList(), profile, today)
    private val lunar = MeeusLunarCalculator.calculateForDate(today)

    @Test
    fun `parses yesterday cramps vs bleeding started tonight into Day 1 today`() {
        val resp = LocalNlpParser.parseAndRespond(
            query = "She had cramps yesterday, bleeding actually started tonight",
            todayEpochDay = today,
            prediction = pred,
            todayLog = null,
            profile = profile,
            lunar = lunar
        )
        val action = resp.proposedAction
        assertNotNull(action)
        assertEquals(ProposedActionType.LOG_DAY_ONE_AND_SYMPTOMS, action!!.actionType)
        assertTrue(action.markDayOne)
        assertEquals(today, action.targetEpochDay)
    }

    @Test
    fun `parses clots and low energy accurately`() {
        val resp = LocalNlpParser.parseAndRespond(
            query = "Feeling low energy and had 2 small clots today",
            todayEpochDay = today,
            prediction = pred,
            todayLog = null,
            profile = profile,
            lunar = lunar
        )
        val action = resp.proposedAction
        assertNotNull(action)
        assertEquals(2, action!!.clotCount)
        assertEquals(ClotSize.SMALL, action.clotSize)
        assertEquals(2, action.energyLevel)
    }

    @Test
    fun `advice query generates personalized suggestions without mutation action`() {
        val resp = LocalNlpParser.parseAndRespond(
            query = "What special thing should I do for her tonight?",
            todayEpochDay = today,
            prediction = pred,
            todayLog = null,
            profile = profile,
            lunar = lunar
        )
        assertNull(resp.proposedAction)
        assertTrue(resp.replyText.contains("Best things tonight"))
    }
}
