package com.garrysmodsanya.puredac

import android.content.ComponentName
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.OpenableColumns
import androidx.documentfile.provider.DocumentFile
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private val Accent = Color(0xFF007AFF)
private val PageBackground = Color(0xFFF5F5F7)
private val MainText = Color(0xFF1C1C1E)
private val SecondaryText = Color(0xFF6E6E73)
private val palettes = listOf(
    listOf(Color(0xFF31204F), Color(0xFFCE5575)),
    listOf(Color(0xFF123D4A), Color(0xFF5BA58D)),
    listOf(Color(0xFF693B25), Color(0xFFE2A15B)),
    listOf(Color(0xFF1E2D55), Color(0xFF687CC8)),
    listOf(Color(0xFF522C39), Color(0xFFDB7D68)),
    listOf(Color(0xFF263D2C), Color(0xFF99AC65)),
    listOf(Color(0xFF3D315B), Color(0xFF9B80C8))
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(247, 247, 249)
        window.navigationBarColor = android.graphics.Color.rgb(255, 255, 255)
        window.decorView.systemUiVisibility =
            android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or
                android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = Accent,
                    onPrimary = Color.White,
                    secondary = Accent,
                    background = PageBackground,
                    onBackground = MainText,
                    surface = Color.White,
                    onSurface = MainText,
                    surfaceVariant = Color(0xFFF0F0F3),
                    onSurfaceVariant = SecondaryText
                )
            ) {
                PureDacScreen(contentResolver)
            }
        }
    }
}

private data class AudioTrack(
    val uri: Uri,
    val name: String,
    val permissionUri: Uri = uri,
    val artist: String = "",
    val album: String = "",
    val albumArtist: String = "",
    val genre: String = "",
    val year: String = "",
    val trackNumber: String = "",
    val discNumber: String = "",
    val durationMs: Long = 0L,
    val bitrate: Int = 0,
    val sampleRate: Int = 0,
    val channels: Int = 0,
    val bitDepth: Int = 0,
    val mimeType: String = "audio/flac",
    val artworkPath: String? = null,
    val metadataScanned: Boolean = false
)

private fun toAudioTrack(uri: Uri, metadata: AudioMetadata) = AudioTrack(
    uri = uri,
    name = metadata.title,
    artist = metadata.artist,
    album = metadata.album,
    albumArtist = metadata.albumArtist,
    genre = metadata.genre,
    year = metadata.year,
    trackNumber = metadata.trackNumber,
    discNumber = metadata.discNumber,
    durationMs = metadata.durationMs,
    bitrate = metadata.bitrate,
    sampleRate = metadata.sampleRate,
    channels = metadata.channels,
    bitDepth = metadata.bitDepth,
    mimeType = metadata.mimeType,
    artworkPath = metadata.artworkPath,
    metadataScanned = true
)

private enum class MainTab { LISTEN, LIBRARY, SEARCH, AUDIO }
private enum class LibraryMode { TRACKS, ALBUMS, ARTISTS, FAVORITES }
private enum class TrackSort { ADDED, TITLE, ARTIST, ALBUM }
private data class UsbAudioInfo(
    val name: String,
    val id: Int,
    val sampleRates: List<Int>,
    val encodings: List<String>,
    val channelCounts: List<Int>,
    val bitPerfectFormats: List<String>
)

