package com.lucksoy.assistant

import android.service.voice.VoiceInteractionService
import android.service.voice.VoiceInteractionSession

class LucksoyVoiceInteractionService : VoiceInteractionService() {
    override fun onReady() {
        super.onReady()
        // Do not request private screen or assist data; keep the always-on service lightweight.
        setDisabledShowContext(
            VoiceInteractionSession.SHOW_WITH_ASSIST or
                VoiceInteractionSession.SHOW_WITH_SCREENSHOT
        )
    }
}
