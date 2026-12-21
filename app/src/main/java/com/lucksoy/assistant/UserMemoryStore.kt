package com.lucksoy.assistant

import android.content.Context
import org.json.JSONArray
import java.text.Normalizer

object UserMemoryStore {
    private const val PREFS = "lucksoy_user_memory"
    private const val KEY_NOTES = "notes"
    private const val MAX_NOTES = 30
    private const val MAX_NOTE_CHARS = 500

    fun notes(context: Context): List<String> {
        val encrypted = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_NOTES, null) ?: return emptyList()
        val raw = SecureKeyStore(context).decryptValue(encrypted) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    val note = array.optString(index).trim()
                    if (note.isNotBlank()) add(note)
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun handleCommand(context: Context, rawText: String): String? {
        val normalized = normalize(rawText)

        if (normalized in listOf(
                "o que voce lembra",
                "o que voce lembra de mim",
                "mostrar minhas memorias",
                "mostrar memoria",
                "listar memorias",
                "minhas memorias"
            )
        ) {
            val saved = notes(context)
            return if (saved.isEmpty()) {
                "Ainda não tenho nenhuma memória salva. Diga, por exemplo: “lembre que gosto de respostas curtas”."
            } else {
                "Estas são as informações que você pediu para eu guardar neste aparelho:\n" +
                    saved.mapIndexed { index, note -> "${index + 1}. $note" }.joinToString("\n")
            }
        }

        if (normalized in listOf(
                "apague minhas memorias",
                "apagar minhas memorias",
                "limpe minhas memorias",
                "limpar minhas memorias",
                "esqueca tudo que voce guardou",
                "esqueca tudo que guardou"
            )
        ) {
            clear(context)
            return "Apaguei as memórias salvas localmente neste aparelho."
        }

        val rememberMatch = Regex(
            "^\\s*(?:lembre que|memorize que|guarde na mem[oó]ria que|salve na mem[oó]ria que)\\s+(.+)\\s*$",
            RegexOption.IGNORE_CASE
        ).find(rawText)

        if (rememberMatch != null) {
            val note = rememberMatch.groupValues[1].trim().trimEnd('.')
            if (note.isBlank()) return "Escreva o que você quer que eu lembre."
            if (note.length > MAX_NOTE_CHARS) {
                return "Essa memória ficou muito longa. Resuma em até $MAX_NOTE_CHARS caracteres e tente novamente."
            }
            val current = notes(context).toMutableList()
            val alreadySaved = current.any { it.equals(note, ignoreCase = true) }
            if (!alreadySaved) {
                current.add(note)
                save(context, current.takeLast(MAX_NOTES))
            }
            return if (alreadySaved) {
                "Eu já tinha essa informação salva na memória local."
            } else {
                "Salvei na memória deste aparelho: $note"
            }
        }

        val forgetMatch = Regex(
            "^\\s*(?:esque[cç]a|remova da mem[oó]ria|apague da mem[oó]ria)\\s+(.+)\\s*$",
            RegexOption.IGNORE_CASE
        ).find(rawText)
        if (forgetMatch != null) {
            val target = forgetMatch.groupValues[1].trim().trimEnd('.')
            val updated = notes(context).filterNot {
                it.equals(target, ignoreCase = true) ||
                    normalize(it).contains(normalize(target))
            }
            if (updated.size == notes(context).size) {
                return "Não encontrei essa informação na memória salva."
            }
            save(context, updated)
            return "Removi essa informação da memória local."
        }

        return null
    }

    private fun save(context: Context, values: List<String>) {
        val array = JSONArray()
        values.takeLast(MAX_NOTES).forEach(array::put)
        val encrypted = SecureKeyStore(context).encryptValue(array.toString())
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_NOTES, encrypted).apply()
    }

    private fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().remove(KEY_NOTES).apply()
    }

    private fun normalize(value: String): String {
        return Normalizer.normalize(value.lowercase(), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .replace(Regex("[?!.,]+$"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