@OptIn(UnstableApi::class)
@Composable
fun PureDacScreen(contentResolver: ContentResolver) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val tracks = remember {
        mutableStateListOf<AudioTrack>().apply { addAll(loadLibrary(context)) }
    }
    val favorites = remember {
        mutableStateListOf<String>().apply { addAll(loadFavorites(context)) }
    }

    var controller by remember { mutableStateOf<MediaController?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var playbackState by remember { mutableStateOf(Player.STATE_IDLE) }
    var currentIndex by remember { mutableStateOf(-1) }
    var queueTrackIndices by remember { mutableStateOf(tracks.indices.toList()) }
    var playbackError by remember { mutableStateOf<String?>(null) }
    var playbackPosition by remember { mutableStateOf(0L) }
    var durationMs by remember { mutableStateOf(0L) }
    var searchQuery by remember { mutableStateOf("") }
    var isSeeking by remember { mutableStateOf(false) }
    var seekPosition by remember { mutableStateOf(0f) }
    var usbOutputDetected by remember { mutableStateOf(hasUsbAudioOutput(context)) }
    var selectedTab by remember { mutableStateOf(MainTab.LISTEN) }
    var showNowPlaying by remember { mutableStateOf(false) }
    var libraryMode by remember { mutableStateOf(LibraryMode.TRACKS) }
    var usbAudioInfo by remember { mutableStateOf(getUsbAudioInfo(context)) }
    var bitPerfectReport by remember { mutableStateOf(BitPerfectReport.notRequested()) }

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
                    currentIndex = queueTrackIndices.getOrNull(mediaController.currentMediaItemIndex) ?: -1
                    durationMs = mediaController.duration.coerceAtLeast(0L)
                    playbackPosition = 0L
                    playbackError = null
                }

                override fun onPlayerError(error: PlaybackException) {
                    playbackError = "Не удалось воспроизвести файл: ${error.errorCodeName}"
                }
            }
            mediaController.addListener(listener)
            onDispose { mediaController.removeListener(listener) }
        }
    }

    LaunchedEffect(controller) {
        while (true) {
            val activeController = controller
            if (activeController != null) {
                playbackPosition = activeController.currentPosition.coerceAtLeast(0L)
                durationMs = activeController.duration.coerceAtLeast(0L)
                playbackState = activeController.playbackState
                isPlaying = activeController.isPlaying
                val index = activeController.currentMediaItemIndex
                if (index >= 0) currentIndex = queueTrackIndices.getOrNull(index) ?: -1
            }
            delay(350)
        }
    }

    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }
    DisposableEffect(audioManager) {
        val callback = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) {
                usbAudioInfo = getUsbAudioInfo(context)
                usbOutputDetected = usbAudioInfo != null
            }

            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) {
                usbAudioInfo = getUsbAudioInfo(context)
                usbOutputDetected = usbAudioInfo != null
                if (usbAudioInfo == null) bitPerfectReport = BitPerfectReport.notRequested()
            }
        }
        audioManager.registerAudioDeviceCallback(callback, Handler(Looper.getMainLooper()))
        onDispose { audioManager.unregisterAudioDeviceCallback(callback) }
    }

    fun persistTracks() = saveLibrary(context, tracks)
    fun persistFavorites() = saveFavorites(context, favorites)

    fun toggleFavorite(track: AudioTrack) {
        val key = track.uri.toString()
        if (favorites.contains(key)) favorites.remove(key) else favorites.add(key)
        persistFavorites()
    }

    fun playQueue(indices: List<Int>, startTrackIndex: Int = 0) {
        val mediaController = controller ?: return
        val safeIndices = indices.filter { it in tracks.indices }.distinct()
        if (safeIndices.isEmpty()) return
        val start = startTrackIndex.coerceIn(0, safeIndices.lastIndex)
        queueTrackIndices = safeIndices
        currentIndex = safeIndices[start]
        playbackError = null
        val selectedTrack = tracks[safeIndices[start]]
        bitPerfectReport = UsbBitPerfectController.request(
            context = context,
            sampleRate = selectedTrack.sampleRate,
            bitDepth = selectedTrack.bitDepth,
            channels = selectedTrack.channels
        )
        mediaController.setMediaItems(
            safeIndices.map { buildMediaItems(listOf(tracks[it])).first() },
            start,
            0L
        )
        mediaController.prepare()
        mediaController.play()
    }

    fun playTrack(index: Int) {
        if (index !in tracks.indices) return
        playQueue(tracks.indices.toList(), index)
    }

    suspend fun importAudioUris(uris: List<Uri>, permissionUri: Uri? = null) {
        uris.distinct().forEach { uri ->
            if (tracks.none { it.uri == uri }) {
                val fileName = withContext(Dispatchers.IO) {
                    queryDisplayName(contentResolver, uri)
                }
                if (isSupportedMedia3Format(fileName)) {
                    val metadata = withContext(Dispatchers.IO) {
                        AudioMetadataReader.read(context, uri, fileName)
                    }
                    tracks.add(toAudioTrack(uri, metadata).copy(permissionUri = permissionUri ?: uri))
                }
            }
        }
        persistTracks()
    }

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            try {
                contentResolver.takePersistableUriPermission(
                    treeUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
                // Some providers do not offer persistable folder grants.
            }
            coroutineScope.launch {
                val fileUris = withContext(Dispatchers.IO) {
                    val root = DocumentFile.fromTreeUri(context, treeUri)
                    root?.let { collectSupportedAudioDocumentUris(it) } ?: emptyList()
                }
                importAudioUris(fileUris, permissionUri = treeUri)
            }
        }
    }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        coroutineScope.launch {
            uris.distinct().forEach { uri ->
                try {
                    contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: SecurityException) {
                    // Temporary access remains valid for the current process.
                }
            }
            importAudioUris(uris)
        }
    }

    // One-time migration: enrich libraries created by earlier PureDAC versions
    // without asking the user to select files again.
    LaunchedEffect(Unit) {
        val pending = tracks.filter { !it.metadataScanned }
        pending.forEach { oldTrack ->
            val metadata = withContext(Dispatchers.IO) {
                val fileName = queryDisplayName(contentResolver, oldTrack.uri)
                AudioMetadataReader.read(context, oldTrack.uri, fileName)
            }
            val index = tracks.indexOfFirst { it.uri == oldTrack.uri }
            if (index >= 0) tracks[index] = toAudioTrack(oldTrack.uri, metadata)
        }
        if (pending.isNotEmpty()) saveLibrary(context, tracks)
    }

    if (showNowPlaying) {
        NowPlayingScreen(
            track = tracks.getOrNull(currentIndex),
            isPlaying = isPlaying,
            playbackError = playbackError,
            playbackState = playbackState,
            playbackPosition = playbackPosition,
            durationMs = durationMs,
            isFavorite = tracks.getOrNull(currentIndex)?.let { favorites.contains(it.uri.toString()) } == true,
            isUsbConnected = usbOutputDetected,
            bitPerfectReport = bitPerfectReport,
            isSeeking = isSeeking,
            seekPosition = seekPosition,
            shuffleEnabled = controller?.shuffleModeEnabled == true,
            repeatMode = controller?.repeatMode ?: Player.REPEAT_MODE_OFF,
            onClose = { showNowPlaying = false },
            onTogglePlay = {
                controller?.let { if (it.isPlaying) it.pause() else it.play() }
            },
            onPrevious = { controller?.seekToPreviousMediaItem() },
            onNext = { controller?.seekToNextMediaItem() },
            onSeekChange = {
                isSeeking = true
                seekPosition = it
            },
            onSeekFinished = {
                controller?.seekTo(seekPosition.toLong())
                isSeeking = false
            },
            onToggleFavorite = {
                tracks.getOrNull(currentIndex)?.let { toggleFavorite(it) }
            },
            onToggleShuffle = {
                controller?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled }
            },
            onToggleRepeat = {
                controller?.let {
                    it.repeatMode = when (it.repeatMode) {
                        Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                        Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                        else -> Player.REPEAT_MODE_OFF
                    }
                }
            }
        )
    } else {
        Scaffold(
            containerColor = PageBackground,
            bottomBar = {
                Column {
                    val activeTrack = tracks.getOrNull(currentIndex)
                    if (activeTrack != null) {
                        MiniPlayer(
                            track = activeTrack,
                            index = currentIndex,
                            isPlaying = isPlaying,
                            onOpen = { showNowPlaying = true },
                            onTogglePlay = {
                                controller?.let { if (it.isPlaying) it.pause() else it.play() }
                            },
                            onNext = { controller?.seekToNextMediaItem() }
                        )
                    }
                    NavigationBar(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            .clip(RoundedCornerShape(28.dp)),
                        containerColor = Color.White.copy(alpha = 0.96f),
                        contentColor = MainText,
                        tonalElevation = 10.dp
                    ) {
                        NavigationBarItem(
                            selected = selectedTab == MainTab.LISTEN,
                            onClick = { selectedTab = MainTab.LISTEN },
                            icon = { Icon(Icons.Filled.Home, contentDescription = "Главная") },
                            label = { Text("Слушать") },
                            colors = navColors()
                        )
                        NavigationBarItem(
                            selected = selectedTab == MainTab.LIBRARY,
                            onClick = { selectedTab = MainTab.LIBRARY },
                            icon = { Icon(Icons.Filled.LibraryMusic, contentDescription = "Медиатека") },
                            label = { Text("Медиатека") },
                            colors = navColors()
                        )
                        NavigationBarItem(
                            selected = selectedTab == MainTab.SEARCH,
                            onClick = { selectedTab = MainTab.SEARCH },
                            icon = { Icon(Icons.Filled.Search, contentDescription = "Поиск") },
                            label = { Text("Поиск") },
                            colors = navColors()
                        )
                        NavigationBarItem(
                            selected = selectedTab == MainTab.AUDIO,
                            onClick = { selectedTab = MainTab.AUDIO },
                            icon = { Icon(Icons.Filled.Headphones, contentDescription = "Аудио") },
                            label = { Text("Аудио") },
                            colors = navColors()
                        )
                    }
                }
            }
        ) { innerPadding ->
            when (selectedTab) {
                MainTab.LISTEN -> HomeScreen(
                    tracks = tracks,
                    favorites = favorites,
                    isUsbConnected = usbOutputDetected,
                    onAddMusic = {
                        picker.launch(arrayOf("audio/*", "application/octet-stream"))
                    },
                    onAddFolder = { folderPicker.launch(null) },
                    onOpenLibrary = { selectedTab = MainTab.LIBRARY; libraryMode = LibraryMode.TRACKS },
                    onOpenFavorites = { selectedTab = MainTab.LIBRARY; libraryMode = LibraryMode.FAVORITES },
                    onPlay = { playTrack(it) },
                    onFavorite = { toggleFavorite(it) },
                    currentIndex = currentIndex,
                    isPlaying = isPlaying,
                    modifier = Modifier.padding(innerPadding)
                )

                MainTab.LIBRARY -> LibraryScreen(
                    tracks = tracks,
                    favorites = favorites,
                    mode = libraryMode,
                    onModeChange = { libraryMode = it },
                    onAddMusic = {
                        picker.launch(arrayOf("audio/flac", "audio/*", "application/octet-stream"))
                    },
                    onAddFolder = { folderPicker.launch(null) },
                    onPlay = { playTrack(it) },
                    onPlayQueue = { playQueue(it) },
                    onFavorite = { toggleFavorite(it) },
                    currentIndex = currentIndex,
                    isPlaying = isPlaying,
                    onRemove = { track ->
                        val removedIndex = tracks.indexOf(track)
                        val currentUri = tracks.getOrNull(currentIndex)?.uri
                        val wasPlaying = controller?.isPlaying == true
                        val oldPosition = controller?.currentPosition ?: 0L

                        tracks.remove(track)
                        favorites.remove(track.uri.toString())
                        persistTracks()
                        persistFavorites()

                        val newCurrentIndex = currentUri?.let { uri ->
                            tracks.indexOfFirst { it.uri == uri }
                        } ?: -1

                        if (newCurrentIndex >= 0) {
                            queueTrackIndices = tracks.indices.toList()
                            currentIndex = newCurrentIndex
                            controller?.setMediaItems(buildMediaItems(tracks), newCurrentIndex, oldPosition)
                            controller?.prepare()
                            if (wasPlaying) controller?.play()
                        } else if (currentUri == track.uri || tracks.isEmpty()) {
                            controller?.stop()
                            controller?.clearMediaItems()
                            queueTrackIndices = emptyList()
                            currentIndex = -1
                            isPlaying = false
                        } else if (removedIndex in 0 until currentIndex) {
                            currentIndex -= 1
                        }
                    },
                    modifier = Modifier.padding(innerPadding)
                )

                MainTab.SEARCH -> SearchScreen(
                    tracks = tracks,
                    favorites = favorites,
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    onPlay = { playTrack(it) },
                    onFavorite = { toggleFavorite(it) },
                    currentIndex = currentIndex,
                    isPlaying = isPlaying,
                    modifier = Modifier.padding(innerPadding)
                )

                MainTab.AUDIO -> AudioDiagnosticsScreen(
                    usbInfo = usbAudioInfo,
                    currentTrack = tracks.getOrNull(currentIndex),
                    totalTracks = tracks.size,
                    bitPerfectReport = bitPerfectReport,
                    onRequestBitPerfect = {
                        tracks.getOrNull(currentIndex)?.let { track ->
                            bitPerfectReport = UsbBitPerfectController.request(
                                context = context,
                                sampleRate = track.sampleRate,
                                bitDepth = track.bitDepth,
                                channels = track.channels
                            )
                        }
                    },
                    modifier = Modifier.padding(innerPadding)
                )
            }
        }
    }
}

