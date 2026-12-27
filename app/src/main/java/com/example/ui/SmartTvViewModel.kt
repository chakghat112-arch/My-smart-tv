package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.Banner
import com.example.data.Category
import com.example.data.ContentType
import com.example.data.Episode
import com.example.data.FavoriteItem
import com.example.data.LicensedCatalogSeed
import com.example.data.MediaPlaybackItem
import com.example.data.Movie
import com.example.data.SmartTvRepository
import com.example.data.SubscriptionPlan
import com.example.data.SubscriptionStatus
import com.example.data.TvChannel
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.WatchHistoryEntry
import com.example.data.WebSeries
import com.example.data.unwrapFirestoreError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SmartTvViewModel(
    private val repository: SmartTvRepository,
    val currentUserId: String
) : ViewModel() {

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _isSeeding = MutableStateFlow(false)
    val isSeeding: StateFlow<Boolean> = _isSeeding.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages = _messages.asSharedFlow()

    private val _activePlayback = MutableStateFlow<MediaPlaybackItem?>(null)
    val activePlayback: StateFlow<MediaPlaybackItem?> = _activePlayback.asStateFlow()

    private val _selectedMovie = MutableStateFlow<Movie?>(null)
    val selectedMovie: StateFlow<Movie?> = _selectedMovie.asStateFlow()

    private val _selectedSeries = MutableStateFlow<WebSeries?>(null)
    val selectedSeries: StateFlow<WebSeries?> = _selectedSeries.asStateFlow()

    private val _seriesEpisodes = MutableStateFlow<List<Episode>>(emptyList())
    val seriesEpisodes: StateFlow<List<Episode>> = _seriesEpisodes.asStateFlow()

    private val _episodesLoading = MutableStateFlow(false)
    val episodesLoading: StateFlow<Boolean> = _episodesLoading.asStateFlow()

    private var episodesJob: Job? = null

    val userProfile: StateFlow<UiState<UserProfile?>> = repository.observeUserProfile(currentUserId)
        .asUiState("profile")

    val watchHistory: StateFlow<UiState<List<WatchHistoryEntry>>> = repository.observeWatchHistory(currentUserId)
        .asUiState("watchHistory")

    val favorites: StateFlow<UiState<List<FavoriteItem>>> = repository.observeFavorites(currentUserId)
        .asUiState("favorites")

    val channelsState: StateFlow<UiState<List<TvChannel>>> = repository.observeChannels()
        .asUiState("channels")

    val moviesState: StateFlow<UiState<List<Movie>>> = repository.observeMovies()
        .asUiState("movies")

    val seriesState: StateFlow<UiState<List<WebSeries>>> = repository.observeSeries()
        .asUiState("series")

    val bannersState: StateFlow<UiState<List<Banner>>> = repository.observeBanners()
        .asUiState("banners")

    val categoriesState: StateFlow<UiState<List<Category>>> = repository.observeCategories()
        .asUiState("categories")

    private val _adminUsers = MutableStateFlow<List<UserProfile>>(emptyList())
    val adminUsers: StateFlow<List<UserProfile>> = _adminUsers.asStateFlow()

    init {
        initializeSession()
    }

    private fun <T> Flow<T>.asUiState(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val root = error.unwrapFirestoreError()
                Log.w(TAG, "Error observing $label", root)
                emit(UiState.Error(root.localizedMessage ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    private fun initializeSession() {
        viewModelScope.launch {
            repository.ensureUserProfileExists()
                .onFailure { emitMessage("Profile sync paused: ${it.localizedMessage}") }
            val admin = repository.checkIsAdmin()
            _isAdmin.value = admin
            if (admin) {
                observeAdminUsers()
            }
        }
    }

    private fun observeAdminUsers() {
        viewModelScope.launch {
            repository.observeAllUsers()
                .catch { error ->
                    val root = error.unwrapFirestoreError()
                    Log.w(TAG, "Admin users stream error", root)
                }
                .collect { users ->
                    _adminUsers.value = users
                }
        }
    }

    private fun emitMessage(text: String) {
        _messages.tryEmit(text)
    }

    // --- Catalog helpers (live Firestore when populated, verified licensed defaults if unseeded) ---

    fun effectiveChannels(state: UiState<List<TvChannel>>): List<TvChannel> {
        if (state is UiState.Success && state.data.isNotEmpty()) {
            val hasDd = state.data.any { it.category.equals(LicensedCatalogSeed.DD_CATEGORY, ignoreCase = true) }
            return if (hasDd) {
                state.data
            } else {
                (LicensedCatalogSeed.ddFreeDishChannels + state.data).sortedBy { it.number }
            }
        }
        return LicensedCatalogSeed.defaultChannels
    }

    fun effectiveMovies(state: UiState<List<Movie>>): List<Movie> =
        if (state is UiState.Success && state.data.isNotEmpty()) state.data else LicensedCatalogSeed.defaultMovies

    fun effectiveSeries(state: UiState<List<WebSeries>>): List<WebSeries> =
        if (state is UiState.Success && state.data.isNotEmpty()) state.data else LicensedCatalogSeed.defaultSeries

    fun effectiveBanners(state: UiState<List<Banner>>): List<Banner> =
        if (state is UiState.Success && state.data.isNotEmpty()) state.data.filter { it.active } else LicensedCatalogSeed.defaultBanners

    fun effectiveCategories(state: UiState<List<Category>>): List<Category> {
        if (state is UiState.Success && state.data.isNotEmpty()) {
            val hasDd = state.data.any { it.name.equals(LicensedCatalogSeed.DD_CATEGORY, ignoreCase = true) }
            return if (hasDd) state.data else listOf(LicensedCatalogSeed.defaultCategories.first()) + state.data
        }
        return LicensedCatalogSeed.defaultCategories
    }

    // --- Navigation & Playback ---

    fun playItem(item: MediaPlaybackItem) {
        _activePlayback.value = item
    }

    fun closePlayer() {
        _activePlayback.value = null
    }

    fun openMovieDetails(movie: Movie) {
        _selectedMovie.value = movie
    }

    fun closeMovieDetails() {
        _selectedMovie.value = null
    }

    fun openSeriesDetails(series: WebSeries) {
        episodesJob?.cancel()
        _selectedSeries.value = series
        _episodesLoading.value = true
        _seriesEpisodes.value = LicensedCatalogSeed.defaultEpisodes[series.id].orEmpty()
        episodesJob = viewModelScope.launch {
            repository.observeEpisodes(series.id)
                .catch { error ->
                    val root = error.unwrapFirestoreError()
                    Log.w(TAG, "Episodes load error for ${series.id}", root)
                    _episodesLoading.value = false
                }
                .collect { eps ->
                    if (eps.isNotEmpty()) {
                        _seriesEpisodes.value = eps
                    }
                    _episodesLoading.value = false
                }
        }
    }

    fun closeSeriesDetails() {
        episodesJob?.cancel()
        episodesJob = null
        _selectedSeries.value = null
    }

    fun savePlaybackProgress(item: MediaPlaybackItem, positionMs: Long, durationMs: Long) {
        viewModelScope.launch {
            repository.saveWatchHistory(currentUserId, item, positionMs, durationMs)
        }
    }

    fun removeHistoryItem(historyId: String) {
        viewModelScope.launch {
            repository.removeWatchHistory(currentUserId, historyId)
                .onSuccess { emitMessage("Removed from watch history") }
                .onFailure { emitMessage("Could not remove item: ${it.localizedMessage}") }
        }
    }

    fun toggleFavorite(
        contentId: String,
        contentType: ContentType,
        title: String,
        category: String,
        thumbnailKey: String,
        currentlyFavorite: Boolean
    ) {
        viewModelScope.launch {
            repository.toggleFavorite(
                userId = currentUserId,
                contentId = contentId,
                contentType = contentType,
                title = title,
                category = category,
                thumbnailKey = thumbnailKey,
                currentlyFavorite = currentlyFavorite
            ).onSuccess { added ->
                emitMessage(if (added) "Added to My List" else "Removed from My List")
            }.onFailure {
                emitMessage("Could not update favorites: ${it.localizedMessage}")
            }
        }
    }

    // --- Account & Subscription ---

    fun updateDisplayName(newName: String) {
        viewModelScope.launch {
            repository.updateProfile(currentUserId, newName)
                .onSuccess { emitMessage("Profile updated") }
                .onFailure { emitMessage(it.localizedMessage ?: "Failed to update profile") }
        }
    }

    fun changeSubscription(plan: SubscriptionPlan, status: SubscriptionStatus = SubscriptionStatus.ACTIVE) {
        viewModelScope.launch {
            repository.updateSubscription(currentUserId, plan, status)
                .onSuccess { emitMessage("Subscription updated to ${plan.label}") }
                .onFailure { emitMessage(it.localizedMessage ?: "Failed to update subscription") }
        }
    }

    // --- Admin Panel Actions ---

    fun seedCatalog() {
        if (_isSeeding.value) return
        _isSeeding.value = true
        viewModelScope.launch {
            repository.seedLicensedCatalog()
                .onSuccess { emitMessage("Licensed streaming catalog synced to Firestore") }
                .onFailure { emitMessage("Seed failed: ${it.localizedMessage}") }
            _isSeeding.value = false
        }
    }

    fun saveChannel(channel: TvChannel) {
        viewModelScope.launch {
            repository.upsertChannel(channel)
                .onSuccess { emitMessage("Channel saved: ${channel.title}") }
                .onFailure { emitMessage("Channel error: ${it.localizedMessage}") }
        }
    }

    fun removeChannel(channelId: String) {
        viewModelScope.launch {
            repository.deleteChannel(channelId)
                .onSuccess { emitMessage("Channel removed") }
                .onFailure { emitMessage("Delete failed: ${it.localizedMessage}") }
        }
    }

    fun saveMovie(movie: Movie) {
        viewModelScope.launch {
            repository.upsertMovie(movie)
                .onSuccess { emitMessage("Movie saved: ${movie.title}") }
                .onFailure { emitMessage("Movie error: ${it.localizedMessage}") }
        }
    }

    fun removeMovie(movieId: String) {
        viewModelScope.launch {
            repository.deleteMovie(movieId)
                .onSuccess { emitMessage("Movie removed") }
                .onFailure { emitMessage("Delete failed: ${it.localizedMessage}") }
        }
    }

    fun saveSeries(series: WebSeries) {
        viewModelScope.launch {
            repository.upsertSeries(series)
                .onSuccess { emitMessage("Series saved: ${series.title}") }
                .onFailure { emitMessage("Series error: ${it.localizedMessage}") }
        }
    }

    fun removeSeries(seriesId: String) {
        viewModelScope.launch {
            repository.deleteSeries(seriesId)
                .onSuccess { emitMessage("Series removed") }
                .onFailure { emitMessage("Delete failed: ${it.localizedMessage}") }
        }
    }

    fun saveBanner(banner: Banner) {
        viewModelScope.launch {
            repository.upsertBanner(banner)
                .onSuccess { emitMessage("Banner saved: ${banner.title}") }
                .onFailure { emitMessage("Banner error: ${it.localizedMessage}") }
        }
    }

    fun removeBanner(bannerId: String) {
        viewModelScope.launch {
            repository.deleteBanner(bannerId)
                .onSuccess { emitMessage("Banner removed") }
                .onFailure { emitMessage("Delete failed: ${it.localizedMessage}") }
        }
    }

    fun saveCategory(category: Category) {
        viewModelScope.launch {
            repository.upsertCategory(category)
                .onSuccess { emitMessage("Category saved: ${category.name}") }
                .onFailure { emitMessage("Category error: ${it.localizedMessage}") }
        }
    }

    fun removeCategory(categoryId: String) {
        viewModelScope.launch {
            repository.deleteCategory(categoryId)
                .onSuccess { emitMessage("Category removed") }
                .onFailure { emitMessage("Delete failed: ${it.localizedMessage}") }
        }
    }

    fun updateUserAccountByAdmin(targetUserId: String, plan: SubscriptionPlan, role: UserRole) {
        viewModelScope.launch {
            try {
                repository.updateUserByAdmin(targetUserId, plan, role)
                    .onSuccess { emitMessage("User permissions updated") }
                    .onFailure { emitMessage("Update failed: ${it.localizedMessage}") }
            } catch (e: CancellationException) {
                throw e
            }
        }
    }

    companion object {
        private const val TAG = "SmartTvVM"
        private const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
