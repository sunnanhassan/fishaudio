package com.voicecloner.celebritycloner.domain

/** Voice handed from Voices / Voice detail to the TTS tab. TTS reads it once, then clears it. */
class TtsDraft {
    var pendingVoiceId: Long? = null
}
