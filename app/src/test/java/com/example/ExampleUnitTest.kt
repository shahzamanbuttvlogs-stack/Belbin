package com.example

import com.example.model.MeetingStep
import com.example.model.TeamRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun teamRoles_containAllSixBelbinMembersAndFormats() {
        assertEquals(6, TeamRole.entries.size)
        assertTrue(TeamRole.ALI.systemInstruction.contains("Boss, aaj ka sab se zaroori kaam yeh hai:"))
        assertTrue(TeamRole.SARA.systemInstruction.contains("Boss, yeh opportunity miss na karein! 🔥"))
        assertTrue(TeamRole.BILAL.systemInstruction.contains("Deadline:"))
        assertTrue(TeamRole.MUNSHI.systemInstruction.contains("Hisab clear hai, Boss!"))
        assertTrue(TeamRole.ZARA.systemInstruction.contains("Boss, yeh idea chalega! 🌱"))
        assertTrue(TeamRole.USTAD.systemInstruction.contains("Chalo, kaam par lago."))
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
}
