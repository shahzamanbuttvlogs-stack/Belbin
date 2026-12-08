package com.example

import com.example.model.ChatCapabilitiesConfig
import com.example.model.MeetingStep
import com.example.model.TeamRole
import com.example.model.WebSource
import com.example.model.WebSourceSerializer
import com.example.util.MathEvaluator
import com.example.voice.voiceProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun teamRoles_containAllSixBelbinMembersFormatsAndFollowUps() {
        assertEquals(6, TeamRole.entries.size)
        TeamRole.entries.forEach { role ->
            assertTrue("${role.name} starterPrompts empty", role.starterPrompts.isNotEmpty())
            assertTrue("${role.name} followUpPrompts empty", role.followUpPrompts.isNotEmpty())
        }
        assertTrue(TeamRole.ALI.systemInstruction.contains("Boss, aaj ka sab se zaroori kaam yeh hai:"))
        assertTrue(TeamRole.SARA.systemInstruction.contains("Boss, yeh opportunity miss na karein! 🔥"))
        assertTrue(TeamRole.BILAL.systemInstruction.contains("Deadline:"))
        assertTrue(TeamRole.MUNSHI.systemInstruction.contains("Hisab clear hai, Boss!"))
        assertTrue(TeamRole.ZARA.systemInstruction.contains("Boss, yeh idea chalega! 🌱"))
        assertTrue(TeamRole.USTAD.systemInstruction.contains("Chalo, kaam par lago."))
    }

    @Test
    fun teamRoles_eachHaveDistinctVoiceProfileForLiveMeeting() {
        val profiles = TeamRole.entries.map { it.voiceProfile() }.toSet()
        assertEquals(TeamRole.entries.size, profiles.size)
        profiles.forEach { p ->
            assertTrue(p.pitch in 0.7f..1.4f)
            assertTrue(p.speechRate in 0.8f..1.25f)
        }
    }

    @Test
    fun meetingSteps_coverAllSixBotsModeratedByBilal() {
        val steps = MeetingStep.entries
        assertEquals(7, steps.size)
        assertEquals(TeamRole.BILAL, steps.first().role)
        assertEquals(TeamRole.BILAL, steps.last().role)
        val coveredRoles = steps.map { it.role }.toSet()
        assertEquals(TeamRole.entries.toSet(), coveredRoles)
    }

    @Test
    fun mathEvaluator_handlesBusinessAndStudyFormulas() {
        val profit = MathEvaluator.evaluate("(2500 - 1650) / 2500 * 100").getOrThrow()
        assertEquals(34.0, profit, 0.001)

        val fiverrNet = MathEvaluator.evaluate("50 * 0.80 * 278").getOrThrow()
        assertEquals(11120.0, fiverrNet, 0.001)

        val sqrtCalc = MathEvaluator.evaluate("sqrt(144) + 2^3").getOrThrow()
        assertEquals(20.0, sqrtCalc, 0.001)

        val percentSuffix = MathEvaluator.evaluate("5000 * 20%").getOrThrow()
        assertEquals(1000.0, percentSuffix, 0.001)

        val divByZero = MathEvaluator.evaluate("100 / 0")
        assertTrue(divByZero.isFailure)
    }

    @Test
    fun webSourceSerializer_roundTripsSourcesSafely() {
        assertNull(WebSourceSerializer.encode(emptyList()))
        assertTrue(WebSourceSerializer.decode(null).isEmpty())

        val input = listOf(
            WebSource(title = "DigiSkills", url = "https://digiskills.pk", domain = "digiskills.pk"),
            WebSource(title = "State Bank", url = "https://www.sbp.org.pk", domain = "sbp.org.pk")
        )
        val encoded = WebSourceSerializer.encode(input)
        val decoded = WebSourceSerializer.decode(encoded)
        assertEquals(input, decoded)

        val defaultCaps = ChatCapabilitiesConfig()
        assertTrue(defaultCaps.liveWeb)
    }
}
