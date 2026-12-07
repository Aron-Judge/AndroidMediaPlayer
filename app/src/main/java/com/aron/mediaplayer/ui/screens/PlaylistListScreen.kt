package com.aron.mediaplayer.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.aron.mediaplayer.data.*
import com.aron.mediaplayer.ui.components.CreatePlaylistDialog
import com.aron.mediaplayer.ui.components.PlaylistManageDialogs
import com.aron.mediaplayer.util.importFolderAsPlaylist
import com.aron.mediaplayer.viewmodel.NowPlayingViewModel
import kotlinx.coroutines.launch
import com.aron.mediaplayer.service.PlaybackService
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Pause

private val customBlue = Color(0xFF00EEFF)
private val BackgroundColor = Color(0xFF121212)
private val CardColor = Color(0xFF1E1E1E)

@Composable
fun PlaylistListScreen(
    playlists: List<PlaylistWithCount>,
    onPlaylistClick: (Long) -> Unit,
    onCreatePlaylist: (String, String?, String?) -> Unit
) {
    val context = LocalContext.current
    val dao = remember { AppDatabase.getInstance(context) }
    val scope = rememberCoroutineScope()

    var showCreateDialog by remember { mutableStateOf(false) }
    var playlistToDelete by remember { mutableStateOf<PlaylistEntity?>(null) }
    var playlistToEdit by remember { mutableStateOf<PlaylistEntity?>(null) }
    var menuExpandedFor by remember { mutableStateOf<Long?>(null) }

    var searchQuery by remember {
        mutableStateOf("")
    }

    val folderPickerLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocumentTree()
        ) { uri: Uri? ->

            uri?.let {

                context.contentResolver
                    .takePersistableUriPermission(
                        it,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION or
                                Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    )

                scope.launch {
                    importFolderAsPlaylist(
                        context,
                        it
                    )
                }
            }
        }

    val nowPlayingViewModel: NowPlayingViewModel = viewModel()
    val isPlaying by nowPlayingViewModel.isPlaying.collectAsState()
    val currentSong by nowPlayingViewModel.currentSong.collectAsState()

    val filteredPlaylists =
        remember(playlists, searchQuery) {
            playlists.filter {
                it.name.contains(
                    searchQuery,
                    ignoreCase = true
                )
            }
        }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundColor)
    ) {

        Column(
            modifier = Modifier.fillMaxSize()
        ) {

            Text(
                text = "Your Library",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.padding(
                    start = 20.dp,
                    top = 20.dp,
                    end = 20.dp
                )
            )

            Text(
                text = "${playlists.size} playlists",
                color = Color.Gray,
                modifier = Modifier.padding(
                    start = 20.dp,
                    top = 4.dp,
                    end = 20.dp,
                    bottom = 16.dp
                )
            )

            Row(
                modifier = Modifier.padding(
                    horizontal = 20.dp
                ),
                horizontalArrangement =
                    Arrangement.spacedBy(12.dp)
            ) {

                FilledTonalButton(
                    onClick = {
                        showCreateDialog = true
                    }
                ) {

                    Icon(
                        Icons.Default.Add,
                        contentDescription = null
                    )

                    Spacer(
                        Modifier.width(8.dp)
                    )

                    Text("Create")
                }

                FilledTonalButton(
                    onClick = {
                        folderPickerLauncher.launch(null)
                    }
                ) {

                    Icon(
                        Icons.Default.Folder,
                        contentDescription = null
                    )

                    Spacer(
                        Modifier.width(8.dp)
                    )

                    Text("Import")
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = {
                    searchQuery = it
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                singleLine = true,
                leadingIcon = {
                    Icon(
                        Icons.Default.Search,
                        contentDescription = null
                    )
                },
                placeholder = {
                    Text("Search playlists")
                }
            )

            if (filteredPlaylists.isEmpty()) {

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {

                    Column(
                        horizontalAlignment =
                            Alignment.CenterHorizontally
                    ) {

                        Text(
                            text = "🎵",
                            style = MaterialTheme.typography.displayLarge
                        )

                        Spacer(
                            Modifier.height(16.dp)
                        )

                        Text(
                            text = "No playlists found",
                            color = Color.White,
                            style = MaterialTheme.typography.headlineSmall
                        )

                        Text(
                            text =
                                "Create a playlist or import a music folder",
                            color = Color.Gray
                        )
                    }
                }

            } else {

                LazyVerticalGrid(
                    columns = GridCells.Adaptive(
                        minSize = 180.dp
                    ),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        bottom = 24.dp
                    ),
                    verticalArrangement =
                        Arrangement.spacedBy(16.dp),
                    horizontalArrangement =
                        Arrangement.spacedBy(16.dp)
                ) {

                    items(filteredPlaylists) { playlist ->
                        val entity by produceState<PlaylistEntity?>(
                            initialValue = null,
                            playlist.playlistId
                        ) {
                            value =
                                dao.playlistDao()
                                    .getPlaylistById(
                                        playlist.playlistId
                                    )
                        }

                        val tracks by dao
                            .playlistDao()
                            .getTracksForPlaylist(
                                playlist.playlistId
                            )
                            .collectAsState(initial = emptyList())

                        val artwork =
                            entity?.coverUri
                                ?: tracks.firstOrNull()?.artworkUri

                        var pressed by remember {
                            mutableStateOf(false)
                        }

                        val cardScale by animateFloatAsState(
                            targetValue =
                                if (pressed) 0.97f else 1f,
                            label = ""
                        )

                        val servicePlaying by
                        PlaybackService.isPlaying.collectAsState()

                        val currentPlayingSong by
                        PlaybackService.currentSong.collectAsState()

                        val isCurrentPlaylist =
                            currentPlayingSong?.playlistId ==
                                    playlist.playlistId

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .scale(cardScale)
                                .clickable {
                                    onPlaylistClick(
                                        playlist.playlistId
                                    )
                                },
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = CardColor
                            )
                        ) {

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(260.dp)
                            ) {

                                if (!artwork.isNullOrBlank()) {

                                    AsyncImage(
                                        model = artwork,
                                        contentDescription = null,
                                        modifier = Modifier
                                            .fillMaxSize(),
                                        contentScale =
                                            ContentScale.Crop
                                    )

                                } else {

                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(
                                                        customBlue,
                                                        Color(0xFF0D3B23)
                                                    )
                                                )
                                            ),
                                        contentAlignment =
                                            Alignment.Center
                                    ) {

                                        Text(
                                            text = "♪",
                                            color = Color.White,
                                            style =
                                                MaterialTheme
                                                    .typography
                                                    .displayLarge
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    Color.Transparent,
                                                    Color.Transparent,
                                                    Color.Black.copy(
                                                        alpha = 0.95f
                                                    )
                                                )
                                            )
                                        )
                                )

                                IconButton(
                                    onClick = {
                                        menuExpandedFor =
                                            playlist.playlistId
                                    },
                                    modifier =
                                        Modifier.align(
                                            Alignment.TopEnd
                                        )
                                ) {

                                    Icon(
                                        Icons.Default.MoreVert,
                                        contentDescription = null,
                                        tint = Color.White
                                    )
                                }

                                DropdownMenu(
                                    expanded =
                                        menuExpandedFor ==
                                                playlist.playlistId,
                                    onDismissRequest = {
                                        menuExpandedFor = null
                                    }
                                ) {

                                    DropdownMenuItem(
                                        text = {
                                            Text("Edit Playlist")
                                        },
                                        onClick = {
                                            entity?.let {
                                                playlistToEdit = it
                                            }

                                            menuExpandedFor = null
                                        }
                                    )

                                    DropdownMenuItem(
                                        text = {
                                            Text("Delete Playlist")
                                        },
                                        onClick = {
                                            entity?.let {
                                                playlistToDelete = it
                                            }

                                            menuExpandedFor = null
                                        }
                                    )
                                }

                                FloatingActionButton(
                                    onClick = {

                                        if (
                                            isCurrentPlaylist &&
                                            servicePlaying
                                        ) {

                                            PlaybackService.player?.pause()

                                        } else {

                                            val firstTrack =
                                                tracks.firstOrNull()
                                                    ?: return@FloatingActionButton

                                            val intent =
                                                Intent(
                                                    context,
                                                    PlaybackService::class.java
                                                ).apply {

                                                    action =
                                                        PlaybackService.ACTION_PLAY

                                                    putExtra(
                                                        PlaybackService.EXTRA_URI,
                                                        firstTrack.uri
                                                    )

                                                    putExtra(
                                                        PlaybackService.EXTRA_PLAYLIST_ID,
                                                        playlist.playlistId
                                                    )
                                                }

                                            context.startService(intent)
                                        }
                                    },
                                    modifier =
                                        Modifier
                                            .align(
                                                Alignment.BottomEnd
                                            )
                                            .padding(16.dp)
                                            .size(56.dp),
                                    shape = CircleShape,
                                    containerColor =
                                        customBlue
                                ) {

                                    Icon(
                                        imageVector =
                                            if (
                                                isCurrentPlaylist &&
                                                servicePlaying
                                            ) {
                                                Icons.Default.Pause
                                            } else {
                                                Icons.Default.PlayArrow
                                            },
                                        contentDescription = null,
                                        tint = Color.Black
                                    )
                                }

                                Column(
                                    modifier = Modifier
                                        .align(
                                            Alignment.BottomStart
                                        )
                                        .padding(16.dp)
                                        .fillMaxWidth(0.8f)
                                ) {

                                    Text(
                                        text = playlist.name,
                                        color = Color.White,
                                        style =
                                            MaterialTheme
                                                .typography
                                                .titleLarge,
                                        fontWeight =
                                            FontWeight.Bold,
                                        maxLines = 1
                                    )

                                    Spacer(
                                        Modifier.height(4.dp)
                                    )

                                    Text(
                                        text =
                                            entity?.description
                                                ?.takeIf {
                                                    it.isNotBlank()
                                                }
                                                ?: "Tap to add a description",
                                        color =
                                            Color.LightGray,
                                        style =
                                            MaterialTheme
                                                .typography
                                                .bodySmall,
                                        maxLines = 2
                                    )

                                    Spacer(
                                        Modifier.height(6.dp)
                                    )

                                    Text(
                                        text =
                                            "${playlist.trackCount} songs",
                                        color =
                                            customBlue,
                                        style =
                                            MaterialTheme
                                                .typography
                                                .labelLarge
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // END OF GRID / CONTENT
    }

    if (showCreateDialog) {

        CreatePlaylistDialog(
            onCreate = {
                    name,
                    description,
                    coverUri ->

                onCreatePlaylist(
                    name,
                    description,
                    coverUri
                )

                showCreateDialog = false
            },
            onDismiss = {
                showCreateDialog = false
            }
        )
    }

    PlaylistManageDialogs(
        playlistToEdit = playlistToEdit,
        onEditDismiss = {
            playlistToEdit = null
        },
        playlistToDelete = playlistToDelete,
        onDeleteDismiss = {
            playlistToDelete = null
        },
        dao = dao,
        scope = scope
    )
}