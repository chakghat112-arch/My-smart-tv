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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Banner
import com.example.data.ContentType
import com.example.data.MediaPlaybackItem
import com.example.data.Movie
import com.example.data.TvChannel
import com.example.data.WatchHistoryEntry
import com.example.data.WebSeries
import com.example.ui.components.BrandLogoHeader
import com.example.ui.components.GradientPlayCard
import com.example.ui.components.OttArtwork
import com.example.ui.components.SectionHeader
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.RoyalPurple
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    banners: List<Banner>,
    channels: List<TvChannel>,
    movies: List<Movie>,
    series: List<WebSeries>,
    watchHistory: List<WatchHistoryEntry>,
    onPlay: (MediaPlaybackItem) -> Unit,
    onOpenMovie: (Movie) -> Unit,
    onOpenSeries: (WebSeries) -> Unit,
    onNavigateLiveTv: () -> Unit,
    onNavigateMovies: () -> Unit,
    onNavigateSeries: () -> Unit,
    modifier: Modifier = Modifier
) {
    val trendingMovies = movies.filter { it.trending }.ifEmpty { movies }
    val popularSeries = series.filter { it.popular }.ifEmpty { series }
    val continueWatching = watchHistory.filter { it.contentTypeEnum != ContentType.CHANNEL && it.positionMs > 0L }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBackground),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        // Brand Top Header
        item {
            BrandLogoHeader(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                trailing = {
                    IconButton(
                        onClick = onNavigateMovies,
                        modifier = Modifier.testTag("home_search_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search movies",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            )
        }

        // Featured Hero Banner Carousel
        if (banners.isNotEmpty()) {
            item {
                val pagerState = rememberPagerState(pageCount = { banners.size })
                LaunchedEffect(banners.size) {
                    if (banners.size > 1) {
                        while (true) {
                            delay(5500L)
                            val next = (pagerState.currentPage + 1) % banners.size
                            pagerState.animateScrollToPage(next)
                        }
                    }
                }

                Column {
                    HorizontalPager(
                        state = pagerState,
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        pageSpacing = 12.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) { page ->
                        val banner = banners[page]
                        FeaturedBannerCard(
                            banner = banner,
                            onPlayClick = {
                                when (banner.contentTypeEnum) {
                                    ContentType.SERIES -> {
                                        val match = series.firstOrNull { it.id == banner.contentId }
                                        if (match != null) onOpenSeries(match) else onNavigateSeries()
                                    }
                                    ContentType.CHANNEL -> {
                                        onPlay(
                                            MediaPlaybackItem(
                                                contentId = banner.contentId,
                                                contentType = ContentType.CHANNEL,
                                                title = banner.title,
                                                subtitle = banner.subtitle,
                                                streamUrl = banner.streamUrl,
                                                thumbnailKey = banner.thumbnailKey,
                                                liveStream = true
                                            )
                                        )
                                    }
                                    ContentType.MOVIE -> {
                                        onPlay(
                                            MediaPlaybackItem(
                                                contentId = banner.contentId,
                                                contentType = ContentType.MOVIE,
                                                title = banner.title,
                                                subtitle = banner.subtitle,
                                                streamUrl = banner.streamUrl,
                                                thumbnailKey = banner.thumbnailKey,
                                                liveStream = false
                                            )
                                        )
                                    }
                                }
                            }
                        )
                    }
                    if (banners.size > 1) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(banners.size) { idx ->
                                val selected = pagerState.currentPage == idx
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 3.dp)
                                        .height(5.dp)
                                        .width(if (selected) 22.dp else 6.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (selected) ElectricBlue else ObsidianOutline
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }

        // Continue Watching Section
        if (continueWatching.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(
                        title = "Continue Watching",
                        subtitle = "Pick up right where you paused"
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(continueWatching, key = { it.id.ifBlank { it.contentId } }) { entry ->
                            GradientPlayCard(
                                title = entry.title,
                                meta = entry.subtitle?.takeIf { it.isNotBlank() } ?: "Resume playback",
                                thumbnailKey = entry.thumbnailKey,
                                badge = "${(entry.progressFraction * 100).toInt()}%",
                                progress = entry.progressFraction,
                                onClick = {
                                    onPlay(
                                        MediaPlaybackItem(
                                            contentId = entry.contentId,
                                            contentType = entry.contentTypeEnum,
                                            title = entry.title,
                                            subtitle = entry.subtitle.orEmpty(),
                                            streamUrl = entry.streamUrl,
                                            thumbnailKey = entry.thumbnailKey,
                                            liveStream = false,
                                            startPositionMs = entry.positionMs,
                                            seasonNumber = entry.seasonNumber,
                                            episodeNumber = entry.episodeNumber
                                        )
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }

        // DD Free Dish (GSAT-15 @ 93.5° E) Dedicated Rail
        val ddChannels = channels.filter { it.category.equals("DD Free Dish", ignoreCase = true) }
        if (ddChannels.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(
                        title = "DD Free Dish",
                        subtitle = "GSAT-15 (93.5° E) • Free-to-Air Doordarshan Live",
                        actionLabel = "All Channels",
                        onActionClick = onNavigateLiveTv
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(ddChannels, key = { "dd_${it.id}_${it.number}" }) { ch ->
                            GradientPlayCard(
                                title = ch.title,
                                meta = "CH ${ch.number} • ${ch.qualityLabel}",
                                thumbnailKey = ch.thumbnailKey,
                                isLive = ch.liveNow,
                                cardWidth = 196.dp,
                                onClick = {
                                    onPlay(
                                        MediaPlaybackItem(
                                            contentId = ch.id,
                                            contentType = ContentType.CHANNEL,
                                            title = ch.title,
                                            subtitle = ch.description,
                                            streamUrl = ch.streamUrl,
                                            thumbnailKey = ch.thumbnailKey,
                                            liveStream = true
                                        )
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }

        // Live TV Section
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader(
                    title = "Live TV",
                    subtitle = "Streaming channels across News, Sports & Music",
                    actionLabel = "View All",
                    onActionClick = onNavigateLiveTv
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(channels.take(8), key = { it.id.ifBlank { it.title } }) { ch ->
                        GradientPlayCard(
                            title = ch.title,
                            meta = "CH ${ch.number} • ${ch.category}",
                            thumbnailKey = ch.thumbnailKey,
                            isLive = ch.liveNow,
                            cardWidth = 196.dp,
                            onClick = {
                                onPlay(
                                    MediaPlaybackItem(
                                        contentId = ch.id,
                                        contentType = ContentType.CHANNEL,
                                        title = ch.title,
                                        subtitle = "CH ${ch.number} • ${ch.category} • ${ch.qualityLabel}",
                                        streamUrl = ch.streamUrl,
                                        thumbnailKey = ch.thumbnailKey,
                                        liveStream = true
                                    )
                                )
                            }
                        )
                    }
                }
            }
        }

        // Trending Movies
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader(
                    title = "Trending Movies",
                    subtitle = "Licensed open cinema in crisp HD & 4K",
                    actionLabel = "Explore",
                    onActionClick = onNavigateMovies
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(trendingMovies, key = { it.id.ifBlank { it.title } }) { movie ->
                        GradientPlayCard(
                            title = movie.title,
                            meta = "${movie.genre} • ${movie.releaseYear} • ${movie.durationMinutes}m",
                            thumbnailKey = movie.thumbnailKey,
                            badge = movie.qualityLabel,
                            cardWidth = 200.dp,
                            onClick = { onOpenMovie(movie) }
                        )
                    }
                }
            }
        }

        // Popular Web Series
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader(
                    title = "Popular Web Series",
                    subtitle = "Multi-season anthologies & documentaries",
                    actionLabel = "Browse",
                    onActionClick = onNavigateSeries
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(popularSeries, key = { it.id.ifBlank { it.title } }) { item ->
                        GradientPlayCard(
                            title = item.title,
                            meta = "${item.genre} • ${item.seasonsCount} Seasons • ${item.rating}",
                            thumbnailKey = item.thumbnailKey,
                            badge = "SERIES",
                            cardWidth = 220.dp,
                            onClick = { onOpenSeries(item) }
                        )
                    }
                }
            }
        }

        // Recently Watched
        if (watchHistory.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(
                        title = "Recently Watched",
                        subtitle = "Your latest streams and channels"
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(watchHistory.take(8), key = { "recent_${it.id}_${it.contentId}" }) { hist ->
                            GradientPlayCard(
                                title = hist.title,
                                meta = hist.contentType,
                                thumbnailKey = hist.thumbnailKey,
                                isLive = hist.contentTypeEnum == ContentType.CHANNEL,
                                cardWidth = 178.dp,
                                onClick = {
                                    onPlay(
                                        MediaPlaybackItem(
                                            contentId = hist.contentId,
                                            contentType = hist.contentTypeEnum,
                                            title = hist.title,
                                            subtitle = hist.subtitle.orEmpty(),
                                            streamUrl = hist.streamUrl,
                                            thumbnailKey = hist.thumbnailKey,
                                            liveStream = hist.contentTypeEnum == ContentType.CHANNEL,
                                            startPositionMs = if (hist.contentTypeEnum == ContentType.CHANNEL) 0L else hist.positionMs
                                        )
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FeaturedBannerCard(
    banner: Banner,
    onPlayClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9.5f)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onPlayClick)
    ) {
        OttArtwork(
            thumbnailKey = banner.thumbnailKey,
            contentDescription = banner.title,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Transparent,
                            0.42f to ObsidianBackground.copy(alpha = 0.25f),
                            1.0f to ObsidianBackground.copy(alpha = 0.96f)
                        )
                    )
                )
        )
        Surface(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(14.dp),
            color = Color.Black.copy(alpha = 0.65f),
            border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.6f)),
            shape = RoundedCornerShape(8.dp)
        ) {
            Text(
                text = banner.badge,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = banner.title,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = banner.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.82f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = onPlayClick,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Transparent,
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                modifier = Modifier
                    .height(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Brush.horizontalGradient(listOf(ElectricBlue, RoyalPurple)))
                    .testTag("banner_watch_now_${banner.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (banner.contentTypeEnum == ContentType.CHANNEL) "Watch Live" else "Watch Now",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
