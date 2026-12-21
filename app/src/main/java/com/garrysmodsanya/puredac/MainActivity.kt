package com.garrysmodsanya.puredac

import android.content.ContentResolver
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Divider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                PureDacScreen(contentResolver)
            }
        }
    }
}

private data class AudioTrack(val uri: Uri, val name: String)

@Composable
fun PureDacScreen(contentResolver: ContentResolver) {
    val tracks = remember { mutableStateListOf<AudioTrack>() }
    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        uris.forEach { uri ->
            try {
                contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
                // Some document providers do not offer persistable permissions.
            }
            val name = queryDisplayName(contentResolver, uri)
            if (name.endsWith(".flac", ignoreCase = true) &&
                tracks.none { it.uri == uri }
            ) {
                tracks.add(AudioTrack(uri, name))
            }
        }
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(48.dp))
            Text("PureDAC", style = MaterialTheme.typography.headlineLarge)
            Spacer(modifier = Modifier.height(8.dp))
            Text("Your music. Direct to your DAC.")
            Spacer(modifier = Modifier.height(28.dp))
            Button(
                onClick = { picker.launch(arrayOf("audio/*", "application/octet-stream")) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Add FLAC files")
            }
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = if (tracks.isEmpty()) {
                    "No FLAC files added yet. Choose audio files from your phone."
                } else {
                    "FLAC library · ${tracks.size} tracks"
                },
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(12.dp))
            Divider()
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(tracks, key = { it.uri.toString() }) { track ->
                    Text(track.name, modifier = Modifier.padding(vertical = 6.dp))
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                "Playback and USB DAC support are the next development steps.",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

private fun queryDisplayName(contentResolver: ContentResolver, uri: Uri): String {
    contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        ?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) return cursor.getString(index) ?: "Unknown audio file"
            }
        }
    return uri.lastPathSegment ?: "Unknown audio file"
}
