package com.voicecloner.celebritycloner.domain.models

data class Product(
    val id: String,
    val name: String,
    val price: String? = null,
)

data class RecentVoice(
    val id: String,
    val name: String,
    val audioUrl: String? = null,
    val createdAt: String? = null,
)
