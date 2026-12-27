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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import com.example.data.Movie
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
fun MoviesScreen(
    movies: List<Movie>,
    categories: List<Category>,
    favorites: List<FavoriteItem>,
    selectedMovie: Movie?,
    onSelectMovie: (Movie) -> Unit,
    onDismissMovie: () -> Unit,
    onPlayMovie: (MediaPlaybackItem) -> Unit,
    onToggleWatchlist: (Movie, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedGenre by remember { mutableStateOf("All") }

    val genres = remember(categories, movies) {
        val fromCats = categories.filter { it.scopeEnum == CategoryScope.MOVIE }.map { it.name }
        val fromMovies = movies.map { it.genre }.distinct()
        (listOf("All", "Watchlist") + fromCats + fromMovies).distinct()
    }

    val watchlistIds = remember(favorites) {
        favorites.filter { it.contentTypeEnum == ContentType.MOVIE }.map { it.contentId }.toSet()
    }

    val filtered = remember(movies, searchQuery, selectedGenre, watchlistIds) {
        movies.filter { movie ->
            val matchesQuery = searchQuery.isBlank() ||
                movie.title.contains(searchQuery, ignoreCase = true) ||
                movie.genre.contains(searchQuery, ignoreCase = true) ||
                movie.description.contains(searchQuery, ignoreCase = true)
            val matchesGenre = when (selectedGenre) {
                "All" -> true
                "Watchlist" -> watchlistIds.contains(movie.id)
                else -> movie.genre.equals(selectedGenre, ignoreCase = true)
            }
            matchesQuery && matchesGenre
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBackground)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(
                text = "Movies",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search titles, genres...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = ObsidianSurfaceElevated,
                    unfocusedContainerColor = ObsidianSurface,
                    focusedBorderColor = ElectricBlue,
                    unfocusedBorderColor = ObsidianOutline
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("movies_search_input")
            )
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(genres, key = { it }) { genre ->
                val selected = genre == selectedGenre
                FilterChip(
                    selected = selected,
                    onClick = { selectedGenre = genre },
                    label = { Text(genre, style = MaterialTheme.typography.labelLarge) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RoyalPurple,
                        selectedLabelColor = Color.White,
                        containerColor = ObsidianSurfaceElevated,
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = ObsidianOutline,
                        selectedBorderColor = RoyalPurple
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (filtered.isEmpty()) {
            EmptyCatalogState(
                icon = Icons.Rounded.Movie,
                title = "No movies match",
                message = "Try another genre filter or clear your search query."
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 158.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filtered, key = { it.id.ifBlank { it.title } }) { movie ->
                    MovieGridCard(
                        movie = movie,
                        saved = watchlistIds.contains(movie.id),
                        onClick = { onSelectMovie(movie) }
                    )
                }
            }
        }
    }

    if (selectedMovie != null) {
        val isSaved = watchlistIds.contains(selectedMovie.id)
        ModalBottomSheet(
            onDismissRequest = onDismissMovie,
            containerColor = ObsidianSurface,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            MovieDetailsSheet(
                movie = selectedMovie,
                isSaved = isSaved,
                onPlay = {
                    onDismissMovie()
                    onPlayMovie(
                        MediaPlaybackItem(
                            contentId = selectedMovie.id,
                            contentType = ContentType.MOVIE,
                            title = selectedMovie.title,
                            subtitle = "${selectedMovie.genre} • ${selectedMovie.releaseYear} • ${selectedMovie.qualityLabel}",
                            streamUrl = selectedMovie.streamUrl,
                            thumbnailKey = selectedMovie.thumbnailKey,
                            subtitleUrl = selectedMovie.subtitleUrl,
                            liveStream = false
                        )
                    )
                },
                onToggleWatchlist = { onToggleWatchlist(selectedMovie, isSaved) }
            )
        }
    }
}

@Composable
private fun MovieGridCard(
    movie: Movie,
    saved: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .tvFocusableBorder(shape, ObsidianOutline.copy(alpha = 0.45f))
            .clip(shape)
            .clickable(onClick = onClick)
            .testTag("movie_card_${movie.id}"),
        color = ObsidianSurfaceElevated,
        shape = shape
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f)
            ) {
                OttArtwork(
                    thumbnailKey = movie.thumbnailKey,
                    contentDescription = movie.title,
                    modifier = Modifier.fillMaxSize()
                )
                QualityBadge(
                    label = movie.qualityLabel,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                )
                if (saved) {
                    Icon(
                        imageVector = Icons.Rounded.Bookmark,
                        contentDescription = "In Watchlist",
                        tint = RoyalPurple,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .size(20.dp)
                    )
                }
            }
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = movie.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "${movie.genre} • ${movie.releaseYear} • ${movie.durationMinutes}m",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun MovieDetailsSheet(
    movie: Movie,
    isSaved: Boolean,
    onPlay: () -> Unit,
    onToggleWatchlist: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(16.dp))
        ) {
            OttArtwork(
                thumbnailKey = movie.thumbnailKey,
                contentDescription = movie.title,
                modifier = Modifier.fillMaxSize()
            )
            QualityBadge(
                label = movie.qualityLabel,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = movie.title,
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetadataChip(movie.genre)
            MetadataChip(movie.releaseYear.toString())
            MetadataChip("${movie.durationMinutes} min")
            MetadataChip(movie.rating)
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = movie.description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(20.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = onPlay,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Transparent,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.horizontalGradient(listOf(ElectricBlue, RoyalPurple)))
                    .testTag("movie_play_button")
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Play Movie", style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
                onClick = onToggleWatchlist,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, if (isSaved) RoyalPurple else ObsidianOutline),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("movie_watchlist_button")
            ) {
                Icon(
                    imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    contentDescription = "Watchlist",
                    tint = if (isSaved) RoyalPurple else MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isSaved) "Saved" else "Watchlist",
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }
    }
}

@Composable
private fun MetadataChip(label: String) {
    Surface(
        color = ObsidianSurfaceElevated,
        border = BorderStroke(1.dp, ObsidianOutline),
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
