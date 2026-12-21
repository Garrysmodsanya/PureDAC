package com.garrysmodsanya.puredac

import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer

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
    val context = LocalContext.current
    val tracks = remember { mutableStateListOf<AudioTrack>() }
    var currentTrack by remember { mutableStateOf<AudioTrack?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var playbackStatus by remember { mutableStateOf("Select a FLAC track to start playback.") }

    val player = remember(context) {
        ExoPlayer.Builder(context).build()
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                if (playing) playbackStatus = "Playing"
                else if (currentTrack != null) playbackStatus = "Paused"
            }

            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_ENDED) {
                    isPlaying = false
                    playbackStatus = "Track finished"
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                isPlaying = false
                playbackStatus = "Playback error: ${error.errorCodeName}"
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        uris.forEach { uri ->
            try {
                contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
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

    fun playTrack(track: AudioTrack) {
        currentTrack = track
        playbackStatus = "Loading: ${track.name}"
        player.setMediaItem(MediaItem.fromUri(track.uri))
        player.prepare()
        player.play()
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(32.dp))
            Text("PureDAC", style = MaterialTheme.typography.headlineLarge)
            Spacer(modifier = Modifier.height(8.dp))
            Text("Your music. Direct to your DAC.")
            Spacer(modifier = Modifier.height(24.dp))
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
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(tracks, key = { it.uri.toString() }) { track ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { playTrack(track) }
                            .padding(vertical = 12.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (currentTrack?.uri == track.uri && isPlaying) "▶  " else "♫  ",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(track.name, modifier = Modifier.weight(1f))
                    }
                    Divider()
                }
            }
            if (currentTrack != null) {
                Text(currentTrack!!.name, style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text(playbackStatus, style = MaterialTheme.typography.bodySmall)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(onClick = {
                        if (player.isPlaying) player.pause()
                        else if (player.mediaItemCount > 0) player.play()
                    }) {
                        Text(if (isPlaying) "Pause" else "Play")
                    }
                    Button(onClick = {
                        player.seekToNextMediaItem()
                    }, enabled = player.hasNextMediaItem()) {
                        Text("Next")
                    }
                }
            } else {
                Text(playbackStatus, style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "Audio output follows Android's selected route. Bit-perfect output is not verified yet.",
                style = MaterialTheme.typography.bodySmall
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
