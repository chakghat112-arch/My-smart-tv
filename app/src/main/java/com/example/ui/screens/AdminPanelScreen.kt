package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Banner
import com.example.data.Category
import com.example.data.CategoryScope
import com.example.data.ContentType
import com.example.data.LicensedCatalogSeed
import com.example.data.Movie
import com.example.data.SubscriptionPlan
import com.example.data.TvChannel
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.WebSeries
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.RoyalPurple

private enum class AdminTab(val label: String) {
    CHANNELS("Channels"),
    MOVIES("Movies"),
    SERIES("Series"),
    BANNERS("Banners"),
    CATEGORIES("Categories"),
    USERS("Users")
}

@Composable
fun AdminPanelScreen(
    channels: List<TvChannel>,
    movies: List<Movie>,
    series: List<WebSeries>,
    banners: List<Banner>,
    categories: List<Category>,
    users: List<UserProfile>,
    isSeeding: Boolean,
    onSeedCatalog: () -> Unit,
    onSaveChannel: (TvChannel) -> Unit,
    onDeleteChannel: (String) -> Unit,
    onSaveMovie: (Movie) -> Unit,
    onDeleteMovie: (String) -> Unit,
    onSaveSeries: (WebSeries) -> Unit,
    onDeleteSeries: (String) -> Unit,
    onSaveBanner: (Banner) -> Unit,
    onDeleteBanner: (String) -> Unit,
    onSaveCategory: (Category) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onUpdateUser: (String, SubscriptionPlan, UserRole) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var activeTab by remember { mutableStateOf(AdminTab.CHANNELS) }
    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = ObsidianBackground,
        floatingActionButton = {
            if (activeTab != AdminTab.USERS) {
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    containerColor = ElectricBlue,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("admin_add_fab")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add item")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ObsidianSurface)
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Admin Panel",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    Text(
                        text = "Live Firestore CMS • Updates instantly",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = onSeedCatalog,
                    enabled = !isSeeding,
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("admin_seed_button")
                ) {
                    if (isSeeding) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Icon(Icons.Rounded.CloudSync, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Sync Seed", style = MaterialTheme.typography.labelMedium)
                }
            }

            // Tabs
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(AdminTab.entries) { tab ->
                    val selected = tab == activeTab
                    FilterChip(
                        selected = selected,
                        onClick = { activeTab = tab },
                        label = { Text(tab.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricBlue,
                            selectedLabelColor = Color.White,
                            containerColor = ObsidianSurfaceElevated
                        ),
                        modifier = Modifier.testTag("admin_tab_${tab.name}")
                    )
                }
            }

            // Content list
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                when (activeTab) {
                    AdminTab.CHANNELS -> {
                        items(channels, key = { it.id.ifBlank { it.title } }) { ch ->
                            AdminRowCard(
                                title = "CH ${ch.number} • ${ch.title}",
                                subtitle = "${ch.category} • ${ch.qualityLabel}",
                                meta = ch.streamUrl,
                                onDelete = { onDeleteChannel(ch.id) }
                            )
                        }
                    }
                    AdminTab.MOVIES -> {
                        items(movies, key = { it.id.ifBlank { it.title } }) { mv ->
                            AdminRowCard(
                                title = mv.title,
                                subtitle = "${mv.genre} • ${mv.releaseYear} • ${mv.durationMinutes}m",
                                meta = mv.streamUrl,
                                onDelete = { onDeleteMovie(mv.id) }
                            )
                        }
                    }
                    AdminTab.SERIES -> {
                        items(series, key = { it.id.ifBlank { it.title } }) { sr ->
                            AdminRowCard(
                                title = sr.title,
                                subtitle = "${sr.genre} • ${sr.seasonsCount} Seasons • ${sr.rating}",
                                meta = sr.description,
                                onDelete = { onDeleteSeries(sr.id) }
                            )
                        }
                    }
                    AdminTab.BANNERS -> {
                        items(banners, key = { it.id.ifBlank { it.title } }) { bn ->
                            AdminRowCard(
                                title = bn.title,
                                subtitle = "${bn.badge} • Priority ${bn.priority}",
                                meta = bn.streamUrl,
                                onDelete = { onDeleteBanner(bn.id) }
                            )
                        }
                    }
                    AdminTab.CATEGORIES -> {
                        items(categories, key = { it.id.ifBlank { it.name } }) { cat ->
                            AdminRowCard(
                                title = cat.name,
                                subtitle = "Scope: ${cat.scope} • Order: ${cat.sortOrder}",
                                meta = "",
                                onDelete = { onDeleteCategory(cat.id) }
                            )
                        }
                    }
                    AdminTab.USERS -> {
                        items(users, key = { it.id.ifBlank { it.userId } }) { user ->
                            Surface(
                                color = ObsidianSurfaceElevated,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, ObsidianOutline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = user.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Text(
                                        text = "${user.email} • ${user.role} • ${user.subscriptionPlan}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        val nextPlan = if (user.planEnum == SubscriptionPlan.ULTRA_4K) {
                                            SubscriptionPlan.FREE
                                        } else {
                                            SubscriptionPlan.ULTRA_4K
                                        }
                                        TextButton(onClick = { onUpdateUser(user.userId.ifBlank { user.id }, nextPlan, user.roleEnum) }) {
                                            Text("Set ${nextPlan.label}", color = ElectricBlue)
                                        }
                                        val nextRole = if (user.roleEnum == UserRole.ADMIN) UserRole.USER else UserRole.ADMIN
                                        TextButton(onClick = { onUpdateUser(user.userId.ifBlank { user.id }, user.planEnum, nextRole) }) {
                                            Text("Make ${nextRole.name}", color = RoyalPurple)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(80.dp)) }
            }
        }
    }

    if (showAddDialog) {
        AdminCreateDialog(
            tab = activeTab,
            onDismiss = { showAddDialog = false },
            onSaveChannel = { onSaveChannel(it); showAddDialog = false },
            onSaveMovie = { onSaveMovie(it); showAddDialog = false },
            onSaveSeries = { onSaveSeries(it); showAddDialog = false },
            onSaveBanner = { onSaveBanner(it); showAddDialog = false },
            onSaveCategory = { onSaveCategory(it); showAddDialog = false }
        )
    }
}

@Composable
private fun AdminRowCard(
    title: String,
    subtitle: String,
    meta: String,
    onDelete: () -> Unit
) {
    Surface(
        color = ObsidianSurfaceElevated,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, ObsidianOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = ElectricBlue,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (meta.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete $title",
                    tint = LiveCrimson
                )
            }
        }
    }
}

