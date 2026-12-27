package com.voicecloner.celebritycloner.platform

interface AudioPlayer {
    fun play(url: String)
    fun stop()
}

expect fun createAudioPlayer(): AudioPlayer
