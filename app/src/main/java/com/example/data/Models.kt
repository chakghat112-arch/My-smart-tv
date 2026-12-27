package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ContentType { MOVIE, SERIES, CHANNEL }

enum class SubscriptionPlan(val label: String, val priceMonthly: String, val quality: String, val screens: String) {
    FREE("Free", "$0/mo", "720p HD", "1 Screen"),
    BASIC("Basic", "$6.99/mo", "1080p Full HD", "2 Screens"),
    PREMIUM("Premium", "$12.99/mo", "1080p + HDR", "4 Screens"),
    ULTRA_4K("Ultra 4K", "$17.99/mo", "4K UHD + Dolby", "6 Screens")
}

enum class SubscriptionStatus { ACTIVE, PAUSED, EXPIRED }

enum class UserRole { USER, ADMIN }

enum class CategoryScope { CHANNEL, MOVIE, SERIES }

inline fun <reified T : Enum<T>> safeEnumValueOf(raw: String?, default: T): T {
    if (raw.isNullOrBlank()) return default
    return enumValues<T>().firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: default
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val subscriptionPlan: String = SubscriptionPlan.FREE.name,
    val subscriptionStatus: String = SubscriptionStatus.ACTIVE.name,
    val role: String = UserRole.USER.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val planEnum: SubscriptionPlan get() = safeEnumValueOf(subscriptionPlan, SubscriptionPlan.FREE)
    val statusEnum: SubscriptionStatus get() = safeEnumValueOf(subscriptionStatus, SubscriptionStatus.ACTIVE)
    val roleEnum: UserRole get() = safeEnumValueOf(role, UserRole.USER)
}

@Keep
@IgnoreExtraProperties
data class WatchHistoryEntry(
    @DocumentId val id: String = "",
    val contentId: String = "",
    val contentType: String = ContentType.MOVIE.name,
    val title: String = "",
    val subtitle: String? = null,
    val thumbnailKey: String = "cosmos",
    val streamUrl: String = "",
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val seasonNumber: Long? = null,
    val episodeNumber: Long? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val contentTypeEnum: ContentType get() = safeEnumValueOf(contentType, ContentType.MOVIE)
    val progressFraction: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
}

@Keep
@IgnoreExtraProperties
data class FavoriteItem(
    @DocumentId val id: String = "",
    val contentId: String = "",
    val contentType: String = ContentType.MOVIE.name,
    val title: String = "",
    val category: String = "",
    val thumbnailKey: String = "cosmos",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val contentTypeEnum: ContentType get() = safeEnumValueOf(contentType, ContentType.MOVIE)
}

@Keep
@IgnoreExtraProperties
data class TvChannel(
    @DocumentId val id: String = "",
    val title: String = "",
    val number: Long = 1L,
    val category: String = "News",
    val description: String = "",
    val streamUrl: String = "",
    val thumbnailKey: String = "sports",
    val qualityLabel: String = "1080p HD",
    val liveNow: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Movie(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val genre: String = "Sci-Fi",
    val releaseYear: Long = 2024L,
    val durationMinutes: Long = 90L,
    val rating: String = "PG-13",
    val qualityLabel: String = "4K UHD",
    val streamUrl: String = "",
    val subtitleUrl: String? = null,
    val thumbnailKey: String = "cosmos",
    val featured: Boolean = false,
    val trending: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WebSeries(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val genre: String = "Thriller",
    val releaseYear: Long = 2025L,
    val rating: String = "TV-14",
    val thumbnailKey: String = "cyber",
    val seasonsCount: Long = 1L,
    val popular: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Episode(
    @DocumentId val id: String = "",
    val seriesId: String = "",
    val seasonNumber: Long = 1L,
    val episodeNumber: Long = 1L,
    val title: String = "",
    val description: String = "",
    val durationMinutes: Long = 12L,
    val streamUrl: String = "",
    val subtitleUrl: String? = null,
    val thumbnailKey: String = "cyber",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Banner(
    @DocumentId val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val badge: String = "FEATURED",
    val contentType: String = ContentType.MOVIE.name,
    val contentId: String = "",
    val streamUrl: String = "",
    val thumbnailKey: String = "cosmos",
    val priority: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val contentTypeEnum: ContentType get() = safeEnumValueOf(contentType, ContentType.MOVIE)
}

@Keep
@IgnoreExtraProperties
data class Category(
    @DocumentId val id: String = "",
    val name: String = "",
    val scope: String = CategoryScope.MOVIE.name,
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val scopeEnum: CategoryScope get() = safeEnumValueOf(scope, CategoryScope.MOVIE)
}

/**
 * Unified playback payload sent to the full-screen Media3 ExoPlayer screen.
 */
data class MediaPlaybackItem(
    val contentId: String,
    val contentType: ContentType,
    val title: String,
    val subtitle: String = "",
    val streamUrl: String,
    val thumbnailKey: String = "cosmos",
    val subtitleUrl: String? = null,
    val liveStream: Boolean = false,
    val startPositionMs: Long = 0L,
    val seasonNumber: Long? = null,
    val episodeNumber: Long? = null
)
