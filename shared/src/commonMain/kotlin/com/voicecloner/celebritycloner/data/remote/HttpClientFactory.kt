package com.voicecloner.celebritycloner.data.remote

import io.ktor.client.HttpClient

expect fun createHttpClient(): HttpClient
