package com.lucksoy.assistant

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

class AiGateway {
    suspend fun reply(
        apiKey: String,
        model: String,
        agent: Agent,
        history: List<ChatMessage>,
        webSearchEnabled: Boolean,
        memoryNotes: List<String>
    ): String = withContext(Dispatchers.IO) {
        require(apiKey.isNotBlank()) { "Adicione sua chave de API em Configurações para ativar a IA." }

        val input = JSONArray()
        history.takeLast(12).forEach { message ->
            val boundedText = if (message.text.length > MAX_MESSAGE_CHARS) {
                message.text.takeLast(MAX_MESSAGE_CHARS)
            } else message.text
            input.put(
                JSONObject()
                    .put("role", if (message.fromUser) "user" else "assistant")
                    .put("content", boundedText)
            )
        }

        val instructionText = buildString {
            append(
                """
                Você é a Lucksoy, uma assistente pessoal para Android. Responda em português brasileiro,
                com simpatia, clareza e objetividade. Seja honesta sobre o que sabe.
                Não diga que executou uma ação no celular sem que o aplicativo realmente a tenha executado.
                Agente especialista desta mensagem: ${agent.name}, área: ${agent.role}.
                Função: ${agent.description}.
                Os agentes são especialidades lógicas coordenadas por uma única IA, não modelos separados.
                Nunca peça senhas, códigos de autenticação ou dados bancários.
                """.trimIndent()
            )
            val savedMemories = memoryNotes.takeLast(20)
            if (savedMemories.isNotEmpty()) {
                append("\n\nInformações que o usuário pediu explicitamente para guardar na memória local:")
                savedMemories.forEach { append("\n- ").append(it.take(500)) }
                append("\nUse essas informações apenas quando forem relevantes e não as trate como fatos verificados externamente.")
            }
        }

        val payload = JSONObject()
            .put("model", model.ifBlank { DEFAULT_MODEL })
            .put("instructions", instructionText)
            .put("input", input)
            .put("store", false)
            .put("max_output_tokens", 1200)
            .put("reasoning", JSONObject().put("effort", "low"))

        if (webSearchEnabled) {
            payload.put(
                "tools",
                JSONArray().put(
                    JSONObject()
                        .put("type", "web_search")
                        .put("search_context_size", "low")
                )
            )
            payload.put("max_tool_calls", 2)
        }

        val connection = (URL(RESPONSES_URL).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20_000
            readTimeout = 90_000
            doOutput = true
            setRequestProperty("Authorization", "Bearer $apiKey")
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
        }

        try {
            connection.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.use {
                BufferedReader(InputStreamReader(it, Charsets.UTF_8)).readText()
            }.orEmpty()

            if (status !in 200..299) {
                val detail = try {
                    JSONObject(body).optJSONObject("error")?.optString("message").orEmpty()
                } catch (_: Exception) { "" }
                throw IllegalStateException(
                    when (status) {
                        401 -> "A chave de API foi recusada. Confira a chave nas configurações."
                        429 -> "Limite ou crédito da API atingido. Confira seu painel da OpenAI."
                        in 500..599 -> "O serviço de IA está instável. Tente novamente daqui a pouco."
                        else -> detail.ifBlank { "A API respondeu com erro HTTP $status." }
                    }
                )
            }

            val response = JSONObject(body)
            val output = response.optJSONArray("output") ?: JSONArray()
            val chunks = mutableListOf<String>()
            val citations = linkedMapOf<String, String>()
            for (i in 0 until output.length()) {
                val item = output.optJSONObject(i) ?: continue
                val contentParts = item.optJSONArray("content") ?: continue
                for (j in 0 until contentParts.length()) {
                    val part = contentParts.optJSONObject(j) ?: continue
                    if (part.optString("type") == "output_text") {
                        part.optString("text").takeIf { it.isNotBlank() }?.let(chunks::add)
                        val annotations = part.optJSONArray("annotations") ?: JSONArray()
                        for (k in 0 until annotations.length()) {
                            val annotation = annotations.optJSONObject(k) ?: continue
                            if (annotation.optString("type") == "url_citation") {
                                val url = annotation.optString("url")
                                val title = annotation.optString("title").ifBlank { url }
                                if (url.startsWith("https://") || url.startsWith("http://")) {
                                    citations[url] = title
                                }
                            }
                        }
                    }
                }
            }
            val answer = chunks.joinToString("\n").trim()
            val sourceList = citations.entries.joinToString("\n") { (url, title) -> "• $title — $url" }
            buildString {
                append(answer.ifBlank {
                    val status = response.optString("status")
                    val reason = response.optJSONObject("incomplete_details")?.optString("reason").orEmpty()
                    if (status == "incomplete" && reason == "max_output_tokens") {
                        "A resposta ficou grande demais. Peça para eu resumir ou divida o pedido em partes."
                    } else {
                        "A IA respondeu, mas não enviou um texto que eu consiga mostrar."
                    }
                })
                if (sourceList.isNotBlank()) append("\n\nFontes consultadas:\n").append(sourceList)
            }
        } catch (error: java.net.SocketTimeoutException) {
            throw IllegalStateException("A conexão demorou demais. Confira sua internet e tente novamente.")
        } catch (error: java.net.UnknownHostException) {
            throw IllegalStateException("Não consegui acessar a internet. Confira sua conexão.")
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        const val DEFAULT_MODEL = "gpt-6.2-sol"
        private const val MAX_MESSAGE_CHARS = 4_000
        private const val RESPONSES_URL = "https://api.openai.com/v1/responses"
    }
}
