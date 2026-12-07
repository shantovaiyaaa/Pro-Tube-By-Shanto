package com.shanto.protube.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.WatchLater
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shanto.protube.data.local.PlaylistEntity
import com.shanto.protube.data.model.VideoItem
import com.shanto.protube.ui.components.CompactVideoRow
import com.shanto.protube.ui.components.EmptyStateView
import com.shanto.protube.ui.strings.LocalAppStrings
import com.shanto.protube.ui.theme.ProTubeGold
import com.shanto.protube.ui.viewmodel.LibraryViewModel

private enum class LibrarySection {
    HISTORY,
    WATCH_LATER,
    LIKED,
    PLAYLISTS,
}

@Composable
fun LibraryScreen(
    viewModel: LibraryViewModel,
    onVideoClick: (VideoItem, List<VideoItem>) -> Unit,
    onOpenDownloads: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val history by viewModel.history.collectAsStateWithLifecycle()
    val watchLater by viewModel.watchLater.collectAsStateWithLifecycle()
    val likedVideos by viewModel.likedVideos.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()

    var selectedSection by remember { mutableStateOf(LibrarySection.HISTORY) }
    var selectedPlaylist by remember { mutableStateOf<PlaylistEntity?>(null) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        // Quick Access Summary Cards Row
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                LibraryCategoryCard(
                    title = strings.history,
                    count = history.size,
                    icon = Icons.Default.History,
                    iconTint = MaterialTheme.colorScheme.primary,
                    selected = selectedSection == LibrarySection.HISTORY && selectedPlaylist == null,
                    onClick = {
                        selectedPlaylist = null
                        selectedSection = LibrarySection.HISTORY
                    },
                    testTag = "library_tab_history",
                )
            }
            item {
                LibraryCategoryCard(
                    title = strings.watchLaterTitle,
                    count = watchLater.size,
                    icon = Icons.Default.WatchLater,
                    iconTint = ProTubeGold,
                    selected = selectedSection == LibrarySection.WATCH_LATER && selectedPlaylist == null,
                    onClick = {
                        selectedPlaylist = null
                        selectedSection = LibrarySection.WATCH_LATER
                    },
                    testTag = "library_tab_watch_later",
                )
            }
            item {
                LibraryCategoryCard(
                    title = strings.likedVideos,
                    count = likedVideos.size,
                    icon = Icons.Default.Favorite,
                    iconTint = ProTubeGold,
                    selected = selectedSection == LibrarySection.LIKED && selectedPlaylist == null,
                    onClick = {
                        selectedPlaylist = null
                        selectedSection = LibrarySection.LIKED
                    },
                    testTag = "library_tab_liked",
                )
            }
            item {
                LibraryCategoryCard(
                    title = strings.playlists,
                    count = playlists.size,
                    icon = Icons.AutoMirrored.Filled.PlaylistPlay,
                    iconTint = MaterialTheme.colorScheme.primary,
                    selected = selectedSection == LibrarySection.PLAYLISTS,
                    onClick = {
                        selectedPlaylist = null
                        selectedSection = LibrarySection.PLAYLISTS
                    },
                    testTag = "library_tab_playlists",
                )
            }
            item {
                LibraryCategoryCard(
                    title = strings.downloads,
                    count = downloads.size,
                    icon = Icons.Default.Download,
                    iconTint = MaterialTheme.colorScheme.onSurface,
                    selected = false,
                    onClick = onOpenDownloads,
                    testTag = "library_tab_downloads",
                )
            }
        }

        // Section Content
        when {
            selectedPlaylist != null -> {
                val activePlaylist = selectedPlaylist!!
                val playlistVideos by viewModel.observePlaylistVideos(activePlaylist.id)
                    .collectAsStateWithLifecycle(initialValue = emptyList())

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = { selectedPlaylist = null }) {
                        Text("← ${strings.playlists}")
                    }
                    Text(
                        text = activePlaylist.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    IconButton(onClick = {
                        viewModel.deletePlaylist(activePlaylist.id)
                        selectedPlaylist = null
                    }) {
                        Icon(Icons.Default.Delete, contentDescription = strings.delete)
                    }
                }

                if (playlistVideos.isEmpty()) {
                    EmptyStateView(
                        title = strings.emptyListMessage,
                        icon = Icons.AutoMirrored.Filled.PlaylistPlay,
                    )
                } else {
                    val videoList = playlistVideos.map { it.toVideoItem() }
                    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                        items(playlistVideos, key = { it.id }) { item ->
                            val video = item.toVideoItem()
                            CompactVideoRow(
                                video = video,
                                onClick = { onVideoClick(video, videoList) },
                                trailingContent = {
                                    IconButton(onClick = {
                                        viewModel.removeVideoFromPlaylist(activePlaylist.id, item.videoUrl)
                                    }) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = strings.delete,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                },
                            )
                        }
                    }
                }
            }

            selectedSection == LibrarySection.HISTORY -> {
                SectionHeaderWithClear(
                    title = strings.history,
                    showClear = history.isNotEmpty(),
                    clearLabel = strings.clearAll,
                    onClear = { viewModel.clearHistory() },
                )
                if (history.isEmpty()) {
                    EmptyStateView(title = strings.emptyListMessage, icon = Icons.Default.History)
                } else {
                    val videoList = history.map { it.toVideoItem() }
                    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                        items(history, key = { it.videoUrl }) { item ->
                            val video = item.toVideoItem()
                            CompactVideoRow(
                                video = video,
                                onClick = { onVideoClick(video, videoList) },
                                trailingContent = {
                                    IconButton(onClick = { viewModel.removeFromHistory(item.videoUrl) }) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = strings.delete,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                },
                            )
                        }
                    }
                }
            }

            selectedSection == LibrarySection.WATCH_LATER -> {
                SectionHeaderWithClear(
                    title = strings.watchLaterTitle,
                    showClear = watchLater.isNotEmpty(),
                    clearLabel = strings.clearAll,
                    onClear = { viewModel.clearWatchLater() },
                )
                if (watchLater.isEmpty()) {
                    EmptyStateView(title = strings.emptyListMessage, icon = Icons.Default.WatchLater)
                } else {
                    val videoList = watchLater.map { it.toVideoItem() }
                    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                        items(watchLater, key = { it.videoUrl }) { item ->
                            val video = item.toVideoItem()
                            CompactVideoRow(
                                video = video,
                                onClick = { onVideoClick(video, videoList) },
                                trailingContent = {
                                    IconButton(onClick = { viewModel.removeWatchLater(item.videoUrl) }) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = strings.delete,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                },
                            )
                        }
                    }
                }
            }

            selectedSection == LibrarySection.LIKED -> {
                SectionHeaderWithClear(
                    title = strings.likedVideos,
                    showClear = likedVideos.isNotEmpty(),
                    clearLabel = strings.clearAll,
                    onClear = { viewModel.clearLiked() },
                )
                if (likedVideos.isEmpty()) {
                    EmptyStateView(title = strings.emptyListMessage, icon = Icons.Default.Favorite)
                } else {
                    val videoList = likedVideos.map { it.toVideoItem() }
                    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                        items(likedVideos, key = { it.videoUrl }) { item ->
                            val video = item.toVideoItem()
                            CompactVideoRow(
                                video = video,
                                onClick = { onVideoClick(video, videoList) },
                                trailingContent = {
                                    IconButton(onClick = { viewModel.removeLiked(item.videoUrl) }) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = strings.delete,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                },
                            )
                        }
                    }
                }
            }

            selectedSection == LibrarySection.PLAYLISTS -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = strings.playlists,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Button(
                        onClick = { showCreatePlaylistDialog = true },
                        modifier = Modifier.testTag("library_create_playlist_button"),
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.createPlaylist)
                    }
                }

                if (playlists.isEmpty()) {
                    EmptyStateView(
                        title = strings.emptyListMessage,
                        icon = Icons.AutoMirrored.Filled.PlaylistPlay,
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(playlists, key = { it.id }) { playlist ->
                            val count by viewModel.observePlaylistCount(playlist.id)
                                .collectAsStateWithLifecycle(initialValue = 0)
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedPlaylist = playlist },
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.VideoLibrary,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = playlist.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = "$count ${strings.videosCount}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    IconButton(onClick = { viewModel.deletePlaylist(playlist.id) }) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = strings.delete,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreatePlaylistDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreatePlaylistDialog = false },
            title = { Text(strings.createPlaylist) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text(strings.playlistNameHint) },
                    singleLine = true,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.createPlaylist(name)
                        showCreatePlaylistDialog = false
                    },
                    enabled = name.isNotBlank(),
                ) {
                    Text(strings.ok)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePlaylistDialog = false }) {
                    Text(strings.cancel)
                }
            },
        )
    }
}

@Composable
private fun LibraryCategoryCard(
    title: String,
    count: Int,
    icon: ImageVector,
    iconTint: Color,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        color = if (selected) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .width(126.dp)
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SectionHeaderWithClear(
    title: String,
    showClear: Boolean,
    clearLabel: String,
    onClear: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
        if (showClear) {
            TextButton(onClick = onClear) {
                Text(clearLabel)
            }
        }
    }
}