@Composable
private fun navColors() = NavigationBarItemDefaults.colors(
    selectedIconColor = Accent,
    selectedTextColor = Accent,
    indicatorColor = Color(0xFFE7F1FF),
    unselectedIconColor = Color(0xFF8C8C93),
    unselectedTextColor = Color(0xFF8C8C93)
)

@Composable
private fun HomeScreen(
    tracks: List<AudioTrack>,
    favorites: List<String>,
    isUsbConnected: Boolean,
    onAddMusic: () -> Unit,
    onAddFolder: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenFavorites: () -> Unit,
    onPlay: (Int) -> Unit,
    onFavorite: (AudioTrack) -> Unit,
    currentIndex: Int,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("puredac", style = MaterialTheme.typography.titleMedium, color = MainText, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.4).sp)
                    Text(
                        "Слушай своё",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MainText,
                        fontWeight = FontWeight.Bold
                    )
                }
                Surface(shape = CircleShape, color = if (isUsbConnected) Color(0xFFE4F5E9) else Color(0xFFECECF0)) {
                    Text(
                        if (isUsbConnected) "USB подключён" else "Локальная музыка",
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isUsbConnected) Color(0xFF247A42) else SecondaryText
                    )
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth().height(190.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Accent)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF101114), Color(0xFF1E2D43), Color(0xFF164A83))
                            )
                        )
                        .padding(22.dp)
                ) {
                    Column(
                        modifier = Modifier.align(Alignment.CenterStart),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("YOUR SOUND · OFFLINE", color = Color.White.copy(alpha = 0.74f), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
                        Text(
                            "Твоя коллекция.\\nВ твоём контроле.",
                            color = Color.White,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "${tracks.size} композиций на устройстве",
                            color = Color.White.copy(alpha = 0.82f),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Icon(
                        Icons.Filled.MusicNote,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.14f),
                        modifier = Modifier.align(Alignment.CenterEnd).size(130.dp)
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onAddMusic,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Accent)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(5.dp))
                    Text("Файлы")
                }
                OutlinedButton(
                    onClick = onAddFolder,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.FolderOpen, contentDescription = null)
                    Spacer(Modifier.width(5.dp))
                    Text("Папка")
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                QuickTile(
                    title = "Вся музыка",
                    subtitle = "${tracks.size} треков",
                    icon = Icons.Filled.LibraryMusic,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenLibrary
                )
                QuickTile(
                    title = "Избранное",
                    subtitle = "${favorites.size} треков",
                    icon = Icons.Filled.Favorite,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenFavorites
                )
            }
        }

        if (tracks.isNotEmpty()) {
            item {
                SectionHeader("Недавно добавленные", action = "Все треки", onAction = onOpenLibrary)
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    itemsIndexed(tracks.takeLast(12).reversed()) { _, track ->
                        val originalIndex = tracks.indexOf(track)
                        Column(modifier = Modifier.width(142.dp)) {
                            Box(modifier = Modifier.fillMaxWidth().aspectRatio(1f).clickable { onPlay(originalIndex) }) {
                                CoverArt(track.name, Modifier.fillMaxSize(), 18.dp, track.artworkPath)
                                if (originalIndex == currentIndex && isPlaying) {
                                    Surface(
                                        color = Accent,
                                        shape = CircleShape,
                                        modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp)
                                    ) {
                                        Icon(Icons.Filled.PlayArrow, contentDescription = "Играет", tint = Color.White, modifier = Modifier.padding(4.dp).size(19.dp))
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(track.name, style = MaterialTheme.typography.bodyMedium, color = MainText, maxLines = 2, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
                            Text(
                                track.artist.ifBlank { "Локальный файл · FLAC" },
                                style = MaterialTheme.typography.bodySmall,
                                color = SecondaryText,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        } else {
            item {
                EmptyLibraryCard(onAddMusic)
            }
        }

        item {
            SectionHeader("Твоя медиатека", action = "Открыть", onAction = onOpenLibrary)
            Text(
                "Только твои файлы. Никаких рекомендаций из сети и онлайн-каталогов.",
                style = MaterialTheme.typography.bodyMedium,
                color = SecondaryText
            )
        }

        if (tracks.isNotEmpty()) {
            itemsIndexed(tracks.take(5), key = { _, track -> track.uri.toString() }) { _, track ->
                val index = tracks.indexOf(track)
                TrackRow(
                    track = track,
                    index = index,
                    isCurrent = index == currentIndex,
                    isPlaying = isPlaying,
                    isFavorite = favorites.contains(track.uri.toString()),
                    onPlay = { onPlay(index) },
                    onFavorite = { onFavorite(track) }
                )
            }
        }
    }
}

@Composable
private fun LibraryScreen(
    tracks: List<AudioTrack>,
    favorites: List<String>,
    mode: LibraryMode,
    onModeChange: (LibraryMode) -> Unit,
    onAddMusic: () -> Unit,
    onAddFolder: () -> Unit,
    onPlay: (Int) -> Unit,
    onPlayQueue: (List<Int>) -> Unit,
    onFavorite: (AudioTrack) -> Unit,
    currentIndex: Int,
    isPlaying: Boolean,
    onRemove: (AudioTrack) -> Unit,
    modifier: Modifier = Modifier
) {
    var sortMode by remember { mutableStateOf(TrackSort.ADDED) }
    val visible = tracks.withIndex().filter {
        mode != LibraryMode.FAVORITES || favorites.contains(it.value.uri.toString())
    }
    val sortedTracks = when (sortMode) {
        TrackSort.ADDED -> visible
        TrackSort.TITLE -> visible.sortedBy { it.value.name.lowercase() }
        TrackSort.ARTIST -> visible.sortedBy { it.value.artist.ifBlank { it.value.albumArtist }.lowercase() }
        TrackSort.ALBUM -> visible.sortedBy { it.value.album.lowercase() }
    }
    val albums = visible.groupBy {
        val track = it.value
        track.album.ifBlank { "Без названия" } to track.albumArtist.ifBlank { track.artist }
    }.toList().sortedBy { it.first.first.lowercase() }
    val artists = visible.groupBy {
        it.value.artist.ifBlank { it.value.albumArtist.ifBlank { "Неизвестный исполнитель" } }
    }.toList().sortedBy { it.first.lowercase() }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("ТВОЯ КОЛЛЕКЦИЯ", style = MaterialTheme.typography.labelSmall, color = Accent, fontWeight = FontWeight.Bold)
                    Text("Медиатека", style = MaterialTheme.typography.headlineLarge, color = MainText, fontWeight = FontWeight.Bold)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onAddFolder) {
                        Icon(Icons.Filled.FolderOpen, contentDescription = "Добавить папку", tint = Accent, modifier = Modifier.size(24.dp))
                    }
                    IconButton(onClick = onAddMusic) {
                        Icon(Icons.Filled.Add, contentDescription = "Добавить музыку", tint = Accent, modifier = Modifier.size(28.dp))
                    }
                }
            }
        }
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                FilterPill("Треки", selected = mode == LibraryMode.TRACKS) { onModeChange(LibraryMode.TRACKS) }
                FilterPill("Альбомы", selected = mode == LibraryMode.ALBUMS) { onModeChange(LibraryMode.ALBUMS) }
                FilterPill("Исполнители", selected = mode == LibraryMode.ARTISTS) { onModeChange(LibraryMode.ARTISTS) }
                FilterPill("Избранное", selected = mode == LibraryMode.FAVORITES) { onModeChange(LibraryMode.FAVORITES) }
            }
        }
        item {
            val countLabel = when (mode) {
                LibraryMode.ALBUMS -> "${albums.size} альбомов"
                LibraryMode.ARTISTS -> "${artists.size} исполнителей"
                LibraryMode.FAVORITES -> "${visible.size} в избранном"
                else -> "${visible.size} композиций"
            }
            Text(countLabel, style = MaterialTheme.typography.titleSmall, color = SecondaryText)
        }
        if (visible.isEmpty()) {
            item { EmptyLibraryCard(onAddMusic) }
        } else when (mode) {
            LibraryMode.ALBUMS -> {
                itemsIndexed(albums, key = { _, group -> "${group.first.first}|${group.first.second}" }) { _, group ->
                    val first = group.second.first()
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { onPlayQueue(group.second.map { it.index }) }.padding(vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CoverArt(first.value.name, Modifier.size(64.dp), 11.dp, first.value.artworkPath)
                        Spacer(Modifier.width(13.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(group.first.first, style = MaterialTheme.typography.bodyLarge, color = MainText, fontWeight = FontWeight.SemiBold)
                            Text(group.first.second.ifBlank { "Исполнитель неизвестен" }, style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                            Text("${group.second.size} треков · ${first.value.year}", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                        }
                    }
                    Divider()
                }
            }
            LibraryMode.ARTISTS -> {
                itemsIndexed(artists, key = { _, group -> group.first }) { _, group ->
                    val first = group.second.first()
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { onPlayQueue(group.second.map { it.index }) }.padding(vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CoverArt(group.first, Modifier.size(58.dp), 29.dp, first.value.artworkPath)
                        Spacer(Modifier.width(13.dp))
                        Column {
                            Text(group.first, style = MaterialTheme.typography.bodyLarge, color = MainText, fontWeight = FontWeight.SemiBold)
                            Text("${group.second.size} треков в коллекции", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                        }
                    }
                    Divider()
                }
            }
            else -> {
                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterPill("Добавлено", selected = sortMode == TrackSort.ADDED) { sortMode = TrackSort.ADDED }
                        FilterPill("Название", selected = sortMode == TrackSort.TITLE) { sortMode = TrackSort.TITLE }
                        FilterPill("Исполнитель", selected = sortMode == TrackSort.ARTIST) { sortMode = TrackSort.ARTIST }
                        FilterPill("Альбом", selected = sortMode == TrackSort.ALBUM) { sortMode = TrackSort.ALBUM }
                    }
                }
                itemsIndexed(sortedTracks, key = { _, indexed -> indexed.value.uri.toString() }) { _, indexed ->
                    TrackRow(
                        track = indexed.value,
                        index = indexed.index,
                        isCurrent = indexed.index == currentIndex,
                        isPlaying = isPlaying,
                        isFavorite = favorites.contains(indexed.value.uri.toString()),
                        onPlay = { onPlay(indexed.index) },
                        onFavorite = { onFavorite(indexed.value) },
                        onRemove = { onRemove(indexed.value) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchScreen(
    tracks: List<AudioTrack>,
    favorites: List<String>,
    query: String,
    onQueryChange: (String) -> Unit,
    onPlay: (Int) -> Unit,
    onFavorite: (AudioTrack) -> Unit,
    currentIndex: Int,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val results = tracks.withIndex().filter { indexed ->
        val track = indexed.value
        query.isNotBlank() && listOf(track.name, track.artist, track.album, track.albumArtist, track.genre, track.year)
            .any { it.contains(query.trim(), ignoreCase = true) }
    }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Поиск", style = MaterialTheme.typography.headlineLarge, color = MainText, fontWeight = FontWeight.Bold)
            Text("Найди музыку в своей коллекции", style = MaterialTheme.typography.bodyMedium, color = SecondaryText)
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(15.dp),
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = SecondaryText) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Filled.Close, contentDescription = "Очистить")
                        }
                    }
                },
                placeholder = { Text("Исполнитель, трек или альбом") }
            )
        }
        if (query.isBlank()) {
            item {
                Text("ПОИСК ПО ЛОКАЛЬНЫМ ФАЙЛАМ", style = MaterialTheme.typography.labelMedium, color = SecondaryText, fontWeight = FontWeight.Bold)
                Text(
                    "Поиск учитывает названия треков, исполнителей, альбомов и жанры. Всё работает локально.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SecondaryText
                )
            }
        } else if (results.isEmpty()) {
            item {
                Text("Ничего не найдено", style = MaterialTheme.typography.titleMedium, color = MainText)
                Text("Попробуй изменить запрос.", style = MaterialTheme.typography.bodyMedium, color = SecondaryText)
            }
        } else {
            item {
                Text("РЕЗУЛЬТАТЫ · ${results.size}", style = MaterialTheme.typography.labelMedium, color = SecondaryText, fontWeight = FontWeight.Bold)
            }
            itemsIndexed(results, key = { _, indexed -> indexed.value.uri.toString() }) { _, indexed ->
                TrackRow(
                    track = indexed.value,
                    index = indexed.index,
                    isCurrent = indexed.index == currentIndex,
                    isPlaying = isPlaying,
                    isFavorite = favorites.contains(indexed.value.uri.toString()),
                    onPlay = { onPlay(indexed.index) },
                    onFavorite = { onFavorite(indexed.value) }
                )
            }
        }
    }
}

