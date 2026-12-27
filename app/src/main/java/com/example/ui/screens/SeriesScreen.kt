package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ContentType
import com.example.data.Episode
import com.example.data.FavoriteItem
import com.example.data.MediaPlaybackItem
import com.example.data.WatchHistoryEntry
import com.example.data.WebSeries
import com.example.ui.components.EmptyCatalogState
import com.example.ui.components.OttArtwork
import com.example.ui.components.QualityBadge
import com.example.ui.components.tvFocusableBorder
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.RoyalPurple

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SeriesScreen(
    seriesList: List<WebSeries>,
    favorites: List<FavoriteItem>,
    watchHistory: List<WatchHistoryEntry>,
    selectedSeries: WebSeries?,
    episodes: List<Episode>,
    episodesLoading: Boolean,
    onSelectSeries: (WebSeries) -> Unit,
    onDismissSeries: () -> Unit,
    onPlayEpisode: (MediaPlaybackItem) -> Unit,
    onToggleFavorite: (WebSeries, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val favIds = remember(favorites) {
        favorites.filter { it.contentTypeEnum == ContentType.SERIES }.map { it.contentId }.toSet()
    }
    val historyMap = remember(watchHistory) {
        watchHistory.associateBy { it.contentId }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBackground)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(
                text = "Web Series",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Multi-season shows with episode progress synced to your account",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (seriesList.isEmpty()) {
            EmptyCatalogState(
                icon = Icons.Rounded.VideoLibrary,
                title = "No web series yet",
                message = "Admins can add new web series and episodes from the Admin Panel."
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(seriesList, key = { it.id.ifBlank { it.title } }) { series ->
                    val isFav = favIds.contains(series.id)
                    SeriesHeroCard(
                        series = series,
                        isFavorite = isFav,
                        onOpen = { onSelectSeries(series) },
                        onToggleFavorite = { onToggleFavorite(series, isFav) }
                    )
                }
                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }

    if (selectedSeries != null) {
        ModalBottomSheet(
            onDismissRequest = onDismissSeries,
            containerColor = ObsidianSurface,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            SeriesEpisodesSheet(
                series = selectedSeries,
                episodes = episodes,
                loading = episodesLoading,
                historyMap = historyMap,
                onPlayEpisode = { ep ->
                    val prev = historyMap["${selectedSeries.id}_${ep.id}"]
                    onDismissSeries()
                    onPlayEpisode(
                        MediaPlaybackItem(
                            contentId = "${selectedSeries.id}_${ep.id}",
                            contentType = ContentType.SERIES,
                            title = "${selectedSeries.title} • S${ep.seasonNumber}E${ep.episodeNumber}",
                            subtitle = ep.title,
                            streamUrl = ep.streamUrl,
                            thumbnailKey = ep.thumbnailKey,
                            subtitleUrl = ep.subtitleUrl,
                            liveStream = false,
                            startPositionMs = prev?.positionMs ?: 0L,
                            seasonNumber = ep.seasonNumber,
                            episodeNumber = ep.episodeNumber
                        )
                    )
                }
            )
        }
    }
}

@Composable
private fun SeriesHeroCard(
    series: WebSeries,
    isFavorite: Boolean,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .tvFocusableBorder(shape, ObsidianOutline.copy(alpha = 0.55f))
            .clip(shape)
            .clickable(onClick = onOpen)
            .testTag("series_card_${series.id}"),
        color = ObsidianSurfaceElevated,
        shape = shape,
        border = BorderStroke(1.dp, ObsidianOutline.copy(alpha = 0.5f))
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 8.5f)
            ) {
                OttArtwork(
                    thumbnailKey = series.thumbnailKey,
                    contentDescription = series.title,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, ObsidianBackground.copy(alpha = 0.86f))
                            )
                        )
                )
                QualityBadge(
                    label = "${series.seasonsCount} Seasons • ${series.rating}",
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                )
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = "Save series",
                        tint = if (isFavorite) RoyalPurple else Color.White
                    )
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(14.dp)
                ) {
                    Text(
                        text = series.title,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${series.genre} • ${series.releaseYear}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                }
            }
            Text(
                text = series.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(14.dp)
            )
        }
    }
}

@Composable
private fun SeriesEpisodesSheet(
    series: WebSeries,
    episodes: List<Episode>,
    loading: Boolean,
    historyMap: Map<String, WatchHistoryEntry>,
    onPlayEpisode: (Episode) -> Unit
) {
    val seasons = remember(episodes, series.seasonsCount) {
        val list = episodes.map { it.seasonNumber }.distinct().sorted()
        if (list.isNotEmpty()) list else (1L..series.seasonsCount.coerceAtLeast(1L)).toList()
    }
    var selectedSeason by remember(seasons) { mutableLongStateOf(seasons.first()) }
    val visibleEpisodes = remember(episodes, selectedSeason) {
        episodes.filter { it.seasonNumber == selectedSeason }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .padding(bottom = 28.dp)
    ) {
        Text(
            text = series.title,
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = series.description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 3
        )
        Spacer(modifier = Modifier.height(12.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(seasons, key = { it }) { season ->
                val selected = season == selectedSeason
                FilterChip(
                    selected = selected,
                    onClick = { selectedSeason = season },
                    label = { Text("Season $season") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricBlue,
                        selectedLabelColor = Color.White,
                        containerColor = ObsidianSurfaceElevated
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (loading && visibleEpisodes.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = ElectricBlue)
            }
        } else if (visibleEpisodes.isEmpty()) {
            Text(
                text = "No episodes published for Season $selectedSeason yet.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 24.dp)
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.height(320.dp)
            ) {
                items(visibleEpisodes, key = { it.id.ifBlank { "${it.seasonNumber}_${it.episodeNumber}" } }) { ep ->
                    val hist = historyMap["${series.id}_${ep.id}"]
                    Surface(
                        color = ObsidianSurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ObsidianOutline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onPlayEpisode(ep) }
                            .testTag("episode_item_${ep.seasonNumber}_${ep.episodeNumber}")
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(96.dp)
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(8.dp))
                            ) {
                                OttArtwork(
                                    thumbnailKey = ep.thumbnailKey,
                                    contentDescription = ep.title,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(Color.Black.copy(alpha = 0.65f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = "Play episode",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                if (hist != null && hist.progressFraction > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .fillMaxWidth()
                                            .height(3.dp)
                                            .background(Color.White.copy(alpha = 0.25f))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(hist.progressFraction)
                                                .height(3.dp)
                                                .background(ElectricBlue)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "E${ep.episodeNumber} • ${ep.title}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = ep.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = if (hist != null && hist.progressFraction > 0f) {
                                        "${ep.durationMinutes} min • ${(hist.progressFraction * 100).toInt()}% watched"
                                    } else {
                                        "${ep.durationMinutes} min"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricBlue
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
