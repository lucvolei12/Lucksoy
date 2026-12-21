package com.lucksoy.assistant

import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineAssistantEngineTest {
    private val nova = AgentCatalog.all.last()

    @Test
    fun answersGreetingsWithoutNetwork() {
        val answer = OfflineAssistantEngine.reply("Olá!", nova, emptyList(), emptyList())
        assertTrue(answer.contains("modo local"))
    }

    @Test
    fun evaluatesArithmeticWithOperatorPrecedence() {
        val answer = OfflineAssistantEngine.reply("Quanto é 2 + 3 * 4?", nova, emptyList(), emptyList())
        assertTrue(answer.contains("14"))
    }

    @Test
    fun reportsItsLimitInsteadOfInventingOpenAnswers() {
        val answer = OfflineAssistantEngine.reply("Me explique a teoria da relatividade", nova, emptyList(), emptyList())
        assertTrue(answer.contains("não contém um modelo de linguagem grande"))
    }

    @Test
    fun reportsSavedMemoryWhenAsked() {
        val answer = OfflineAssistantEngine.reply(
            "O que você sabe sobre mim?",
            nova,
            emptyList(),
            listOf("Gosto de respostas curtas")
        )
        assertTrue(answer.contains("Gosto de respostas curtas"))
    }
}