@Composable
private fun QuickTile(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFFE7F1FF)) {
                Icon(icon, contentDescription = null, tint = Accent, modifier = Modifier.padding(9.dp).size(22.dp))
            }
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, color = MainText, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = SecondaryText)
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, action: String? = null, onAction: (() -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = MainText, fontWeight = FontWeight.Bold)
        if (action != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(action, color = Accent, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun FilterPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.clip(CircleShape).clickable(onClick = onClick),
        color = if (selected) Accent else Color.White,
        shape = CircleShape
    ) {
        Text(
            label,
            modifier = Modifier.padding(horizontal = 17.dp, vertical = 9.dp),
            color = if (selected) Color.White else MainText,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun TrackRow(
    track: AudioTrack,
    index: Int,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isFavorite: Boolean,
    onPlay: () -> Unit,
    onFavorite: () -> Unit,
    onRemove: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onPlay).padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(52.dp)) {
            CoverArt(track.name, Modifier.fillMaxSize(), 9.dp, track.artworkPath)
            if (isCurrent && isPlaying) {
                Surface(
                    modifier = Modifier.align(Alignment.BottomEnd).padding(2.dp),
                    color = Accent,
                    shape = CircleShape
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = "Играет", tint = Color.White, modifier = Modifier.padding(2.dp).size(15.dp))
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                track.name,
                style = MaterialTheme.typography.bodyLarge,
                color = if (isCurrent) Accent else MainText,
                fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                if (isCurrent && isPlaying) "Сейчас играет" else track.artist.ifBlank { "Локальный файл · FLAC" },
                style = MaterialTheme.typography.bodySmall,
                color = SecondaryText,
                maxLines = 1
            )
        }
        IconButton(onClick = onFavorite) {
            Icon(
                if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                contentDescription = if (isFavorite) "Убрать из избранного" else "В избранное",
                tint = if (isFavorite) Accent else SecondaryText,
                modifier = Modifier.size(21.dp)
            )
        }
        if (onRemove != null) {
            TextButton(onClick = onRemove) {
                Text("⋯", color = SecondaryText, fontSize = 22.sp)
            }
        }
    }
}

