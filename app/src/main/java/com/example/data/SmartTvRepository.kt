package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class SmartTvRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun sanitizeDocId(raw: String): String {
        val cleaned = raw.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        return cleaned.take(120).ifBlank { "item_${UUID.randomUUID().toString().replace("-", "").take(12)}" }
    }

    private fun <T> Flow<T>.logAndRethrow(path: String, op: OperationType, expectedUid: String? = null): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            val stillValidUser = expectedUid == null || auth.currentUser?.uid == expectedUid
            if (exceptionToLog != null && stillValidUser) {
                handleFirestoreError(exceptionToLog, op, path)
            }
            throw error
        }

    // --- User Profile & Admin Check ---

    suspend fun ensureUserProfileExists(): Result<UserProfile> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        val uid = user.uid
        val docRef = db.collection("users").document(uid)
        return try {
            val snap = docRef.get().await()
            if (snap.exists()) {
                val profile = snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: UserProfile(id = uid, userId = uid, displayName = user.displayName ?: "Viewer", email = user.email ?: "")
                Result.success(profile)
            } else {
                val displayName = (user.displayName?.takeIf { it.isNotBlank() } ?: "Smart TV Viewer").take(80)
                val email = (user.email ?: "").take(160)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to displayName,
                    "email" to email,
                    "photoUrl" to user.photoUrl?.toString()?.take(500),
                    "subscriptionPlan" to SubscriptionPlan.FREE.name,
                    "subscriptionStatus" to SubscriptionStatus.ACTIVE.name,
                    "role" to UserRole.USER.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
                val created = docRef.get().await()
                    .toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: UserProfile(id = uid, userId = uid, displayName = displayName, email = email)
                Result.success(created)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun checkIsAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        if (user.email == LicensedCatalogSeed.ADMIN_EMAIL && user.isEmailVerified) return true
        return try {
            val snap = db.collection("admins").document(user.uid).get().await()
            snap.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "admins/${user.uid}")
            false
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        require(userId.isNotBlank())
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .logAndRethrow("users/$userId", OperationType.GET, userId)
        )
    }

    suspend fun updateProfile(userId: String, displayName: String): Result<Unit> {
        val trimmed = displayName.trim().take(80)
        if (trimmed.isBlank()) return Result.failure(IllegalArgumentException("Display name cannot be empty."))
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            db.collection("users").document(userId)
                .update(
                    mapOf(
                        "displayName" to trimmed,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSubscription(userId: String, plan: SubscriptionPlan, status: SubscriptionStatus = SubscriptionStatus.ACTIVE): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            db.collection("users").document(userId)
                .update(
                    mapOf(
                        "subscriptionPlan" to plan.name,
                        "subscriptionStatus" to status.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Watch History & Favorites ---

    fun observeWatchHistory(userId: String): Flow<List<WatchHistoryEntry>> = flow {
        require(userId.isNotBlank())
        val path = "users/$userId/watchHistory"
        emitAll(
            db.collection("users").document(userId).collection("watchHistory")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(WatchHistoryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logAndRethrow(path, OperationType.LIST, userId)
        )
    }

    suspend fun saveWatchHistory(userId: String, entry: MediaPlaybackItem, positionMs: Long, durationMs: Long): Result<Unit> {
        val historyId = sanitizeDocId(entry.contentId)
        val path = "users/$userId/watchHistory/$historyId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val safeUrl = if (entry.streamUrl.startsWith("https://")) entry.streamUrl else return Result.failure(IllegalArgumentException("Stream URL must start with https://"))
            val docRef = db.collection("users").document(userId).collection("watchHistory").document(historyId)
            val existing = docRef.get().await()
            val payload = mutableMapOf<String, Any?>(
                "title" to entry.title.take(160).ifBlank { "Untitled" },
                "subtitle" to entry.subtitle.take(160),
                "thumbnailKey" to entry.thumbnailKey.take(500).ifBlank { "cosmos" },
                "streamUrl" to safeUrl.take(1000),
                "positionMs" to positionMs.coerceAtLeast(0L),
                "durationMs" to durationMs.coerceAtLeast(0L),
                "seasonNumber" to entry.seasonNumber?.coerceIn(0L, 100L),
                "episodeNumber" to entry.episodeNumber?.coerceIn(0L, 1000L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existing.exists()) {
                docRef.update(payload.filterValues { it != null }).await()
            } else {
                payload["contentId"] = entry.contentId.take(128).ifBlank { historyId }
                payload["contentType"] = entry.contentType.name
                docRef.set(payload.filterValues { it != null }).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun removeWatchHistory(userId: String, historyId: String): Result<Unit> {
        val safeId = sanitizeDocId(historyId)
        val path = "users/$userId/watchHistory/$safeId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(userId).collection("watchHistory").document(safeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeFavorites(userId: String): Flow<List<FavoriteItem>> = flow {
        require(userId.isNotBlank())
        val path = "users/$userId/favorites"
        emitAll(
            db.collection("users").document(userId).collection("favorites")
                .snapshots()
                .map { snap -> snap.toObjects(FavoriteItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logAndRethrow(path, OperationType.LIST, userId)
        )
    }

    suspend fun toggleFavorite(
        userId: String,
        contentId: String,
        contentType: ContentType,
        title: String,
        category: String,
        thumbnailKey: String,
        currentlyFavorite: Boolean
    ): Result<Boolean> {
        val favId = sanitizeDocId("${contentType.name.lowercase()}_$contentId")
        val path = "users/$userId/favorites/$favId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val docRef = db.collection("users").document(userId).collection("favorites").document(favId)
            if (currentlyFavorite) {
                docRef.delete().await()
                Result.success(false)
            } else {
                val payload = mapOf(
                    "contentId" to contentId.take(128),
                    "contentType" to contentType.name,
                    "title" to title.take(160).ifBlank { "Untitled" },
                    "category" to category.take(80).ifBlank { "General" },
                    "thumbnailKey" to thumbnailKey.take(500).ifBlank { "cosmos" },
                    "createdAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Catalog Reads (Global Authenticated) ---

    fun observeChannels(): Flow<List<TvChannel>> =
        db.collection("channels")
            .snapshots()
            .map { snap ->
                snap.toObjects(TvChannel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.number }
            }
            .logAndRethrow("channels", OperationType.LIST)

    fun observeMovies(): Flow<List<Movie>> =
        db.collection("movies")
            .snapshots()
            .map { snap -> snap.toObjects(Movie::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logAndRethrow("movies", OperationType.LIST)

    fun observeSeries(): Flow<List<WebSeries>> =
        db.collection("series")
            .snapshots()
            .map { snap -> snap.toObjects(WebSeries::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logAndRethrow("series", OperationType.LIST)

    fun observeEpisodes(seriesId: String): Flow<List<Episode>> {
        val safeSeriesId = sanitizeDocId(seriesId)
        val path = "series/$safeSeriesId/episodes"
        return db.collection("series").document(safeSeriesId).collection("episodes")
            .snapshots()
            .map { snap ->
                snap.toObjects(Episode::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareBy({ it.seasonNumber }, { it.episodeNumber }))
            }
            .logAndRethrow(path, OperationType.LIST)
    }

    fun observeBanners(): Flow<List<Banner>> =
        db.collection("banners")
            .snapshots()
            .map { snap ->
                snap.toObjects(Banner::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.priority }
            }
            .logAndRethrow("banners", OperationType.LIST)

    fun observeCategories(): Flow<List<Category>> =
        db.collection("categories")
            .snapshots()
            .map { snap ->
                snap.toObjects(Category::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.sortOrder }
            }
            .logAndRethrow("categories", OperationType.LIST)

    fun observeAllUsers(): Flow<List<UserProfile>> =
        db.collection("users")
            .snapshots()
            .map { snap -> snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logAndRethrow("users", OperationType.LIST)

    // --- Admin Catalog Management ---

    suspend fun seedLicensedCatalog(): Result<Unit> {
        return try {
            requireUserId()
            val batch = db.batch()
            val now = FieldValue.serverTimestamp()

            LicensedCatalogSeed.defaultCategories.forEach { cat ->
                batch.set(
                    db.collection("categories").document(sanitizeDocId(cat.id)),
                    mapOf(
                        "name" to cat.name,
                        "scope" to cat.scope,
                        "sortOrder" to cat.sortOrder,
                        "createdAt" to now,
                        "updatedAt" to now
                    )
                )
            }
            LicensedCatalogSeed.defaultChannels.forEach { ch ->
                batch.set(
                    db.collection("channels").document(sanitizeDocId(ch.id)),
                    mapOf(
                        "title" to ch.title,
                        "number" to ch.number,
                        "category" to ch.category,
                        "description" to ch.description,
                        "streamUrl" to ch.streamUrl,
                        "thumbnailKey" to ch.thumbnailKey,
                        "qualityLabel" to ch.qualityLabel,
                        "liveNow" to ch.liveNow,
                        "createdAt" to now,
                        "updatedAt" to now
                    )
                )
            }
            LicensedCatalogSeed.defaultMovies.forEach { mv ->
                batch.set(
                    db.collection("movies").document(sanitizeDocId(mv.id)),
                    mapOf(
                        "title" to mv.title,
                        "description" to mv.description,
                        "genre" to mv.genre,
                        "releaseYear" to mv.releaseYear,
                        "durationMinutes" to mv.durationMinutes,
                        "rating" to mv.rating,
                        "qualityLabel" to mv.qualityLabel,
                        "streamUrl" to mv.streamUrl,
                        "thumbnailKey" to mv.thumbnailKey,
                        "featured" to mv.featured,
                        "trending" to mv.trending,
                        "createdAt" to now,
                        "updatedAt" to now
                    )
                )
            }
            LicensedCatalogSeed.defaultSeries.forEach { sr ->
                val sId = sanitizeDocId(sr.id)
                batch.set(
                    db.collection("series").document(sId),
                    mapOf(
                        "title" to sr.title,
                        "description" to sr.description,
                        "genre" to sr.genre,
                        "releaseYear" to sr.releaseYear,
                        "rating" to sr.rating,
                        "thumbnailKey" to sr.thumbnailKey,
                        "seasonsCount" to sr.seasonsCount,
                        "popular" to sr.popular,
                        "createdAt" to now,
                        "updatedAt" to now
                    )
                )
            }
            LicensedCatalogSeed.defaultBanners.forEach { bn ->
                batch.set(
                    db.collection("banners").document(sanitizeDocId(bn.id)),
                    mapOf(
                        "title" to bn.title,
                        "subtitle" to bn.subtitle,
                        "badge" to bn.badge,
                        "contentType" to bn.contentType,
                        "contentId" to bn.contentId,
                        "streamUrl" to bn.streamUrl,
                        "thumbnailKey" to bn.thumbnailKey,
                        "priority" to bn.priority,
                        "active" to bn.active,
                        "createdAt" to now,
                        "updatedAt" to now
                    )
                )
            }
            batch.commit().await()

            // Commit episodes after series docs exist (satisfies exists() rule!)
            val epBatch = db.batch()
            LicensedCatalogSeed.defaultEpisodes.forEach { (seriesId, eps) ->
                val sId = sanitizeDocId(seriesId)
                eps.forEach { ep ->
                    epBatch.set(
                        db.collection("series").document(sId).collection("episodes").document(sanitizeDocId(ep.id)),
                        mapOf(
                            "seriesId" to sId,
                            "seasonNumber" to ep.seasonNumber,
                            "episodeNumber" to ep.episodeNumber,
                            "title" to ep.title,
                            "description" to ep.description,
                            "durationMinutes" to ep.durationMinutes,
                            "streamUrl" to ep.streamUrl,
                            "thumbnailKey" to ep.thumbnailKey,
                            "createdAt" to now,
                            "updatedAt" to now
                        )
                    )
                }
            }
            epBatch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "catalog_seed")
            Result.failure(e)
        }
    }

    suspend fun upsertChannel(channel: TvChannel): Result<Unit> {
        val docId = sanitizeDocId(channel.id.ifBlank { "ch_${channel.title.lowercase()}" })
        val docRef = db.collection("channels").document(docId)
        return try {
            requireUserId()
            require(channel.title.isNotBlank()) { "Channel title required." }
            require(channel.streamUrl.startsWith("https://")) { "Stream URL must start with https://" }
            val existing = docRef.get().await()
            val payload = mutableMapOf<String, Any>(
                "title" to channel.title.trim().take(120),
                "number" to channel.number.coerceIn(1L, 9999L),
                "category" to channel.category.trim().take(60).ifBlank { "Entertainment" },
                "description" to channel.description.trim().take(600),
                "streamUrl" to channel.streamUrl.trim().take(1000),
                "thumbnailKey" to channel.thumbnailKey.trim().take(500).ifBlank { "sports" },
                "qualityLabel" to channel.qualityLabel.trim().take(40).ifBlank { "1080p HD" },
                "liveNow" to channel.liveNow,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existing.exists()) {
                docRef.update(payload).await()
            } else {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteChannel(channelId: String): Result<Unit> = deleteDoc("channels", channelId)

    suspend fun upsertMovie(movie: Movie): Result<Unit> {
        val docId = sanitizeDocId(movie.id.ifBlank { "mv_${movie.title.lowercase()}" })
        val docRef = db.collection("movies").document(docId)
        return try {
            requireUserId()
            require(movie.title.isNotBlank()) { "Movie title required." }
            require(movie.streamUrl.startsWith("https://")) { "Stream URL must start with https://" }
            val existing = docRef.get().await()
            val payload = mutableMapOf<String, Any?>(
                "title" to movie.title.trim().take(160),
                "description" to movie.description.trim().take(1500),
                "genre" to movie.genre.trim().take(60).ifBlank { "Sci-Fi" },
                "releaseYear" to movie.releaseYear.coerceIn(1900L, 2100L),
                "durationMinutes" to movie.durationMinutes.coerceIn(1L, 600L),
                "rating" to movie.rating.trim().take(20).ifBlank { "PG-13" },
                "qualityLabel" to movie.qualityLabel.trim().take(40).ifBlank { "1080p HD" },
                "streamUrl" to movie.streamUrl.trim().take(1000),
                "subtitleUrl" to movie.subtitleUrl?.trim()?.takeIf { it.startsWith("https://") }?.take(1000),
                "thumbnailKey" to movie.thumbnailKey.trim().take(500).ifBlank { "cosmos" },
                "featured" to movie.featured,
                "trending" to movie.trending,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existing.exists()) {
                docRef.update(payload.filterValues { it != null }).await()
            } else {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload.filterValues { it != null }).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteMovie(movieId: String): Result<Unit> = deleteDoc("movies", movieId)

    suspend fun upsertSeries(series: WebSeries): Result<Unit> {
        val docId = sanitizeDocId(series.id.ifBlank { "sr_${series.title.lowercase()}" })
        val docRef = db.collection("series").document(docId)
        return try {
            requireUserId()
            require(series.title.isNotBlank()) { "Series title required." }
            val existing = docRef.get().await()
            val payload = mutableMapOf<String, Any>(
                "title" to series.title.trim().take(160),
                "description" to series.description.trim().take(1500),
                "genre" to series.genre.trim().take(60).ifBlank { "Thriller" },
                "releaseYear" to series.releaseYear.coerceIn(1900L, 2100L),
                "rating" to series.rating.trim().take(20).ifBlank { "TV-14" },
                "thumbnailKey" to series.thumbnailKey.trim().take(500).ifBlank { "cyber" },
                "seasonsCount" to series.seasonsCount.coerceIn(1L, 100L),
                "popular" to series.popular,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existing.exists()) {
                docRef.update(payload).await()
            } else {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteSeries(seriesId: String): Result<Unit> = deleteDoc("series", seriesId)

    suspend fun upsertBanner(banner: Banner): Result<Unit> {
        val docId = sanitizeDocId(banner.id.ifBlank { "bn_${banner.title.lowercase()}" })
        val docRef = db.collection("banners").document(docId)
        return try {
            requireUserId()
            require(banner.title.isNotBlank()) { "Banner title required." }
            require(banner.streamUrl.startsWith("https://")) { "Stream URL must start with https://" }
            val existing = docRef.get().await()
            val payload = mutableMapOf<String, Any>(
                "title" to banner.title.trim().take(120),
                "subtitle" to banner.subtitle.trim().take(200),
                "badge" to banner.badge.trim().take(40).ifBlank { "FEATURED" },
                "contentType" to banner.contentType,
                "contentId" to banner.contentId.trim().take(128).ifBlank { docId },
                "streamUrl" to banner.streamUrl.trim().take(1000),
                "thumbnailKey" to banner.thumbnailKey.trim().take(500).ifBlank { "cosmos" },
                "priority" to banner.priority.coerceIn(0L, 1000L),
                "active" to banner.active,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existing.exists()) {
                docRef.update(payload).await()
            } else {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteBanner(bannerId: String): Result<Unit> = deleteDoc("banners", bannerId)

    suspend fun upsertCategory(category: Category): Result<Unit> {
        val docId = sanitizeDocId(category.id.ifBlank { "cat_${category.scope.lowercase()}_${category.name.lowercase()}" })
        val docRef = db.collection("categories").document(docId)
        return try {
            requireUserId()
            require(category.name.isNotBlank()) { "Category name required." }
            val existing = docRef.get().await()
            val payload = mutableMapOf<String, Any>(
                "name" to category.name.trim().take(60),
                "scope" to category.scope,
                "sortOrder" to category.sortOrder.coerceIn(0L, 1000L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existing.exists()) {
                docRef.update(payload).await()
            } else {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteCategory(categoryId: String): Result<Unit> = deleteDoc("categories", categoryId)

    suspend fun updateUserByAdmin(targetUserId: String, plan: SubscriptionPlan, role: UserRole): Result<Unit> {
        val path = "users/$targetUserId"
        return try {
            requireUserId()
            db.collection("users").document(targetUserId)
                .update(
                    mapOf(
                        "subscriptionPlan" to plan.name,
                        "role" to role.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private suspend fun deleteDoc(collection: String, docId: String): Result<Unit> {
        val safeId = sanitizeDocId(docId)
        val path = "$collection/$safeId"
        return try {
            requireUserId()
            db.collection(collection).document(safeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