@Composable
private fun AdminCreateDialog(
    tab: AdminTab,
    onDismiss: () -> Unit,
    onSaveChannel: (TvChannel) -> Unit,
    onSaveMovie: (Movie) -> Unit,
    onSaveSeries: (WebSeries) -> Unit,
    onSaveBanner: (Banner) -> Unit,
    onSaveCategory: (Category) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var subtitleOrDesc by remember { mutableStateOf("") }
    var categoryOrGenre by remember { mutableStateOf(if (tab == AdminTab.CHANNELS) "Entertainment" else "Sci-Fi") }
    var streamUrl by remember { mutableStateOf(LicensedCatalogSeed.STREAM_HLS_MUX_BBB) }
    var thumbnailKey by remember { mutableStateOf("cosmos") }
    var numberField by remember { mutableStateOf("501") }
    var extraBadgeOrRating by remember { mutableStateOf(if (tab == AdminTab.BANNERS) "NEW" else "1080p HD") }
    var scopeDraft by remember { mutableStateOf(CategoryScope.CHANNEL.name) }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurfaceElevated,
        title = { Text("Add ${tab.label}", color = Color.White) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (validationError != null) {
                    Text(
                        text = validationError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = LiveCrimson
                    )
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; validationError = null },
                    label = { Text(if (tab == AdminTab.CATEGORIES) "Category Name" else "Title") },
                    singleLine = true
                )
                if (tab != AdminTab.CATEGORIES) {
                    OutlinedTextField(
                        value = subtitleOrDesc,
                        onValueChange = { subtitleOrDesc = it },
                        label = { Text(if (tab == AdminTab.BANNERS) "Subtitle" else "Description") }
                    )
                }
                when (tab) {
                    AdminTab.CHANNELS -> {
                        OutlinedTextField(value = numberField, onValueChange = { numberField = it }, label = { Text("Channel Number") }, singleLine = true)
                        OutlinedTextField(value = categoryOrGenre, onValueChange = { categoryOrGenre = it }, label = { Text("Category (News/Sports/Music...)") }, singleLine = true)
                        OutlinedTextField(value = streamUrl, onValueChange = { streamUrl = it; validationError = null }, label = { Text("HTTPS Stream URL") })
                        OutlinedTextField(value = extraBadgeOrRating, onValueChange = { extraBadgeOrRating = it }, label = { Text("Quality Label") }, singleLine = true)
                        OutlinedTextField(value = thumbnailKey, onValueChange = { thumbnailKey = it }, label = { Text("Artwork Key (cosmos/cyber/ocean/sports or https://)") }, singleLine = true)
                    }
                    AdminTab.MOVIES -> {
                        OutlinedTextField(value = categoryOrGenre, onValueChange = { categoryOrGenre = it }, label = { Text("Genre") }, singleLine = true)
                        OutlinedTextField(value = numberField, onValueChange = { numberField = it }, label = { Text("Release Year") }, singleLine = true)
                        OutlinedTextField(value = streamUrl, onValueChange = { streamUrl = it; validationError = null }, label = { Text("HTTPS Stream URL") })
                        OutlinedTextField(value = extraBadgeOrRating, onValueChange = { extraBadgeOrRating = it }, label = { Text("Quality Label") }, singleLine = true)
                        OutlinedTextField(value = thumbnailKey, onValueChange = { thumbnailKey = it }, label = { Text("Artwork Key (cosmos/cyber/ocean/sports)") }, singleLine = true)
                    }
                    AdminTab.SERIES -> {
                        OutlinedTextField(value = categoryOrGenre, onValueChange = { categoryOrGenre = it }, label = { Text("Genre") }, singleLine = true)
                        OutlinedTextField(value = numberField, onValueChange = { numberField = it }, label = { Text("Seasons Count") }, singleLine = true)
                        OutlinedTextField(value = thumbnailKey, onValueChange = { thumbnailKey = it }, label = { Text("Artwork Key (cosmos/cyber/ocean/sports)") }, singleLine = true)
                    }
                    AdminTab.BANNERS -> {
                        OutlinedTextField(value = extraBadgeOrRating, onValueChange = { extraBadgeOrRating = it }, label = { Text("Badge Text") }, singleLine = true)
                        OutlinedTextField(value = numberField, onValueChange = { numberField = it }, label = { Text("Priority (0-100)") }, singleLine = true)
                        OutlinedTextField(value = streamUrl, onValueChange = { streamUrl = it; validationError = null }, label = { Text("HTTPS Stream URL") })
                        OutlinedTextField(value = thumbnailKey, onValueChange = { thumbnailKey = it }, label = { Text("Artwork Key (cosmos/cyber/ocean/sports)") }, singleLine = true)
                    }
                    AdminTab.CATEGORIES -> {
                        OutlinedTextField(value = scopeDraft, onValueChange = { scopeDraft = it.uppercase() }, label = { Text("Scope (CHANNEL/MOVIE/SERIES)") }, singleLine = true)
                        OutlinedTextField(value = numberField, onValueChange = { numberField = it }, label = { Text("Sort Order") }, singleLine = true)
                    }
                    AdminTab.USERS -> Unit
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val safeTitle = title.trim()
                    if (safeTitle.isBlank()) {
                        validationError = "Please enter a title or name."
                        return@Button
                    }
                    val trimmedUrl = streamUrl.trim()
                    val requiresUrl = tab == AdminTab.CHANNELS || tab == AdminTab.MOVIES || tab == AdminTab.BANNERS
                    if (requiresUrl && !trimmedUrl.startsWith("https://")) {
                        validationError = "Stream URL must start with https://"
                        return@Button
                    }
                    val num = numberField.toLongOrNull() ?: 1L
                    when (tab) {
                        AdminTab.CHANNELS -> onSaveChannel(
                            TvChannel(
                                title = safeTitle,
                                number = num.coerceIn(1L, 9999L),
                                category = categoryOrGenre.trim().ifBlank { "Entertainment" },
                                description = subtitleOrDesc.trim(),
                                streamUrl = trimmedUrl,
                                thumbnailKey = thumbnailKey.trim().ifBlank { "sports" },
                                qualityLabel = extraBadgeOrRating.trim().ifBlank { "1080p HD" },
                                liveNow = true
                            )
                        )
                        AdminTab.MOVIES -> onSaveMovie(
                            Movie(
                                title = safeTitle,
                                description = subtitleOrDesc.trim(),
                                genre = categoryOrGenre.trim().ifBlank { "Sci-Fi" },
                                releaseYear = num.coerceIn(1900L, 2100L),
                                durationMinutes = 90L,
                                rating = "PG-13",
                                qualityLabel = extraBadgeOrRating.trim().ifBlank { "1080p HD" },
                                streamUrl = trimmedUrl,
                                thumbnailKey = thumbnailKey.trim().ifBlank { "cosmos" },
                                featured = false,
                                trending = true
                            )
                        )
                        AdminTab.SERIES -> onSaveSeries(
                            WebSeries(
                                title = safeTitle,
                                description = subtitleOrDesc.trim(),
                                genre = categoryOrGenre.trim().ifBlank { "Thriller" },
                                releaseYear = 2025L,
                                rating = "TV-14",
                                thumbnailKey = thumbnailKey.trim().ifBlank { "cyber" },
                                seasonsCount = num.coerceIn(1L, 20L),
                                popular = true
                            )
                        )
                        AdminTab.BANNERS -> onSaveBanner(
                            Banner(
                                title = safeTitle,
                                subtitle = subtitleOrDesc.trim(),
                                badge = extraBadgeOrRating.trim().ifBlank { "FEATURED" },
                                contentType = ContentType.MOVIE.name,
                                contentId = "custom_${safeTitle.lowercase().replace(" ", "_")}",
                                streamUrl = trimmedUrl,
                                thumbnailKey = thumbnailKey.trim().ifBlank { "cosmos" },
                                priority = num.coerceIn(0L, 1000L),
                                active = true
                            )
                        )
                        AdminTab.CATEGORIES -> onSaveCategory(
                            Category(
                                name = safeTitle,
                                scope = if (scopeDraft in listOf("CHANNEL", "MOVIE", "SERIES")) scopeDraft else "CHANNEL",
                                sortOrder = num.coerceIn(0L, 1000L)
                            )
                        )
                        AdminTab.USERS -> Unit
                    }
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