@Composable
private fun CoverArt(
    name: String,
    modifier: Modifier = Modifier,
    radius: androidx.compose.ui.unit.Dp = 14.dp,
    artworkPath: String? = null
) {
    val bitmap by produceState<ImageBitmap?>(initialValue = null, key1 = artworkPath) {
        value = withContext(Dispatchers.IO) {
            artworkPath?.let { path ->
                runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull()
            }
        }
    }
    val loadedBitmap = bitmap
    if (loadedBitmap != null) {
        Image(
            bitmap = loadedBitmap,
            contentDescription = "Обложка альбома",
            contentScale = ContentScale.Crop,
            modifier = modifier.clip(RoundedCornerShape(radius))
        )
    } else {
        val colors = palettes[(name.hashCode() and 0x7fffffff) % palettes.size]
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(radius))
                .background(Brush.linearGradient(colors))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = 0.26f), Color.Transparent),
                            radius = 220f
                        )
                    )
            )
            Icon(
                Icons.Filled.MusicNote,
                contentDescription = "Обложка",
                tint = Color.White.copy(alpha = 0.86f),
                modifier = Modifier.align(Alignment.Center).size(30.dp)
            )
            Text(
                "PUREDAC",
                modifier = Modifier.align(Alignment.BottomStart).padding(7.dp),
                color = Color.White.copy(alpha = 0.72f),
                style = MaterialTheme.typography.labelSmall,
                fontSize = 7.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun EmptyLibraryCard(onAddMusic: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Icon(Icons.Filled.Album, contentDescription = null, tint = Accent, modifier = Modifier.size(42.dp))
            Text("Здесь будет твоя музыка", style = MaterialTheme.typography.titleMedium, color = MainText, fontWeight = FontWeight.Bold)
            Text(
                "Добавь FLAC-файлы с телефона — они появятся в медиатеке.",
                style = MaterialTheme.typography.bodyMedium,
                color = SecondaryText
            )
            Button(onClick = onAddMusic, shape = RoundedCornerShape(12.dp)) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(5.dp))
                Text("Добавить музыку")
            }
        }
    }
}

