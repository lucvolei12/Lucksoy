package com.lucksoy.assistant

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import java.text.Normalizer

sealed class LocalActionResult {
    data object NotHandled : LocalActionResult()
    data class Done(val message: String) : LocalActionResult()
    data class NeedsSetup(val message: String) : LocalActionResult()
    data class Failed(val message: String) : LocalActionResult()
}

object AndroidActionRouter {
    private val apps = mapOf(
        "youtube" to "com.google.android.youtube",
        "whatsapp" to "com.whatsapp",
        "chrome" to "com.android.chrome",
        "spotify" to "com.spotify.music",
        "instagram" to "com.instagram.android",
        "google maps" to "com.google.android.apps.maps",
        "maps" to "com.google.android.apps.maps",
        "gmail" to "com.google.android.gm",
        "facebook" to "com.facebook.katana",
        "samsung internet" to "com.sec.android.app.sbrowser",
        "galeria" to "com.sec.android.gallery3d",
        "calculadora" to "com.sec.android.app.popupcalculator",
        "samsung music" to "com.sec.android.app.music",
        "musica" to "com.sec.android.app.music",
        "mensagens" to "com.samsung.android.messaging"
    )

    fun handle(context: Context, rawText: String): LocalActionResult {
        val text = normalize(rawText.trim())
        if (text.isBlank()) return LocalActionResult.NotHandled

        val settingsIntent = when {
            text in listOf("abrir wifi", "abrir wi fi", "abrir configuracoes de wifi", "configurar wifi") ->
                Intent(Settings.ACTION_WIFI_SETTINGS)
            text in listOf("abrir bluetooth", "configurar bluetooth") ->
                Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
            text in listOf("abrir tela", "configuracoes de tela", "configurar tela", "abrir brilho") ->
                Intent(Settings.ACTION_DISPLAY_SETTINGS)
            text in listOf("abrir bateria", "configuracoes de bateria", "economia de bateria") ->
                Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)
            text in listOf("abrir som", "configuracoes de som", "configurar volume") ->
                Intent(Settings.ACTION_SOUND_SETTINGS)
            text in listOf("abrir configuracoes", "abrir configuracao", "configuracoes do celular", "configuracoes do telefone") ->
                Intent(Settings.ACTION_SETTINGS)
            else -> null
        }
        if (settingsIntent != null) return launch(context, settingsIntent, "Abri as configurações solicitadas.")

        if (text == "abrir camera" || text == "abrir a camera") {
            return launch(context, Intent("android.media.action.IMAGE_CAPTURE"), "Abri a câmera.")
        }

        val openMatch = Regex("^(?:por favor )?abrir (?:o |a |os |as )?(.+)$").find(text)
        if (openMatch != null) {
            val requested = openMatch.groupValues[1].trim()
            val packageName = apps[requested]
                ?: return LocalActionResult.NeedsSetup("Ainda não tenho um atalho configurado para $requested. Posso orientar você a localizar o aplicativo.")
            val intent = context.packageManager.getLaunchIntentForPackage(packageName)
                ?: return LocalActionResult.Failed("Não encontrei esse aplicativo instalado neste celular.")
            return launch(context, intent, "Abrindo $requested.")
        }


        val smsMatch = Regex("^(?:mandar|enviar) mensagem para ([+0-9() .-]{7,}) (?:dizendo|com texto|texto) (.+)$").find(text)
        if (smsMatch != null) {
            val number = smsMatch.groupValues[1].filter { it.isDigit() || it == '+' }
            val body = smsMatch.groupValues[2].trim()
            if (number.count { it.isDigit() } < 7 || body.isBlank()) {
                return LocalActionResult.NeedsSetup("Diga o número e o texto. Exemplo: enviar mensagem para 14999990000 dizendo oi.")
            }
            val messageIntent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$number"))
                .putExtra("sms_body", body)
            return launch(
                context,
                messageIntent,
                "Abri o aplicativo de mensagens com o texto preenchido. Confira e toque em enviar quando quiser."
            )
        }

        val dialMatch = Regex("^(?:ligar|telefonar) (?:para )?([+0-9() .-]{7,})$").find(text)
        if (dialMatch != null) {
            val number = dialMatch.groupValues[1].filter { it.isDigit() || it == '+' }
            if (number.count { it.isDigit() } < 7) {
                return LocalActionResult.NeedsSetup("Não consegui identificar o número. Diga, por exemplo: ligar para 14999990000.")
            }
            return launch(
                context,
                Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")),
                "Abri o discador com o número. Confira e toque em ligar quando quiser."
            )
        }

        return LocalActionResult.NotHandled
    }

    private fun launch(context: Context, intent: Intent, success: String): LocalActionResult {
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (intent.resolveActivity(context.packageManager) == null) {
                LocalActionResult.Failed("Não encontrei um aplicativo compatível para essa ação.")
            } else {
                context.startActivity(intent)
                LocalActionResult.Done(success)
            }
        } catch (_: Exception) {
            LocalActionResult.Failed("O Android não permitiu abrir essa tela ou aplicativo.")
        }
    }

    private fun normalize(value: String): String {
        return Normalizer.normalize(value.lowercase(), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
