package com.lucksoy.assistant

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.Normalizer
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Núcleo local leve da Lucksoy.
 * Não usa rede nem finge ser um LLM: resolve intenções simples no próprio aparelho
 * e informa claramente quando a pergunta exige um modelo generativo ou pesquisa.
 */
object OfflineAssistantEngine {
    private val ptBr = Locale("pt", "BR")

    fun reply(
        message: String,
        agent: Agent,
        history: List<ChatMessage>,
        memoryNotes: List<String>
    ): String {
        val normalized = normalize(message)
        if (normalized.isBlank()) return "Pode escrever ou falar o que você precisa."

        when {
            isGreeting(normalized) ->
                return "Oi! 💜 Estou funcionando no modo local da Lucksoy. Posso executar comandos do celular, guardar suas memórias, fazer contas e informar hora e data. O que vamos fazer?"

            containsAny(normalized, "que horas", "hora agora", "horario atual") -> {
                val time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm", ptBr))
                return "Agora são $time."
            }

            containsAny(normalized, "que dia", "qual a data", "data de hoje", "dia de hoje") -> {
                val date = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM 'de' yyyy", ptBr))
                return "Hoje é ${date.replaceFirstChar { it.uppercase(ptBr) }}."
            }

            containsAny(normalized, "quem e voce", "quem e a lucksoy", "o que e a lucksoy") ->
                return "Eu sou a Lucksoy, sua assistente pessoal para Android. Neste modo, meu núcleo é local: não envio suas conversas para APIs e não preciso de chave ou assinatura."

            containsAny(normalized, "o que voce pode fazer", "o que sabe fazer", "suas funcoes", "meus comandos") ->
                return capabilities()

            containsAny(normalized, "obrigado", "obrigada", "valeu", "agradeco") ->
                return "Por nada! 💜 Estou por aqui."

            containsAny(normalized, "tudo bem", "como voce esta", "como vai") ->
                return "Tudo certo por aqui, pronta para ajudar! E com você?"

            containsAny(normalized, "o que voce sabe sobre mim", "o que lembra sobre mim", "minhas memorias") -> {
                return if (memoryNotes.isEmpty()) {
                    "Ainda não há memórias salvas. Você pode dizer: “lembre que gosto de respostas curtas”."
                } else {
                    "Estas são as memórias salvas neste aparelho:\n" +
                        memoryNotes.takeLast(20).joinToString("\n") { "• $it" }
                }
            }

            containsAny(normalized, "o que eu falei antes", "qual foi minha ultima mensagem", "minha mensagem anterior") -> {
                val previous = history.lastOrNull { it.fromUser }?.text
                return previous?.let { "Sua mensagem anterior foi: “$it”" }
                    ?: "Ainda não tenho outra mensagem sua nesta conversa."
            }

            containsAny(normalized, "internet", "pesquisar na web", "noticias de hoje", "mais recente", "atualizado agora") ->
                return "Neste modo totalmente local eu não consulto a internet. Posso ajudar com comandos do aparelho, cálculos e informações salvas, mas não vou inventar notícias ou dados atuais."

            isMathRequest(normalized) -> {
                val result = calculate(normalized)
                if (result != null) return result
            }
        }

        val previousContext = history.lastOrNull { it.fromUser }?.text
        val contextLine = previousContext?.let { "\n\nTambém posso levar em conta sua mensagem anterior: “$it”" }.orEmpty()
        return buildString {
            append("O agente ${agent.name} (${agent.role}) identificou seu pedido. ")
            append("Nesta versão gratuita, meu núcleo de conversa ainda é básico e não contém um modelo de linguagem grande instalado. ")
            append("Não vou inventar uma resposta. Posso executar ações locais, cuidar das memórias, calcular expressões e responder hora/data. ")
            append("Para perguntas abertas, importe um modelo GGUF gratuito nas Configurações para ativar a conversa generativa totalmente no aparelho.")
            if (contextLine.isNotBlank()) append(contextLine)
        }
    }