@Composable
private fun MiniPlayer(
    track: AudioTrack,
    index: Int,
    isPlaying: Boolean,
    onOpen: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 5.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFFFFFFFF))
            .clickable(onClick = onOpen)
            .padding(start = 9.dp, end = 7.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CoverArt(track.name, Modifier.size(42.dp), 7.dp, track.artworkPath)
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(track.name, style = MaterialTheme.typography.bodyMedium, color = MainText, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                track.artist.ifBlank { "Локальное воспроизведение" },
                style = MaterialTheme.typography.bodySmall,
                color = SecondaryText
            )
        }
        IconButton(onClick = onTogglePlay) {
            Icon(if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = if (isPlaying) "Пауза" else "Воспроизвести", tint = MainText, modifier = Modifier.size(25.dp))
        }
        IconButton(onClick = onNext) {
            Icon(Icons.Filled.SkipNext, contentDescription = "Следующий трек", tint = MainText, modifier = Modifier.size(24.dp))
        }
    }
}

@Composable
private fun NowPlayingScreen(
    track: AudioTrack?,
    isPlaying: Boolean,
    playbackError: String?,
    playbackState: Int,
    playbackPosition: Long,
    durationMs: Long,
    isFavorite: Boolean,
    isUsbConnected: Boolean,
    isSeeking: Boolean,
    seekPosition: Float,
    shuffleEnabled: Boolean,
    repeatMode: Int,
    bitPerfectReport: BitPerfectReport,
    onClose: () -> Unit,
    onTogglePlay: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeekChange: (Float) -> Unit,
    onSeekFinished: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit
) {
    val safeDuration = durationMs.coerceAtLeast(1L).toFloat()
    val shownPosition = if (isSeeking) seekPosition else playbackPosition.toFloat().coerceIn(0f, safeDuration)

    Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFFF5F5F7)) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onClose) {
                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Свернуть плеер", tint = MainText, modifier = Modifier.size(32.dp))
                }
                Spacer(Modifier.weight(1f))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("СЕЙЧАС ИГРАЕТ", style = MaterialTheme.typography.labelSmall, color = SecondaryText, fontWeight = FontWeight.Bold)
                    Text("Из твоей медиатеки", style = MaterialTheme.typography.bodySmall, color = MainText)
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onToggleFavorite, enabled = track != null) {
                    Icon(
                        if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = "Избранное",
                        tint = if (isFavorite) Accent else MainText
                    )
                }
            }

            CoverArt(
                track?.name ?: "PureDAC",
                Modifier.fillMaxWidth().padding(horizontal = 18.dp).aspectRatio(1f),
                24.dp,
                track?.artworkPath
            )

            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    track?.name ?: "Ничего не играет",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MainText,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(5.dp))
                Text(
                    playbackError ?: when (playbackState) {
                        Player.STATE_BUFFERING -> "Загрузка…"
                        Player.STATE_READY -> if (isPlaying) "Локальный файл · Воспроизводится" else "Локальный файл · Пауза"
                        Player.STATE_ENDED -> "Композиция завершена"
                        else -> "Локальный файл · FLAC"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (playbackError != null) Accent else SecondaryText
                )
                if (track?.artist.orEmpty().isNotBlank()) {
                    Text(track?.artist.orEmpty(), style = MaterialTheme.typography.titleMedium, color = SecondaryText)
                }
                val formatDetails = track?.let {
                    buildList {
                        if (it.sampleRate > 0) add("${it.sampleRate / 1000.0} kHz")
                        if (it.bitDepth > 0) add("${it.bitDepth}-bit")
                        if (it.channels > 0) add(if (it.channels == 1) "Mono" else if (it.channels == 2) "Stereo" else "${it.channels} ch")
                        if (it.bitrate > 0) add("${it.bitrate / 1000} kbps")
                    }.joinToString(" · ")
                }.orEmpty()
                if (formatDetails.isNotBlank()) {
                    Text(formatDetails, style = MaterialTheme.typography.labelMedium, color = SecondaryText)
                }
                Spacer(Modifier.height(13.dp))
                Slider(
                    value = shownPosition.coerceIn(0f, safeDuration),
                    onValueChange = onSeekChange,
                    onValueChangeFinished = onSeekFinished,
                    valueRange = 0f..safeDuration,
                    enabled = track != null && durationMs > 0L
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(formatTime(if (isSeeking) seekPosition.toLong() else playbackPosition), style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                    Text("-${formatTime((durationMs - if (isSeeking) seekPosition.toLong() else playbackPosition).coerceAtLeast(0L))}", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                }
            }

            Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onToggleShuffle) {
                        Icon(Icons.Filled.Shuffle, contentDescription = "Перемешать", tint = if (shuffleEnabled) Accent else SecondaryText, modifier = Modifier.size(23.dp))
                    }
                    IconButton(onClick = onPrevious) {
                        Icon(Icons.Filled.SkipPrevious, contentDescription = "Предыдущая", tint = MainText, modifier = Modifier.size(38.dp))
                    }
                    Surface(
                        shape = CircleShape,
                        color = Accent,
                        modifier = Modifier.size(74.dp).clickable(onClick = onTogglePlay)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (isPlaying) "Пауза" else "Воспроизвести",
                                tint = Color.White,
                                modifier = Modifier.size(38.dp)
                            )
                        }
                    }
                    IconButton(onClick = onNext) {
                        Icon(Icons.Filled.SkipNext, contentDescription = "Следующая", tint = MainText, modifier = Modifier.size(38.dp))
                    }
                    IconButton(onClick = onToggleRepeat) {
                        Icon(
                            if (repeatMode == Player.REPEAT_MODE_ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                            contentDescription = "Повтор",
                            tint = if (repeatMode != Player.REPEAT_MODE_OFF) Accent else SecondaryText,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                }
                Spacer(Modifier.height(18.dp))
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            if (isUsbConnected) "USB-аудиоустройство обнаружено" else "Вывод звука через Android",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isUsbConnected) Color(0xFF247A42) else SecondaryText
                        )
                    }
                }
                Text(
                    bitPerfectReport.title,
                    modifier = Modifier.padding(top = 8.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (bitPerfectReport.requestAccepted) Color(0xFF247A42) else SecondaryText
                )
                Text(
                    bitPerfectReport.detail,
                    modifier = Modifier.padding(top = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = SecondaryText,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun AudioDiagnosticsScreen(
    usbInfo: UsbAudioInfo?,
    currentTrack: AudioTrack?,
    totalTracks: Int,
    bitPerfectReport: BitPerfectReport,
    onRequestBitPerfect: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("PUREDAC AUDIO", style = MaterialTheme.typography.labelSmall, color = Accent, fontWeight = FontWeight.Bold)
            Text("Аудиосистема", style = MaterialTheme.typography.headlineLarge, color = MainText, fontWeight = FontWeight.Bold)
            Text("Локальная диагностика аудиовыхода и музыкального файла.", style = MaterialTheme.typography.bodyMedium, color = SecondaryText)
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Headphones, contentDescription = null, tint = Accent, modifier = Modifier.size(25.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("USB-аудиовыход", style = MaterialTheme.typography.titleMedium, color = MainText, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        if (usbInfo != null) "Устройство обнаружено" else "USB DAC не обнаружен",
                        color = if (usbInfo != null) Color(0xFF247A42) else Accent,
                        style = MaterialTheme.typography.titleSmall
                    )
                    if (usbInfo != null) {
                        Text(usbInfo.name, style = MaterialTheme.typography.bodyLarge, color = MainText)
                        Text("ID устройства: ${usbInfo.id}", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                        Divider()
                        Text("Поддерживаемые частоты дискретизации", style = MaterialTheme.typography.labelLarge, color = MainText)
                        Text(
                            if (usbInfo.sampleRates.isEmpty()) "Android не предоставил список частот"
                            else usbInfo.sampleRates.sorted().joinToString(" · ") { "${it / 1000.0} kHz" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = SecondaryText
                        )
                        Text("Форматы PCM", style = MaterialTheme.typography.labelLarge, color = MainText)
                        Text(
                            if (usbInfo.encodings.isEmpty()) "Форматы не сообщены системой"
                            else usbInfo.encodings.joinToString(" · "),
                            style = MaterialTheme.typography.bodyMedium,
                            color = SecondaryText
                        )
                        Text(
                            "Каналы: " + if (usbInfo.channelCounts.isEmpty()) "не сообщено"
                            else usbInfo.channelCounts.sorted().joinToString(", "),
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryText
                        )
                        Divider()
                        Text("Системный BIT-PERFECT", style = MaterialTheme.typography.labelLarge, color = MainText)
                        Text(
                            if (usbInfo.bitPerfectFormats.isEmpty())
                                "Прошивка телефона не объявила доступные bit-perfect USB-форматы."
                            else usbInfo.bitPerfectFormats.joinToString(" · "),
                            style = MaterialTheme.typography.bodyMedium,
                            color = SecondaryText
                        )
                    } else {
                        Text(
                            "Подключи Jade JA11 через USB-C. Android должен определить его как USB-аудиоустройство.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SecondaryText
                        )
                    }
                }
            }
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("ТЕКУЩИЙ ФАЙЛ", style = MaterialTheme.typography.labelSmall, color = Accent, fontWeight = FontWeight.Bold)
                    Text(currentTrack?.name ?: "Воспроизведение не начато", style = MaterialTheme.typography.titleMedium, color = MainText, fontWeight = FontWeight.Bold)
                    if (currentTrack != null) {
                        if (currentTrack.artist.isNotBlank()) Text(currentTrack.artist, color = SecondaryText)
                        val specs = buildList {
                            if (currentTrack.sampleRate > 0) add("Частота: ${currentTrack.sampleRate} Hz")
                            if (currentTrack.bitDepth > 0) add("Разрядность: ${currentTrack.bitDepth} bit")
                            if (currentTrack.channels > 0) add("Каналы: ${currentTrack.channels}")
                            if (currentTrack.bitrate > 0) add("Битрейт: ${currentTrack.bitrate / 1000} kbps")
                            if (currentTrack.durationMs > 0) add("Длительность: ${formatTime(currentTrack.durationMs)}")
                        }
                        if (specs.isEmpty()) {
                            Text("Технические параметры файла пока недоступны.", color = SecondaryText)
                        } else {
                            specs.forEach { Text(it, color = SecondaryText, style = MaterialTheme.typography.bodyMedium) }
                        }
                    }
                    Divider()
                    Text("Файлов в медиатеке: $totalTracks", color = SecondaryText, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("BIT-PERFECT · СОСТОЯНИЕ ВЫВОДА", style = MaterialTheme.typography.labelSmall, color = Accent, fontWeight = FontWeight.Bold)
                    Text(bitPerfectReport.title, style = MaterialTheme.typography.titleMedium, color = MainText, fontWeight = FontWeight.Bold)
                    Text(bitPerfectReport.detail, style = MaterialTheme.typography.bodyMedium, color = SecondaryText)
                    Button(onClick = onRequestBitPerfect, enabled = usbInfo != null && currentTrack != null) {
                        Text("Проверить и запросить режим")
                    }
                    Divider()
                    Text(
                        "В PureDAC 0.6 системный BIT_PERFECT запрашивается только для точного совпадения частоты, каналов и PCM 16-bit с режимом, который объявила прошивка. Для 24/32-bit текущий Media3-рендерер не гарантирует сохранение исходной разрядности; приложение не будет помечать такой файл как bit-perfect.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SecondaryText
                    )
                    Text(
                        "Даже принятый Android запрос — не лабораторное подтверждение потока. Нужна проверка на Honor X8b + JadeAudio JA11.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SecondaryText
                    )
                }
            }
        }
    }
}

private fun getUsbAudioInfo(context: Context): UsbAudioInfo? {
    val manager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    val device = manager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).firstOrNull {
        it.type == AudioDeviceInfo.TYPE_USB_DEVICE || it.type == AudioDeviceInfo.TYPE_USB_HEADSET
    } ?: return null

    val encodings = device.encodings.toList().mapNotNull { encoding ->
        when (encoding) {
            android.media.AudioFormat.ENCODING_PCM_8BIT -> "PCM 8-bit"
            android.media.AudioFormat.ENCODING_PCM_16BIT -> "PCM 16-bit"
            android.media.AudioFormat.ENCODING_PCM_24BIT_PACKED -> "PCM 24-bit"
            android.media.AudioFormat.ENCODING_PCM_32BIT -> "PCM 32-bit"
            android.media.AudioFormat.ENCODING_PCM_FLOAT -> "PCM Float"
            else -> null
        }
    }.distinct()

    val bitPerfectFormats = if (Build.VERSION.SDK_INT >= 34) {
        runCatching {
            manager.getSupportedMixerAttributes(device)
                .filter { it.mixerBehavior == android.media.AudioMixerAttributes.MIXER_BEHAVIOR_BIT_PERFECT }
                .map { mixer ->
                    val format = mixer.format
                    val encoding = when (format.encoding) {
                        android.media.AudioFormat.ENCODING_PCM_16BIT -> "PCM 16-bit"
                        android.media.AudioFormat.ENCODING_PCM_24BIT_PACKED -> "PCM 24-bit"
                        android.media.AudioFormat.ENCODING_PCM_32BIT -> "PCM 32-bit"
                        else -> "encoding ${format.encoding}"
                    }
                    "$encoding · ${format.sampleRate} Hz · ${format.channelCount} ch"
                }
                .distinct()
        }.getOrDefault(emptyList())
    } else emptyList()

    return UsbAudioInfo(
        name = device.productName?.toString()?.takeIf { it.isNotBlank() } ?: "USB Audio Device",
        id = device.id,
        sampleRates = device.sampleRates.toList().filter { it > 0 }.distinct(),
        encodings = encodings,
        channelCounts = device.channelCounts.toList().filter { it > 0 }.distinct(),
        bitPerfectFormats = bitPerfectFormats
    )
}

