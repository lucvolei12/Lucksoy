package com.lucksoy.assistant

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AgentCatalogTest {
    @Test
    fun routesProgrammingRequestsToOtto() {
        assertEquals("Otto", AgentCatalog.choose("Me ajuda a programar em Kotlin").name)
    }

    @Test
    fun routesAppOpeningRequestsToLaunch() {
        assertEquals("Launch", AgentCatalog.choose("Quero abrir o WhatsApp").name)
    }

    @Test
    fun routesMusicRequestsToWaveEvenWithAccents() {
        assertEquals("Wave", AgentCatalog.choose("Quero ouvir música e ajustar o áudio").name)
    }

    @Test
    fun routesUnmatchedRequestsToNova() {
        assertEquals("Nova", AgentCatalog.choose("Oi, tudo bem?").name)
    }

    @Test
    fun exposesExactlyTwentySpecialists() {
        assertEquals(20, AgentCatalog.all.size)
    }

    @Test
    fun groupsFiveAgentsInEachTeam() {
        assertEquals(4, AgentCatalog.all.map { it.group }.distinct().size)
        assertTrue(AgentCatalog.all.groupBy { it.group }.values.all { it.size == 5 })
    }
}