    private fun capabilities() =
        "Posso fazer estas tarefas sem API paga:\n" +
            "• Abrir apps como YouTube, WhatsApp, Spotify e Configurações.\n" +
            "• Ajustar o volume e abrir câmera, discador, relógio e configurações.\n" +
            "• Preparar SMS e ligações para você revisar e confirmar.\n" +
            "• Criar alarmes e temporizadores no app Relógio.\n" +
            "• Guardar, consultar e apagar memórias locais.\n" +
            "• Fazer contas simples e informar hora e data.\n" +
            "• Ler respostas em voz alta pelo serviço de voz do Android."

    private fun isGreeting(text: String): Boolean =
        text.trimEnd('!', '.', '?', ',') in setOf("oi", "ola", "e ai", "opa", "bom dia", "boa tarde", "boa noite", "ola lucksoy", "oi lucksoy", "eai", "hey")

    private fun isMathRequest(text: String): Boolean {
        val explicit = listOf("quanto e", "calcule", "calcular", "resolve", "resolver", "resultado de")
            .any { text.startsWith(it) }
        val expressionOnly = text.matches(Regex("[0-9\\s().,+*/-]+")) &&
            text.any { it in "+*/" || it == '-' }
        return explicit || expressionOnly
    }

    private fun calculate(text: String): String? {
        val expression = text
            .replaceFirst(Regex("^(quanto e|calcule|calcular|resolve|resolver|resultado de)\\s*"), "")
            .trim()
            .removeSuffix("?")
            .replace(',', '.')
        if (expression.isBlank() || !expression.matches(Regex("[0-9\\s().+*/-]+"))) return null
        return try {
            val result = ExpressionParser(expression).parse()
            if (!result.isFinite() || kotlin.math.abs(result) > 1.0e15) return null
            val formatter = DecimalFormat("0.########", DecimalFormatSymbols(ptBr))
            "O resultado é ${formatter.format(result)}."
        } catch (_: Exception) {
            null
        }
    }

    private fun containsAny(text: String, vararg candidates: String): Boolean =
        candidates.any { text.contains(it) }

    private fun normalize(value: String): String =
        Normalizer.normalize(value.lowercase(ptBr), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .replace(Regex("\\s+"), " ")
            .trim()

    private class ExpressionParser(private val source: String) {
        private var position = 0

        fun parse(): Double {
            val value = expression()
            skipSpaces()
            require(position == source.length) { "Expressão incompleta" }
            require(value.isFinite()) { "Resultado inválido" }
            return value
        }

        private fun expression(): Double {
            var value = term()
            while (true) {
                skipSpaces()
                value = when {
                    consume('+') -> value + term()
                    consume('-') -> value - term()
                    else -> return value
                }
            }
        }

        private fun term(): Double {
            var value = factor()
            while (true) {
                skipSpaces()
                value = when {
                    consume('*') -> value * factor()
                    consume('/') -> {
                        val divisor = factor()
                        require(divisor != 0.0) { "Divisão por zero" }
                        value / divisor
                    }
                    else -> return value
                }
            }
        }

        private fun factor(): Double {
            skipSpaces()
            if (consume('+')) return factor()
            if (consume('-')) return -factor()
            if (consume('(')) {
                val value = expression()
                skipSpaces()
                require(consume(')')) { "Parêntese não fechado" }
                return value
            }

            val start = position
            var decimalSeen = false
            while (position < source.length) {
                val char = source[position]
                if (char.isDigit()) {
                    position++
                } else if (char == '.' && !decimalSeen) {
                    decimalSeen = true
                    position++
                } else {
                    break
                }
            }
            require(position > start) { "Número esperado" }
            return source.substring(start, position).toDouble()
        }

        private fun consume(char: Char): Boolean {
            if (position < source.length && source[position] == char) {
                position++
                return true
            }
            return false
        }

        private fun skipSpaces() {
            while (position < source.length && source[position].isWhitespace()) position++
        }
    }
}
