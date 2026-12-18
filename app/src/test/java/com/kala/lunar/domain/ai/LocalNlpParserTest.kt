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
    fun `parses yesterday cramps vs bleeding started tonight into two coordinated actions`() {
        val resp = LocalNlpParser.parseAndRespond(
            query = "She had cramps yesterday, bleeding actually started tonight",
            todayEpochDay = today,
            prediction = pred,
            todayLog = null,
            profile = profile,
            lunar = lunar
        )
        assertEquals(2, resp.proposedActions.size)
        val preBleed = resp.proposedActions[0]
        assertEquals(ProposedActionType.LOG_PRE_BLEED_CRAMPS, preBleed.actionType)
        assertEquals(today - 1, preBleed.targetEpochDay)

        val dayOne = resp.proposedActions[1]
        assertEquals(ProposedActionType.LOG_DAY_ONE_AND_SYMPTOMS, dayOne.actionType)
        assertTrue(dayOne.markDayOne)
        assertEquals(today, dayOne.targetEpochDay)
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
        assertTrue(resp.replyText.contains("Today's state") || resp.replyText.contains("Cycle insight"))
    }

    @Test
    fun `context analyzer extracts exact age, NEET prep, distance and comforts`() {
        val parsed = ContextProfileAnalyzer.analyzeLocally(
            "She is 20 years old, preparing for NEET UG, long-distance right now, cycles lengthen under stress. Loves ginger tea, hates loud debates."
        )
        assertEquals(20, parsed.exactAge)
        assertEquals(com.kala.lunar.domain.model.CompanionDistance.LONG_DISTANCE, parsed.distance)
        assertTrue(parsed.lengthensUnderStress)
        assertTrue(parsed.lifestyleNotes.contains("NEET"))
        assertTrue(parsed.comfortFoodsAndDrinks.contains("Ginger", ignoreCase = true))
        assertTrue(parsed.thingsToAvoid.contains("Loud", ignoreCase = true))
    }

    @Test
    fun `nlp parser handles prediction shift and bleed end intents`() {
        val shiftResp = LocalNlpParser.parseAndRespond(
            query = "Push prediction 3 days due to exam stress",
            todayEpochDay = today,
            prediction = pred,
            todayLog = null,
            profile = profile,
            lunar = lunar
        )
        assertEquals(ProposedActionType.ADJUST_PREDICTION, shiftResp.proposedAction?.actionType)
        assertEquals(3, shiftResp.proposedAction?.predictionShiftDays)

        val endResp = LocalNlpParser.parseAndRespond(
            query = "Bleeding ended today",
            todayEpochDay = today,
            prediction = pred,
            todayLog = null,
            profile = profile,
            lunar = lunar
        )
        assertEquals(ProposedActionType.LOG_BLEED_END, endResp.proposedAction?.actionType)
        assertTrue(endResp.proposedAction?.markBleedEnd == true)
    }

    @Test
    fun `future date preview predicts phase, lunar tithi, feeling and actions`() {
        val futureDay = today + 14
        val futureLunar = MeeusLunarCalculator.calculateForDate(futureDay)
        val preview = CareKnowledgeEngine.buildFuturePreview(futureDay, pred, profile, futureLunar)
        assertEquals(futureDay, preview.targetEpochDay)
        assertTrue(preview.estimatedCycleDay in 1..45)
        assertTrue(preview.actions.isNotEmpty())
        assertTrue(preview.feeling.headline.isNotBlank())
    }
}
