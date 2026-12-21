package com.garrysmodsanya.puredac

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Divider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.TextButton
import android.content.ComponentName
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject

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

@OptIn(UnstableApi::class)
@Composable
fun PureDacScreen(contentResolver: ContentResolver) {
    val context = LocalContext.current
    val tracks = remember { mutableStateListOf<AudioTrack>().apply { addAll(loadLibrary(context)) } }

    var controller by remember { mutableStateOf<MediaController?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var playbackState by remember { mutableStateOf(Player.STATE_IDLE) }
    var currentIndex by remember { mutableStateOf(-1) }
    var playbackError by remember { mutableStateOf<String?>(null) }
    var playbackPosition by remember { mutableStateOf(0L) }
    var durationMs by remember { mutableStateOf(0L) }
    var searchQuery by remember { mutableStateOf("") }
    var isSeeking by remember { mutableStateOf(false) }
    var seekPosition by remember { mutableStateOf(0f) }
    var usbOutputDetected by remember { mutableStateOf(hasUsbAudioOutput(context)) }

    // The MediaController talks to a MediaSessionService. The service owns ExoPlayer,
    // allowing audio to continue when this Activity is no longer visible.
    val sessionToken = remember(context) {
        SessionToken(context, ComponentName(context, PureDacPlaybackService::class.java))
    }
    val controllerFuture = remember(sessionToken) {
        MediaController.Builder(context, sessionToken).buildAsync()
    }

    DisposableEffect(controllerFuture) {
        controllerFuture.addListener(
            { controller = runCatching { controllerFuture.get() }.getOrNull() },
            ContextCompat.getMainExecutor(context)
        )
        onDispose {
            MediaController.releaseFuture(controllerFuture)
            controller = null
        }
    }

    DisposableEffect(controller) {
        val mediaController = controller
        if (mediaController == null) {
            onDispose { }
        } else {
            val listener = object : Player.Listener {
                override fun onIsPlayingChanged(playing: Boolean) {
                    isPlaying = playing
                }

                override fun onPlaybackStateChanged(state: Int) {
                    playbackState = state
                    if (state == Player.STATE_READY) {
                        durationMs = mediaController.duration.coerceAtLeast(0L)
                    }
                }

                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                    currentIndex = mediaController.currentMediaItemIndex
                    durationMs = mediaController.duration.coerceAtLeast(0L)
                    playbackPosition = 0L
                    playbackError = null
                }

                override fun onPlayerError(error: PlaybackException) {
                    playbackError = "Playback error: ${error.errorCodeName}"
                }
            }
            mediaController.addListener(listener)
            onDispose { mediaController.removeListener(listener) }
        }
    }

    LaunchedEffect(controller, isPlaying) {
        while (true) {
            val activeController = controller
            if (activeController != null) {
                playbackPosition = activeController.currentPosition.coerceAtLeast(0L)
                durationMs = activeController.duration.coerceAtLeast(0L)
                playbackState = activeController.playbackState
            }
            delay(400)
        }
    }

    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }
    DisposableEffect(audioManager) {
        val callback = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) {
                usbOutputDetected = hasUsbAudioOutput(context)
            }

            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) {
                usbOutputDetected = hasUsbAudioOutput(context)
            }
        }
        audioManager.registerAudioDeviceCallback(callback, Handler(Looper.getMainLooper()))
        onDispose { audioManager.unregisterAudioDeviceCallback(callback) }
    }

    fun persistTracks() = saveLibrary(context, tracks)

    fun playTrack(index: Int) {
        val mediaController = controller ?: return
        if (index !in tracks.indices) return
        currentIndex = index
        playbackError = null
        val queue = tracks.map { track ->
            MediaItem.Builder()
                .setUri(track.uri)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(track.name)
                        .build()
                )
                .build()
        }
        mediaController.setMediaItems(queue, index, 0L)
        mediaController.prepare()
        mediaController.play()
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
                // A provider may grant temporary-only access. The current session can still read it.
            }
            val name = queryDisplayName(contentResolver, uri)
            if (name.endsWith(".flac", ignoreCase = true) &&
                tracks.none { it.uri == uri }
            ) {
                tracks.add(AudioTrack(uri, name))
            }
        }
        persistTracks()
    }

    val visibleTracks = tracks.withIndex().filter {
        it.value.name.contains(searchQuery, ignoreCase = true)
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("PureDAC", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        "LOCAL HI-FI PLAYER",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    if (usbOutputDetected) "USB AUDIO CONNECTED" else "USB DAC NOT DETECTED",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (usbOutputDetected) Color(0xFF81C784) else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    picker.launch(arrayOf("audio/flac", "audio/*", "application/octet-stream"))
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("＋  Add FLAC files")
            }

            Spacer(modifier = Modifier.height(10.dp))

            TextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("Search in library") }
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("YOUR LIBRARY", style = MaterialTheme.typography.labelLarge)
                Text(
                    "${tracks.size} tracks",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Divider(modifier = Modifier.padding(vertical = 8.dp))

            if (tracks.isEmpty()) {
                Spacer(modifier = Modifier.height(24.dp))
                Text("Your library is empty")
                Text(
                    "Add FLAC files from your phone. Your selections will be remembered.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else if (visibleTracks.isEmpty()) {
                Text("No tracks match the search.")
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    itemsIndexed(visibleTracks, key = { _, indexed -> indexed.value.uri.toString() }) { _, indexed ->
                        val index = indexed.index
                        val track = indexed.value
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { playTrack(index) }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                if (index == currentIndex) {
                                    if (isPlaying) "▶" else "Ⅱ"
                                } else {
                                    "♫"
                                },
                                modifier = Modifier.padding(end = 12.dp),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                track.name,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            TextButton(
                                onClick = {
                                    tracks.remove(track)
                                    persistTracks()
                                    if (tracks.isEmpty()) currentIndex = -1
                                    else if (index == currentIndex) currentIndex = -1
                                }
                            ) {
                                Text("Remove")
                            }
                        }
                        Divider()
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("NOW PLAYING", style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.height(4.dp))
                    val activeTrack = tracks.getOrNull(currentIndex)
                    Text(
                        activeTrack?.name ?: "Nothing playing",
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (activeTrack != null) {
                        Text(
                            playbackError ?: when (playbackState) {
                                Player.STATE_BUFFERING -> "Buffering…"
                                Player.STATE_READY -> if (isPlaying) "Playing" else "Paused"
                                Player.STATE_ENDED -> "Track finished"
                                else -> "Ready"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (playbackError != null) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    val safeDuration = durationMs.coerceAtLeast(1L).toFloat()
                    val sliderValue = if (isSeeking) seekPosition
                    else playbackPosition.toFloat().coerceIn(0f, safeDuration)
                    Slider(
                        value = sliderValue.coerceIn(0f, safeDuration),
                        onValueChange = {
                            isSeeking = true
                            seekPosition = it
                        },
                        onValueChangeFinished = {
                            controller?.seekTo(seekPosition.toLong())
                            isSeeking = false
                        },
                        valueRange = 0f..safeDuration,
                        enabled = activeTrack != null && durationMs > 0L && controller != null
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(formatTime(if (isSeeking) seekPosition.toLong() else playbackPosition))
                        Text(formatTime(durationMs))
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { controller?.shuffleModeEnabled = !(controller?.shuffleModeEnabled ?: false) },
                            enabled = controller != null
                        ) {
                            Text(if (controller?.shuffleModeEnabled == true) "Shuffle ON" else "Shuffle")
                        }
                        Button(
                            onClick = {
                                val p = controller ?: return@Button
                                if (p.isPlaying) p.pause() else p.play()
                            },
                            enabled = controller != null && tracks.isNotEmpty()
                        ) {
                            Text(if (isPlaying) "Ⅱ  Pause" else "▶  Play")
                        }
                        OutlinedButton(
                            onClick = {
                                val p = controller ?: return@OutlinedButton
                                p.repeatMode = when (p.repeatMode) {
                                    Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                                    Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                                    else -> Player.REPEAT_MODE_OFF
                                }
                            },
                            enabled = controller != null
                        ) {
                            Text(
                                when (controller?.repeatMode) {
                                    Player.REPEAT_MODE_ALL -> "Repeat ALL"
                                    Player.REPEAT_MODE_ONE -> "Repeat ONE"
                                    else -> "Repeat OFF"
                                }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        OutlinedButton(
                            onClick = { controller?.seekToPreviousMediaItem() },
                            enabled = controller != null && controller?.hasPreviousMediaItem() == true
                        ) { Text("Previous") }
                        OutlinedButton(
                            onClick = { controller?.seekToNextMediaItem() },
                            enabled = controller != null && controller?.hasNextMediaItem() == true
                        ) { Text("Next") }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                if (usbOutputDetected) {
                    "USB audio device detected. Android controls the active output route."
                } else {
                    "Connect the Jade JA11 to use USB audio output."
                } + " Bit-perfect output is not yet verified.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun loadLibrary(context: Context): List<AudioTrack> {
    val saved = context.getSharedPreferences("puredac_library", Context.MODE_PRIVATE)
        .getString("tracks", null) ?: return emptyList()
    val readableUris = context.contentResolver.persistedUriPermissions
        .filter { it.isReadPermission }
        .map { it.uri.toString() }
        .toSet()
    return runCatching {
        val array = JSONArray(saved)
        buildList {
            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)
                val uriString = item.getString("uri")
                val name = item.getString("name")
                if (uriString in readableUris) add(AudioTrack(Uri.parse(uriString), name))
            }
        }
    }.getOrDefault(emptyList())
}

private fun saveLibrary(context: Context, tracks: List<AudioTrack>) {
    val array = JSONArray()
    tracks.forEach { track ->
        array.put(
            JSONObject()
                .put("uri", track.uri.toString())
                .put("name", track.name)
        )
    }
    context.getSharedPreferences("puredac_library", Context.MODE_PRIVATE)
        .edit()
        .putString("tracks", array.toString())
        .apply()
}

private fun hasUsbAudioOutput(context: Context): Boolean {
    val manager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    return manager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).any {
        it.type == AudioDeviceInfo.TYPE_USB_DEVICE ||
            it.type == AudioDeviceInfo.TYPE_USB_HEADSET
    }
}

private fun formatTime(milliseconds: Long): String {
    val totalSeconds = (milliseconds / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%d:%02d".format(minutes, seconds)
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
