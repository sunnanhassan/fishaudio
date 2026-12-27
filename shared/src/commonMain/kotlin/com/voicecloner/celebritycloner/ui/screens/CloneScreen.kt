package com.voicecloner.celebritycloner.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.voicecloner.celebritycloner.data.repository.JobRepository
import com.voicecloner.celebritycloner.domain.ApiResult
import com.voicecloner.celebritycloner.platform.createAudioRecorder
import com.voicecloner.celebritycloner.platform.hasAudioPermission
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

@Composable
fun CloneScreen() {
    var name by remember { mutableStateOf("") }
    val recorder = remember { createAudioRecorder() }
    val jobRepo = koinInject<JobRepository>()
    val scope = rememberCoroutineScope()
    var isRecording by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    val permission = remember { hasAudioPermission() }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Clone a voice", style = MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(8.dp))
        Text(
            "Record a 10–30s sample of one clear speaker.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Voice name") }, modifier = Modifier.fillMaxWidth())
        if (!permission) {
            Spacer(Modifier.height(8.dp))
            Text(
                "Microphone permission is required. Grant RECORD_AUDIO in Settings.",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = {
                if (isRecording) {
                    isRecording = false
                    val b64 = recorder.stop()
                    if (b64 != null && name.isNotBlank()) {
                        scope.launch {
                            status = "Cloning voice…"
                            status = when (val r = jobRepo.clone(name.trim(), b64)) {
                                is ApiResult.Success -> "Voice created! (id ${r.data.voiceId})"
                                is ApiResult.Error -> "Failed: ${r.message}"
                            }
                        }
                    } else {
                        status = "Recording failed or name is empty"
                    }
                } else {
                    recorder.start()
                    isRecording = true
                    status = "Recording… tap again to stop & clone"
                }
            },
            enabled = permission && name.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (isRecording) "Stop & clone" else "Record & clone")
        }
        status?.let {
            Spacer(Modifier.height(12.dp))
            Text(it, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
