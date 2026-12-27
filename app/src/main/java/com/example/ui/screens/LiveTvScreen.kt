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
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SatelliteAlt
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import com.example.data.Category
import com.example.data.CategoryScope
import com.example.data.ContentType
import com.example.data.FavoriteItem
import com.example.data.MediaPlaybackItem
import com.example.data.TvChannel
import com.example.ui.components.EmptyCatalogState
import com.example.ui.components.LiveBadge
import com.example.ui.components.OttArtwork
import com.example.ui.components.QualityBadge
import com.example.ui.components.tvFocusableBorder
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.RoyalPurple

@Composable
fun LiveTvScreen(
    channels: List<TvChannel>,
    categories: List<Category>,
    favorites: List<FavoriteItem>,
    onPlayChannel: (MediaPlaybackItem) -> Unit,
    onToggleFavorite: (TvChannel, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val dynamicCats = remember(categories, channels) {
        val fromCats = categories.filter { it.scopeEnum == CategoryScope.CHANNEL }.map { it.name }
        val fromChannels = channels.map { it.category }.distinct()
        listOf("All", "Favorites") + (fromCats + fromChannels).distinct()
    }
    var selectedCategory by remember { mutableStateOf("All") }

    val favoriteIds = remember(favorites) {
        favorites.filter { it.contentTypeEnum == ContentType.CHANNEL }.map { it.contentId }.toSet()
    }

    val filtered = remember(channels, selectedCategory, favoriteIds) {
        when (selectedCategory) {
            "All" -> channels
            "Favorites" -> channels.filter { favoriteIds.contains(it.id) }
            else -> channels.filter { it.category.equals(selectedCategory, ignoreCase = true) }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBackground)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Live TV",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.width(10.dp))
                LiveBadge(text = "${channels.size} ON AIR")
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Tap any channel for full-screen adaptive streaming & instant switching",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(dynamicCats, key = { it }) { cat ->
                val selected = cat == selectedCategory
                FilterChip(
                    selected = selected,
                    onClick = { selectedCategory = cat },
                    label = { Text(cat, style = MaterialTheme.typography.labelLarge) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricBlue,
                        selectedLabelColor = Color.White,
                        containerColor = ObsidianSurfaceElevated,
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = ObsidianOutline,
                        selectedBorderColor = ElectricBlue
                    ),
                    modifier = Modifier.testTag("live_cat_chip_$cat")
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (selectedCategory == "All" || selectedCategory == "DD Free Dish") {
            Surface(
                color = ObsidianSurfaceElevated,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SatelliteAlt,
                        contentDescription = "GSAT-15 Satellite",
                        tint = ElectricBlue,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "DD Free Dish • GSAT-15 (93.5° E)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "TP: 11090 • 11170 • 11470 • 11510 • 11550 MHz (V) | SR 29500 | LNB 9750/10600",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
        }

        if (filtered.isEmpty()) {
            EmptyCatalogState(
                icon = Icons.Rounded.LiveTv,
                title = "No channels found",
                message = if (selectedCategory == "Favorites") {
                    "Tap the heart icon on any Live TV channel to pin it here."
                } else {
                    "No channels match this category yet."
                }
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filtered, key = { it.id.ifBlank { it.title } }) { ch ->
                    val isFav = favoriteIds.contains(ch.id)
                    LiveChannelRowCard(
                        channel = ch,
                        isFavorite = isFav,
                        onPlay = {
                            onPlayChannel(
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
                        },
                        onToggleFavorite = { onToggleFavorite(ch, isFav) }
                    )
                }
                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun LiveChannelRowCard(
    channel: TvChannel,
    isFavorite: Boolean,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .tvFocusableBorder(shape, ObsidianOutline.copy(alpha = 0.6f))
            .clip(shape)
            .clickable(onClick = onPlay)
            .testTag("channel_card_${channel.number}"),
        color = ObsidianSurfaceElevated,
        shape = shape,
        border = BorderStroke(1.dp, ObsidianOutline.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(126.dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(10.dp))
            ) {
                OttArtwork(
                    thumbnailKey = channel.thumbnailKey,
                    contentDescription = channel.title,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f))
                            )
                        )
                )
                if (channel.liveNow) {
                    LiveBadge(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(30.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Brush.linearGradient(listOf(ElectricBlue, RoyalPurple))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "CH ${channel.number}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = ElectricBlue
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    QualityBadge(label = channel.qualityLabel)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = channel.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = channel.description.ifBlank { channel.category },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.testTag("fav_channel_${channel.number}")
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = if (isFavorite) "Remove favorite" else "Add favorite",
                    tint = if (isFavorite) LiveCrimson else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
