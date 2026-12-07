package com.shanto.protube.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.shanto.protube.data.model.UiState
import com.shanto.protube.data.model.VideoItem
import com.shanto.protube.ui.components.EmptyStateView
import com.shanto.protube.ui.components.ErrorRetryView
import com.shanto.protube.ui.components.ShimmerVideoFeed
import com.shanto.protube.ui.components.VideoCard
import com.shanto.protube.ui.strings.LocalAppStrings
import com.shanto.protube.ui.viewmodel.SubscriptionsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionsScreen(
    viewModel: SubscriptionsViewModel,
    onChannelClick: (String) -> Unit,
    onVideoClick: (VideoItem, List<VideoItem>) -> Unit,
    onWatchLaterClick: (VideoItem) -> Unit,
    onAddToPlaylistClick: (VideoItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val subscriptions by viewModel.subscriptions.collectAsStateWithLifecycle()
    val feedState by viewModel.feedState.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()

    if (subscriptions.isEmpty()) {
        EmptyStateView(
            title = strings.noSubscriptionsTitle,
            subtitle = strings.noSubscriptionsSubtitle,
            icon = Icons.Default.Subscriptions,
            modifier = modifier,
        )
        return
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = { viewModel.refresh() },
        modifier = modifier.fillMaxSize(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Subscribed Channels Horizontal Strip
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                items(subscriptions, key = { it.channelUrl }) { sub ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(74.dp)
                            .clickable { onChannelClick(sub.channelUrl) }
                            .testTag("sub_channel_${sub.channelName}"),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (!sub.avatarUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = sub.avatarUrl,
                                    contentDescription = sub.channelName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.matchParentSize(),
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = sub.channelName,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = sub.channelName,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

            Text(
                text = strings.latestFromSubscriptions,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            )

            when (val state = feedState) {
                is UiState.Loading -> ShimmerVideoFeed(4)
                is UiState.Error -> ErrorRetryView(
                    message = state.message,
                    onRetry = { viewModel.refresh() },
                )
                is UiState.Success -> {
                    val videos = state.data
                    if (videos.isEmpty()) {
                        EmptyStateView(
                            title = strings.emptyListMessage,
                            icon = Icons.Default.Subscriptions,
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = 24.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(videos, key = { it.url }) { video ->
                                VideoCard(
                                    video = video,
                                    onClick = { onVideoClick(video, videos) },
                                    onChannelClick = { onChannelClick(video.channelUrl) },
                                    onWatchLaterClick = { onWatchLaterClick(video) },
                                    onAddToPlaylistClick = { onAddToPlaylistClick(video) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