private fun buildMediaItems(tracks: List<AudioTrack>): List<MediaItem> =
    tracks.map { track ->
        val metadataBuilder = MediaMetadata.Builder()
            .setTitle(track.name)
            .setArtist(track.artist)
            .setAlbumTitle(track.album)
        track.artworkPath?.let { path ->
            metadataBuilder.setArtworkUri(Uri.fromFile(java.io.File(path)))
        }
        MediaItem.Builder()
            .setUri(track.uri)
            .setMediaMetadata(metadataBuilder.build())
            .build()
    }

/** Formats enabled in the current Media3 playback path. Other lossless codecs require the planned decoder layer. */
private fun isSupportedMedia3Format(fileName: String): Boolean {
    val extension = fileName.substringAfterLast('.', "").lowercase()
    return extension in setOf("flac", "wav", "mp3", "m4a", "mp4", "aac", "ogg", "oga", "opus")
}

private fun collectSupportedAudioDocumentUris(root: DocumentFile): List<Uri> {
    val result = mutableListOf<Uri>()
    val pending = ArrayDeque<DocumentFile>()
    pending.add(root)
    while (pending.isNotEmpty()) {
        val document = pending.removeLast()
        if (document.isDirectory) {
            document.listFiles().forEach { child ->
                if (child.isDirectory) pending.add(child)
                else if (child.isFile && child.name?.let(::isSupportedMedia3Format) == true) {
                    result.add(child.uri)
                }
            }
        } else if (document.isFile && document.name?.let(::isSupportedMedia3Format) == true) {
            result.add(document.uri)
        }
    }
    return result.distinct()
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
                val permissionUri = item.optString("permissionUri", uriString)
                val name = item.getString("name")
                if (permissionUri in readableUris) {
                    add(
                        AudioTrack(
                            uri = Uri.parse(uriString),
                            name = name,
                            permissionUri = Uri.parse(item.optString("permissionUri", uriString)),
                            artist = item.optString("artist"),
                            album = item.optString("album"),
                            albumArtist = item.optString("albumArtist"),
                            genre = item.optString("genre"),
                            year = item.optString("year"),
                            trackNumber = item.optString("trackNumber"),
                            discNumber = item.optString("discNumber"),
                            durationMs = item.optLong("durationMs", 0L),
                            bitrate = item.optInt("bitrate", 0),
                            sampleRate = item.optInt("sampleRate", 0),
                            channels = item.optInt("channels", 0),
                            bitDepth = item.optInt("bitDepth", 0),
                            mimeType = item.optString("mimeType", "audio/flac"),
                            artworkPath = item.optString("artworkPath").takeIf { it.isNotBlank() },
                            metadataScanned = item.optBoolean("metadataScanned", false)
                        )
                    )
                }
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
                .put("permissionUri", track.permissionUri.toString())
                .put("name", track.name)
                .put("artist", track.artist)
                .put("album", track.album)
                .put("albumArtist", track.albumArtist)
                .put("genre", track.genre)
                .put("year", track.year)
                .put("trackNumber", track.trackNumber)
                .put("discNumber", track.discNumber)
                .put("durationMs", track.durationMs)
                .put("bitrate", track.bitrate)
                .put("sampleRate", track.sampleRate)
                .put("channels", track.channels)
                .put("bitDepth", track.bitDepth)
                .put("mimeType", track.mimeType)
                .put("artworkPath", track.artworkPath ?: "")
                .put("metadataScanned", track.metadataScanned)
        )
    }
    context.getSharedPreferences("puredac_library", Context.MODE_PRIVATE)
        .edit()
        .putString("tracks", array.toString())
        .apply()
}

private fun loadFavorites(context: Context): List<String> {
    return context.getSharedPreferences("puredac_library", Context.MODE_PRIVATE)
        .getStringSet("favorites", emptySet())
        ?.toList()
        ?: emptyList()
}

private fun saveFavorites(context: Context, favorites: List<String>) {
    context.getSharedPreferences("puredac_library", Context.MODE_PRIVATE)
        .edit()
        .putStringSet("favorites", favorites.toSet())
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
