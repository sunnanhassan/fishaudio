package com.voicecloner.celebritycloner.ui.screens

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.voicecloner.celebritycloner.data.remote.models.BaseConfig
import com.voicecloner.celebritycloner.data.repository.ConfigRepository
import com.voicecloner.celebritycloner.domain.ApiResult
import org.koin.compose.koinInject

@Composable
fun ConfigHost() {
    val repo = koinInject<ConfigRepository>()
    var config by remember { mutableStateOf<BaseConfig?>(null) }

    LaunchedEffect(Unit) {
        when (val r = repo.get("force_update")) {
            is ApiResult.Success -> if (r.data.enabled == true) config = r.data
            is ApiResult.Error -> Unit
        }
    }

    config?.let { cfg ->
        AlertDialog(
            onDismissRequest = { if (cfg.cancelable != false) config = null },
            confirmButton = {
                TextButton(onClick = { config = null }) { Text(cfg.confirmText ?: "OK") }
            },
            title = { Text(cfg.title ?: "Update available") },
            text = { Text(cfg.message ?: "") },
        )
    }
}
