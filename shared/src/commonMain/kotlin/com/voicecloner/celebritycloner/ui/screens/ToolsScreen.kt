package com.voicecloner.celebritycloner.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.voicecloner.celebritycloner.ui.components.ScreenHeader
import com.voicecloner.celebritycloner.ui.theme.ColorPrimary
import com.voicecloner.celebritycloner.ui.theme.ColorPrimaryCyan
import com.voicecloner.celebritycloner.ui.theme.ColorSuccess
import com.voicecloner.celebritycloner.ui.theme.ColorSurface
import com.voicecloner.celebritycloner.ui.theme.ColorWarning

private data class Tool(val title: String, val desc: String, val icon: androidx.compose.ui.graphics.vector.ImageVector, val tint: androidx.compose.ui.graphics.Color)

// All tools are announced; none are built yet. Replace the "coming soon" dialog per tool as each ships.
private val tools = listOf(
    Tool("Edit Audio", "Trim, merge and refine your audio files", Icons.Filled.ContentCut, ColorSuccess),
    Tool("Add Audio To Video", "Combine your audio with any video file", Icons.Filled.Movie, ColorWarning),
    Tool("Speech to Text", "Transcribe a recording or an uploaded clip", Icons.Filled.Description, ColorPrimaryCyan),
    Tool("Story Studio", "Write multi-speaker voice scripts", Icons.Filled.AutoAwesome, ColorPrimary),
    Tool("More Coming Soon", "We are building more tools for you", Icons.Filled.MoreHoriz, ColorPrimaryCyan),
)

@Composable
fun ToolsScreen() {
    var selected by remember { mutableStateOf<Tool?>(null) }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        ScreenHeader("Audio Tools", "Manage and edit your audio files")
        Spacer(Modifier.height(16.dp))
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(tools, key = { it.title }) { tool ->
                Column(
                    Modifier.clip(RoundedCornerShape(20.dp)).background(ColorSurface).clickable { selected = tool }.padding(16.dp),
                ) {
                    Icon(tool.icon, contentDescription = null, tint = tool.tint)
                    Box(Modifier.height(28.dp))
                    Text(tool.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(tool.desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    selected?.let { tool ->
        AlertDialog(
            onDismissRequest = { selected = null },
            title = { Text(tool.title) },
            text = { Text("Coming soon. We'll let you know when it's ready.") },
            confirmButton = { TextButton(onClick = { selected = null }) { Text("OK") } },
        )
    }
}
