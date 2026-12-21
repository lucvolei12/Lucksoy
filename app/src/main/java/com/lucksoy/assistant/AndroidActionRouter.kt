package com.lucksoy.assistant

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.provider.AlarmClock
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
        "youtube music" to "com.google.android.apps.youtube.music",
        "navegador" to "com.android.chrome",
        "navegar" to "com.android.chrome",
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
        "mensagens" to "com.samsung.android.messaging",
        "telegram" to "org.telegram.messenger",
        "tiktok" to "com.zhiliaoapp.musically",
        "x" to "com.twitter.android",
        "twitter" to "com.twitter.android",
        "netflix" to "com.netflix.mediaclient",
        "discord" to "com.discord",
        "roblox" to "com.roblox.client",
        "minecraft" to "com.mojang.minecraftpe",
        "google fotos" to "com.google.android.apps.photos",
        "fotos" to "com.google.android.apps.photos",
        "play store" to "com.android.vending",
        "loja" to "com.sec.android.app.samsungapps",
        "meus arquivos" to "com.sec.android.app.myfiles",
        "samsung notes" to "com.samsung.android.app.notes",
        "notas" to "com.samsung.android.app.notes",
        "calendario" to "com.samsung.android.calendar",
        "relogio" to "com.sec.android.app.clockpackage",
        "samsung members" to "com.samsung.android.voc"
    )

    fun handle(context: Context, rawText: String): LocalActionResult {
        val text = normalize(rawText.trim())
        if (text.isBlank()) return LocalActionResult.NotHandled

        val settingsIntent = when {
            text in listOf("abrir wifi", "abrir wi-fi", "abrir wi fi", "abrir configuracoes de wifi", "abrir configuracoes de wi-fi", "configurar wifi", "configurar wi-fi") ->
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

        if (text == "abrir telefone" || text == "abrir discador") {
            return launch(context, Intent(Intent.ACTION_DIAL), "Abri o discador do telefone.")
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


        val smsMatch = Regex("^(?:mandar|enviar) mensagem para ([+0-9() .-]{7,}) (?:dizendo|com texto|texto) (.+)$", RegexOption.IGNORE_CASE).find(rawText.trim())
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


        val alarmMatch = Regex("^(?:definir|criar|colocar|ativar) alarme para (\\d{1,2})(?::|h)(\\d{2})$").find(text)
        if (alarmMatch != null) {
            val hour = alarmMatch.groupValues[1].toIntOrNull() ?: -1
            val minute = alarmMatch.groupValues[2].toIntOrNull() ?: -1
            if (hour !in 0..23 || minute !in 0..59) {
                return LocalActionResult.NeedsSetup("Horário inválido. Diga, por exemplo: definir alarme para 07:30.")
            }
            val alarmIntent = Intent(AlarmClock.ACTION_SET_ALARM)
                .putExtra(AlarmClock.EXTRA_HOUR, hour)
                .putExtra(AlarmClock.EXTRA_MINUTES, minute)
                .putExtra(AlarmClock.EXTRA_MESSAGE, "Lucksoy")
                .putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            return launch(context, alarmIntent, "Abri a tela para configurar o alarme das %02d:%02d. Confirme no relógio.".format(hour, minute))
        }


        val timerMatch = Regex("^(?:(?:definir|criar|iniciar|colocar) )?temporizador (?:de )?(\\d{1,3})(?: minutos?| min)?$").find(text)
        if (timerMatch != null) {
            val minutes = timerMatch.groupValues[1].toIntOrNull() ?: 0
            if (minutes !in 1..180) {
                return LocalActionResult.NeedsSetup("O temporizador precisa ficar entre 1 e 180 minutos.")
            }
            val timerIntent = Intent(AlarmClock.ACTION_SET_TIMER)
                .putExtra(AlarmClock.EXTRA_LENGTH, minutes * 60)
                .putExtra(AlarmClock.EXTRA_MESSAGE, "Lucksoy")
                .putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            return launch(context, timerIntent, "Abri o relógio para configurar um temporizador de $minutes minutos. Confirme no aparelho.")
        }

        val volumePercentMatch = Regex("^(?:volume|som)(?: da musica)? (?:para|em) (\\d{1,3}) ?%?$").find(text)
        val volumeMax = text in listOf("volume no maximo", "aumentar volume ao maximo", "som no maximo")
        val volumeUp = text in listOf("aumentar volume", "aumentar o volume")
        val volumeDown = text in listOf("diminuir volume", "diminuir o volume")
        val volumeMute = text in listOf("silenciar", "mutar", "volume no zero", "volume minimo")
        if (volumePercentMatch != null || volumeMax || volumeUp || volumeDown || volumeMute) {
            return try {
                val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                val current = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
                val target = when {
                    volumeMax -> max
                    volumeUp -> (current + 2).coerceAtMost(max)
                    volumeDown -> (current - 2).coerceAtLeast(0)
                    volumeMute -> 0
                    else -> {
                        val percent = volumePercentMatch!!.groupValues[1].toInt().coerceIn(0, 100)
                        (max * percent / 100f).toInt()
                    }
                }
                audio.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
                LocalActionResult.Done("Volume de mídia ajustado para ${(target * 100 / max.coerceAtLeast(1))}%.")
            } catch (_: Exception) {
                LocalActionResult.Failed("O Android não permitiu ajustar o volume de mídia.")
            }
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
