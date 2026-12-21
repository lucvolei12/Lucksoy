package com.lucksoy.assistant

import android.content.Context
import android.net.Uri
import com.arm.aichat.AiChat
import com.arm.aichat.InferenceEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile

/**
 * Gerencia um modelo GGUF importado pelo usuário e executado inteiramente no aparelho.
 * O modelo não é incluído no APK: o usuário escolhe o arquivo para manter o download opcional.
 */
object OnDeviceLlm {
    private const val MODEL_DIRECTORY = "local-models"
    private const val MODEL_FILENAME = "lucksoy-model.gguf"
    private const val MAX_MODEL_BYTES = 800L * 1024L * 1024L
    private const val RESPONSE_TOKENS = 160

    @Volatile
    private var runtime: InferenceEngine? = null

    @Volatile
    private var modelLoaded = false

    @Volatile
    private var hasConversationContext = false

    fun hasSavedModel(context: Context): Boolean = modelFile(context).isFile

    fun isLoaded(): Boolean =
        modelLoaded && runtime?.state?.value is InferenceEngine.State.ModelReady

    suspend fun importAndLoad(context: Context, uri: Uri): String = withContext(Dispatchers.IO) {
        val modelFile = copyAndValidateModel(context, uri)
        loadModelFile(context, modelFile)
        "Modelo local carregado! 💜 A partir de agora, as respostas abertas serão geradas no seu celular."
    }

    suspend fun loadSaved(context: Context): String = withContext(Dispatchers.IO) {
        val file = modelFile(context)
        require(file.isFile) { "Ainda não existe um modelo salvo. Importe primeiro um arquivo GGUF." }
        loadModelFile(context, file)
        "Modelo local carregado novamente. 💜"
    }

    suspend fun reply(
        message: String,
        agent: Agent,
        history: List<ChatMessage>,
        memoryNotes: List<String>
    ): String {
        val model = runtime ?: throw IllegalStateException("Carregue um modelo local nas configurações primeiro.")
        check(isLoaded()) { "O modelo local não está carregado. Abra Configurações e carregue o modelo salvo." }

        val prompt = buildString {
            append(message)
            append("\n\n[Especialista selecionado: ")
            append(agent.name).append(" — ").append(agent.role).append(". ")
            append(agent.description).append("]")
            if (!hasConversationContext && history.isNotEmpty()) {
                append("\n\nContexto recente da conversa:")
                history.takeLast(6).forEach { item ->
                    append("\n")
                    append(if (item.fromUser) "Usuário: " else "Lucksoy: ")
                    append(item.text.take(700))
                }
            }
            val relevantMemories = memoryNotes.takeLast(5)
            if (relevantMemories.isNotEmpty()) {
                append("\n\nMemórias salvas pelo usuário:")
                relevantMemories.forEach { append("\n- ").append(it.take(250)) }
            }
        }

        val answer = model.sendUserPrompt(prompt, RESPONSE_TOKENS).toList().joinToString("").trim()
        hasConversationContext = true
        return answer.ifBlank {
            throw IllegalStateException("O modelo não gerou texto. Tente uma pergunta mais curta.")
        }
    }

    private suspend fun loadModelFile(context: Context, file: File) {
        val engine = getRuntime(context)
        engine.loadModel(file.absolutePath)
        engine.setSystemPrompt(
            "Você é a Lucksoy, uma assistente pessoal para Android. " +
                "Responda sempre em português brasileiro, com clareza, simpatia e objetividade. " +
                "Use o contexto da conversa e as memórias fornecidas com cuidado. " +
                "Não invente fatos, não alegue ter executado ações que não foram executadas e nunca peça senhas ou códigos. " +
                "Quando não souber, diga que não sabe."
        )
        modelLoaded = true
        hasConversationContext = false
    }

    private suspend fun getRuntime(context: Context): InferenceEngine {
        runtime?.let { existing ->
            val current = existing.state.value
            if (current is InferenceEngine.State.Initialized) return existing
            if (current is InferenceEngine.State.Error) throw current.exception
            if (current is InferenceEngine.State.ModelReady) {
                existing.cleanUp()
                return existing
            }
        }

        val candidate = AiChat.getInferenceEngine(context.applicationContext)
        val readyState = candidate.state.first {
            it is InferenceEngine.State.Initialized || it is InferenceEngine.State.Error
        }
        if (readyState is InferenceEngine.State.Error) throw readyState.exception
        runtime = candidate
        return candidate
    }

    private fun copyAndValidateModel(context: Context, uri: Uri): File {
        val directory = File(context.filesDir, MODEL_DIRECTORY)
        if (!directory.exists() && !directory.mkdirs()) {
            throw IllegalStateException("Não consegui criar a pasta local do modelo.")
        }

        val temporary = File(directory, "$MODEL_FILENAME.part")
        val target = modelFile(context)
        temporary.delete()

        try {
            val input = context.contentResolver.openInputStream(uri)
                ?: throw IllegalStateException("Não consegui abrir o arquivo escolhido.")
            input.use { source ->
                FileOutputStream(temporary).use { output ->
                    val buffer = ByteArray(1024 * 1024)
                    var total = 0L
                    while (true) {
                        val read = source.read(buffer)
                        if (read < 0) break
                        total += read
                        require(total <= MAX_MODEL_BYTES) {
                            "Esse arquivo é maior que 800 MB. Para o Galaxy A06, escolha um GGUF pequeno e quantizado."
                        }
                        output.write(buffer, 0, read)
                    }
                    output.fd.sync()
                }
            }

            require(temporary.length() >= 1024L) { "O arquivo escolhido está vazio ou incompleto." }
            RandomAccessFile(temporary, "r").use { file ->
                val magic = ByteArray(4)
                file.readFully(magic)
                require(String(magic, Charsets.US_ASCII) == "GGUF") {
                    "Esse arquivo não parece ser um modelo GGUF válido."
                }
            }

            if (target.exists() && !target.delete()) {
                throw IllegalStateException("Não consegui substituir o modelo antigo.")
            }
            if (!temporary.renameTo(target)) {
                throw IllegalStateException("Não consegui salvar o modelo neste aparelho.")
            }
            return target
        } catch (error: Exception) {
            temporary.delete()
            throw error
        }
    }

    private fun modelFile(context: Context): File =
        File(File(context.filesDir, MODEL_DIRECTORY), MODEL_FILENAME)
}
