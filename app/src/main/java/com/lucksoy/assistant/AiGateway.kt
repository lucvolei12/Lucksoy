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
        history: List<ChatMessage>
    ): String = withContext(Dispatchers.IO) {
        require(apiKey.isNotBlank()) { "Adicione sua chave de API em Configurações para ativar a IA." }

        val input = JSONArray()
        history.takeLast(18).forEach { message ->
            input.put(
                JSONObject()
                    .put("role", if (message.fromUser) "user" else "assistant")
                    .put("content", message.text)
            )
        }

        val payload = JSONObject()
            .put("model", model.ifBlank { DEFAULT_MODEL })
            .put(
                "instructions",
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
            .put("input", input)
            .put("store", false)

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
            response.optString("output_text").takeIf { it.isNotBlank() }?.let { return@withContext it.trim() }

            val output = response.optJSONArray("output") ?: JSONArray()
            val chunks = mutableListOf<String>()
            for (i in 0 until output.length()) {
                val item = output.optJSONObject(i) ?: continue
                val content = item.optJSONArray("content") ?: continue
                for (j in 0 until content.length()) {
                    val part = content.optJSONObject(j) ?: continue
                    if (part.optString("type") == "output_text") {
                        part.optString("text").takeIf { it.isNotBlank() }?.let(chunks::add)
                    }
                }
            }
            chunks.joinToString("\n").trim().ifBlank {
                "A IA respondeu, mas não enviou um texto que eu consiga mostrar."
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
        const val DEFAULT_MODEL = "gpt-6.3-astra"
        private const val RESPONSES_URL = "https://api.openai.com/v1/responses"
    }
}
