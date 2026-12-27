package com.example.data

import com.example.R

/**
 * Maps short thumbnail keys stored in Firestore (or full https:// URLs) to local drawables or Coil models.
 */
fun resolveArtworkModel(thumbnailKey: String): Any = when (thumbnailKey.trim().lowercase()) {
    "cosmos" -> R.drawable.img_hero_cosmos
    "cyber" -> R.drawable.img_hero_cyber
    "ocean" -> R.drawable.img_poster_ocean
    "sports" -> R.drawable.img_poster_sports
    else -> if (thumbnailKey.startsWith("https://")) thumbnailKey else R.drawable.img_hero_cosmos
}

fun previewDrawableForKey(thumbnailKey: String): Int = when (thumbnailKey.trim().lowercase()) {
    "cosmos" -> R.drawable.img_hero_cosmos
    "cyber" -> R.drawable.img_hero_cyber
    "ocean" -> R.drawable.img_poster_ocean
    "sports" -> R.drawable.img_poster_sports
    else -> R.drawable.img_hero_cosmos
}

/**
 * Legally licensed CC-BY / open reference streams (Blender Foundation, Google Sample Videos,
 * Mux HLS, and Apple HLS Adaptive Reference Streams).
 */
object LicensedCatalogSeed {

    const val ADMIN_EMAIL = "rm0345729@gmail.com"

    // Open, reliable HTTPS streaming URLs
    const val STREAM_TEARS_OF_STEEL = "https://storage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4"
    const val STREAM_SINTEL = "https://storage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4"
    const val STREAM_BIG_BUCK_BUNNY = "https://storage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4"
    const val STREAM_ELEPHANTS_DREAM = "https://storage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4"
    const val STREAM_BLAZES = "https://storage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4"
    const val STREAM_ESCAPES = "https://storage.googleapis.com/gtv-videos-bucket/sample/ForBiggerEscapes.mp4"
    const val STREAM_FUN = "https://storage.googleapis.com/gtv-videos-bucket/sample/ForBiggerFun.mp4"
    const val STREAM_JOYRIDES = "https://storage.googleapis.com/gtv-videos-bucket/sample/ForBiggerJoyrides.mp4"
    const val STREAM_DRIVE = "https://storage.googleapis.com/gtv-videos-bucket/sample/SubaruOutbackOnStreetAndDirt.mp4"
    const val STREAM_HLS_MUX_BBB = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8"
    const val STREAM_HLS_APPLE_ADV = "https://devstreaming-cdn.apple.com/videos/streaming/examples/img_bipbop_adv_example_fmp4/master.m3u8"
    const val STREAM_HLS_APPLE_16X9 = "https://devstreaming-cdn.apple.com/videos/streaming/examples/bipbop_16x9/bipbop_16x9_variant.m3u8"

    // Verified live HTTP 200 Doordarshan / DD Free Dish (GSAT-15 @ 93.5° E) CloudFront HLS feeds
    const val STREAM_DD_NATIONAL_HD = "https://d3qs3d2rkhfqrt.cloudfront.net/out/v1/40492a64c1db4a1385ba1a397d357d3a/index.m3u8"
    const val STREAM_DD_NEWS_HD = "https://d3qs3d2rkhfqrt.cloudfront.net/out/v1/0811cd8c37ca4c409d5385a6cd2fa18b/index.m3u8"
    const val STREAM_DD_SPORTS = "https://d3qs3d2rkhfqrt.cloudfront.net/out/v1/b17adfe543354fdd8d189b110617cddd/index.m3u8"
    const val STREAM_DD_URDU = "https://d3qs3d2rkhfqrt.cloudfront.net/out/v1/9b91e9007e754db39a8b32c6bfc5b24a/index.m3u8"
    const val STREAM_DD_BANGLA = "https://d3qs3d2rkhfqrt.cloudfront.net/out/v1/7ff57cc9046b4c188b51a0d506f36e7f/index.m3u8"
    const val STREAM_DD_HIMACHAL = "https://d3qs3d2rkhfqrt.cloudfront.net/out/v1/afd2e335b0ba40eb9bdf1096118c6ede/index.m3u8"

    const val DD_CATEGORY = "DD Free Dish"

    val defaultCategories: List<Category> = listOf(
        Category(id = "cat_ch_dd_freedish", name = DD_CATEGORY, scope = CategoryScope.CHANNEL.name, sortOrder = 0),
        Category(id = "cat_ch_news", name = "News", scope = CategoryScope.CHANNEL.name, sortOrder = 1),
        Category(id = "cat_ch_sports", name = "Sports", scope = CategoryScope.CHANNEL.name, sortOrder = 2),
        Category(id = "cat_ch_ent", name = "Entertainment", scope = CategoryScope.CHANNEL.name, sortOrder = 3),
        Category(id = "cat_ch_music", name = "Music", scope = CategoryScope.CHANNEL.name, sortOrder = 4),
        Category(id = "cat_mv_scifi", name = "Sci-Fi", scope = CategoryScope.MOVIE.name, sortOrder = 1),
        Category(id = "cat_mv_fantasy", name = "Fantasy", scope = CategoryScope.MOVIE.name, sortOrder = 2),
        Category(id = "cat_mv_animation", name = "Animation", scope = CategoryScope.MOVIE.name, sortOrder = 3),
        Category(id = "cat_mv_action", name = "Action", scope = CategoryScope.MOVIE.name, sortOrder = 4),
        Category(id = "cat_sr_cyber", name = "Thriller", scope = CategoryScope.SERIES.name, sortOrder = 1),
        Category(id = "cat_sr_doc", name = "Documentary", scope = CategoryScope.SERIES.name, sortOrder = 2)
    )

    val ddFreeDishChannels: List<TvChannel> = listOf(
        TvChannel(
            id = "dd_national_hd",
            title = "DD National HD",
            number = 1,
            category = DD_CATEGORY,
            description = "GSAT-15 (93.5° E) • 11090 V / SR 29500 • Doordarshan Flagship Entertainment",
            streamUrl = STREAM_DD_NATIONAL_HD,
            thumbnailKey = "cosmos",
            qualityLabel = "1080p HD",
            liveNow = true
        ),
        TvChannel(
            id = "dd_news_hd",
            title = "DD News HD",
            number = 2,
            category = DD_CATEGORY,
            description = "GSAT-15 (93.5° E) • 11510 V / SR 29500 • Official 24x7 National News",
            streamUrl = STREAM_DD_NEWS_HD,
            thumbnailKey = "cyber",
            qualityLabel = "1080p HD",
            liveNow = true
        ),
        TvChannel(
            id = "dd_sports",
            title = "DD Sports",
            number = 3,
            category = DD_CATEGORY,
            description = "GSAT-15 (93.5° E) • 11090 V / SR 29500 • Free-to-Air Sports Broadcast",
            streamUrl = STREAM_DD_SPORTS,
            thumbnailKey = "sports",
            qualityLabel = "LIVE HLS",
            liveNow = true
        ),
        TvChannel(
            id = "dd_urdu",
            title = "DD Urdu",
            number = 4,
            category = DD_CATEGORY,
            description = "GSAT-15 (93.5° E) • 11550 V / SR 29500 • Culture, Literature & News",
            streamUrl = STREAM_DD_URDU,
            thumbnailKey = "ocean",
            qualityLabel = "LIVE HLS",
            liveNow = true
        ),
        TvChannel(
            id = "dd_bangla",
            title = "DD Bangla",
            number = 5,
            category = DD_CATEGORY,
            description = "GSAT-15 (93.5° E) • 11170 V / SR 29500 • Regional Entertainment & News",
            streamUrl = STREAM_DD_BANGLA,
            thumbnailKey = "cosmos",
            qualityLabel = "LIVE HLS",
            liveNow = true
        ),
        TvChannel(
            id = "dd_himachal",
            title = "DD Himachal",
            number = 6,
            category = DD_CATEGORY,
            description = "GSAT-15 (93.5° E) • 11470 V / SR 29500 • Regional Public Broadcaster",
            streamUrl = STREAM_DD_HIMACHAL,
            thumbnailKey = "ocean",
            qualityLabel = "LIVE HLS",
            liveNow = true
        )
    )

    val defaultChannels: List<TvChannel> = ddFreeDishChannels + listOf(
        TvChannel(
            id = "ch_global_news",
            title = "Horizon News 24",
            number = 101,
            category = "News",
            description = "Adaptive HLS multi-bitrate news & technical broadcast test feed.",
            streamUrl = STREAM_HLS_APPLE_ADV,
            thumbnailKey = "cyber",
            qualityLabel = "1080p HLS",
            liveNow = true
        ),
        TvChannel(
            id = "ch_metro_news",
            title = "Metro Pulse News",
            number = 102,
            category = "News",
            description = "World headlines and live adaptive 16:9 broadcast stream.",
            streamUrl = STREAM_HLS_APPLE_16X9,
            thumbnailKey = "cosmos",
            qualityLabel = "720p HLS",
            liveNow = true
        ),
        TvChannel(
            id = "ch_apex_sports",
            title = "Apex Sports HD",
            number = 201,
            category = "Sports",
            description = "High-energy motorsport & outdoor endurance highlight feed.",
            streamUrl = STREAM_DRIVE,
            thumbnailKey = "sports",
            qualityLabel = "1080p HD",
            liveNow = true
        ),
        TvChannel(
            id = "ch_arena_live",
            title = "Arena One Live",
            number = 202,
            category = "Sports",
            description = "Championship action clips and adventure sports showcases.",
            streamUrl = STREAM_BLAZES,
            thumbnailKey = "sports",
            qualityLabel = "1080p HD",
            liveNow = true
        ),
        TvChannel(
            id = "ch_prime_ent",
            title = "Prime Cinema TV",
            number = 301,
            category = "Entertainment",
            description = "Continuous animated open-movie broadcast via Mux adaptive HLS.",
            streamUrl = STREAM_HLS_MUX_BBB,
            thumbnailKey = "cosmos",
            qualityLabel = "1080p HLS",
            liveNow = true
        ),
        TvChannel(
            id = "ch_vista_ent",
            title = "Vista Escape TV",
            number = 302,
            category = "Entertainment",
            description = "Travel, lifestyle, and cinematic entertainment shorts.",
            streamUrl = STREAM_ESCAPES,
            thumbnailKey = "ocean",
            qualityLabel = "1080p HD",
            liveNow = true
        ),
        TvChannel(
            id = "ch_neon_music",
            title = "Neon Beats TV",
            number = 401,
            category = "Music",
            description = "Electronic visuals, vibrant studio sessions, and live grooves.",
            streamUrl = STREAM_FUN,
            thumbnailKey = "cyber",
            qualityLabel = "1080p HD",
            liveNow = true
        ),
        TvChannel(
            id = "ch_vibe_music",
            title = "Pulse Rhythm HD",
            number = 402,
            category = "Music",
            description = "Non-stop drive-time visualizers and soundtrack showcases.",
            streamUrl = STREAM_JOYRIDES,
            thumbnailKey = "ocean",
            qualityLabel = "1080p HD",
            liveNow = true
        )
    )

    val defaultMovies: List<Movie> = listOf(
        Movie(
            id = "mv_tears_of_steel",
            title = "Tears of Steel",
            description = "In a futuristic Amsterdam, a group of warriors and scientists gather at the Oude Kerk to stage a daring experiment that could save humanity from rogue machines. Licensed under Blender Foundation CC-BY 3.0.",
            genre = "Sci-Fi",
            releaseYear = 2012,
            durationMinutes = 12,
            rating = "PG-13",
            qualityLabel = "4K UHD",
            streamUrl = STREAM_TEARS_OF_STEEL,
            thumbnailKey = "cosmos",
            featured = true,
            trending = true
        ),
        Movie(
            id = "mv_sintel",
            title = "Sintel",
            description = "A lone wanderer crosses perilous deserts and snow-swept peaks in search of a lost dragon companion she once befriended. An acclaimed open-source fantasy short by Blender Foundation.",
            genre = "Fantasy",
            releaseYear = 2010,
            durationMinutes = 15,
            rating = "PG-13",
            qualityLabel = "1080p HD",
            streamUrl = STREAM_SINTEL,
            thumbnailKey = "cyber",
            featured = true,
            trending = true
        ),
        Movie(
            id = "mv_big_buck_bunny",
            title = "Big Buck Bunny",
            description = "When three mischievous forest critters disrupt a peaceful morning, a giant kind-hearted bunny sets an unforgettable plan into motion. Adaptive HLS multi-bitrate edition.",
            genre = "Animation",
            releaseYear = 2008,
            durationMinutes = 10,
            rating = "G",
            qualityLabel = "1080p HLS",
            streamUrl = STREAM_HLS_MUX_BBB,
            thumbnailKey = "ocean",
            featured = false,
            trending = true
        ),
        Movie(
            id = "mv_elephants_dream",
            title = "Elephants Dream",
            description = "Two companions journey inside a surreal colossal clockwork machine where imagination and reality blur at every corridor. Blender Foundation's pioneering open movie.",
            genre = "Sci-Fi",
            releaseYear = 2006,
            durationMinutes = 11,
            rating = "PG",
            qualityLabel = "1080p HD",
            streamUrl = STREAM_ELEPHANTS_DREAM,
            thumbnailKey = "cyber",
            featured = false,
            trending = true
        ),
        Movie(
            id = "mv_overland_rally",
            title = "Overland Horizons",
            description = "High-speed cameras capture rugged backcountry trails, coastal highways, and dramatic twilight endurance runs across open terrain.",
            genre = "Action",
            releaseYear = 2023,
            durationMinutes = 10,
            rating = "PG",
            qualityLabel = "1080p HD",
            streamUrl = STREAM_DRIVE,
            thumbnailKey = "sports",
            featured = false,
            trending = false
        ),
        Movie(
            id = "mv_wild_escapes",
            title = "Midnight Escapes",
            description = "An atmospheric visual anthology following explorers chasing distant horizons and luminous skies from dusk until dawn.",
            genre = "Action",
            releaseYear = 2024,
            durationMinutes = 3,
            rating = "PG",
            qualityLabel = "1080p HD",
            streamUrl = STREAM_ESCAPES,
            thumbnailKey = "cosmos",
            featured = false,
            trending = true
        )
    )

    val defaultSeries: List<WebSeries> = listOf(
        WebSeries(
            id = "sr_open_cinema",
            title = "Chronicles of Open Cinema",
            description = "A curated anthology exploring visionary animated & sci-fi short films released under open Creative Commons licenses by global studios.",
            genre = "Thriller",
            releaseYear = 2025,
            rating = "TV-14",
            thumbnailKey = "cyber",
            seasonsCount = 2,
            popular = true
        ),
        WebSeries(
            id = "sr_deep_horizon",
            title = "Deep Horizon Expeditions",
            description = "Breathtaking visual chapters blending oceanic wonders, adaptive broadcast showcases, and high-octane adventures.",
            genre = "Documentary",
            releaseYear = 2024,
            rating = "TV-PG",
            thumbnailKey = "ocean",
            seasonsCount = 2,
            popular = true
        ),
        WebSeries(
            id = "sr_arena_nights",
            title = "Arena Nights",
            description = "Inside the world of speed, endurance, and electric night-time spectacles filmed in crisp high definition.",
            genre = "Documentary",
            releaseYear = 2025,
            rating = "TV-PG",
            thumbnailKey = "sports",
            seasonsCount = 1,
            popular = true
        )
    )

    val defaultEpisodes: Map<String, List<Episode>> = mapOf(
        "sr_open_cinema" to listOf(
            Episode(
                id = "ep_oc_s1e1",
                seriesId = "sr_open_cinema",
                seasonNumber = 1,
                episodeNumber = 1,
                title = "The Bridge to Tomorrow",
                description = "Humanity makes its final stand beneath neon-lit Amsterdam skies.",
                durationMinutes = 12,
                streamUrl = STREAM_TEARS_OF_STEEL,
                thumbnailKey = "cosmos"
            ),
            Episode(
                id = "ep_oc_s1e2",
                seriesId = "sr_open_cinema",
                seasonNumber = 1,
                episodeNumber = 2,
                title = "Ashes & Wings",
                description = "A young seeker ventures beyond the glass mountains in search of Scales.",
                durationMinutes = 15,
                streamUrl = STREAM_SINTEL,
                thumbnailKey = "cyber"
            ),
            Episode(
                id = "ep_oc_s2e1",
                seriesId = "sr_open_cinema",
                seasonNumber = 2,
                episodeNumber = 1,
                title = "Inside the Machine",
                description = "Proog guides Emo through shifting corridors of infinite machinery.",
                durationMinutes = 11,
                streamUrl = STREAM_ELEPHANTS_DREAM,
                thumbnailKey = "cyber"
            ),
            Episode(
                id = "ep_oc_s2e2",
                seriesId = "sr_open_cinema",
                seasonNumber = 2,
                episodeNumber = 2,
                title = "Meadow Reclaimed",
                description = "An unlikely hero restores peace to a sunlit forest glade.",
                durationMinutes = 10,
                streamUrl = STREAM_BIG_BUCK_BUNNY,
                thumbnailKey = "ocean"
            )
        ),
        "sr_deep_horizon" to listOf(
            Episode(
                id = "ep_dh_s1e1",
                seriesId = "sr_deep_horizon",
                seasonNumber = 1,
                episodeNumber = 1,
                title = "Bioluminescence & Signal",
                description = "Adaptive multi-track stream demonstrating studio-grade clarity and captions.",
                durationMinutes = 10,
                streamUrl = STREAM_HLS_APPLE_ADV,
                thumbnailKey = "ocean"
            ),
            Episode(
                id = "ep_dh_s1e2",
                seriesId = "sr_deep_horizon",
                seasonNumber = 1,
                episodeNumber = 2,
                title = "Blaze of Dawn",
                description = "Vivid light studies filmed on high-dynamic-range cinema sensors.",
                durationMinutes = 2,
                streamUrl = STREAM_BLAZES,
                thumbnailKey = "cosmos"
            ),
            Episode(
                id = "ep_dh_s2e1",
                seriesId = "sr_deep_horizon",
                seasonNumber = 2,
                episodeNumber = 1,
                title = "Beyond the Ridge",
                description = "Chasing golden hour across remote highland routes.",
                durationMinutes = 2,
                streamUrl = STREAM_ESCAPES,
                thumbnailKey = "sports"
            )
        ),
        "sr_arena_nights" to listOf(
            Episode(
                id = "ep_an_s1e1",
                seriesId = "sr_arena_nights",
                seasonNumber = 1,
                episodeNumber = 1,
                title = "Street & Dirt",
                description = "All-terrain agility pushed to the edge in dusk conditions.",
                durationMinutes = 10,
                streamUrl = STREAM_DRIVE,
                thumbnailKey = "sports"
            ),
            Episode(
                id = "ep_an_s1e2",
                seriesId = "sr_arena_nights",
                seasonNumber = 1,
                episodeNumber = 2,
                title = "Joyride Pulse",
                description = "High-tempo motion studies across coastal tunnels.",
                durationMinutes = 2,
                streamUrl = STREAM_JOYRIDES,
                thumbnailKey = "cyber"
            ),
            Episode(
                id = "ep_an_s1e3",
                seriesId = "sr_arena_nights",
                seasonNumber = 1,
                episodeNumber = 3,
                title = "Afterparty Vibes",
                description = "Crowd energy and rhythmic spotlight choreography.",
                durationMinutes = 2,
                streamUrl = STREAM_FUN,
                thumbnailKey = "sports"
            )
        )
    )

    val defaultBanners: List<Banner> = listOf(
        Banner(
            id = "bn_dd_freedish",
            title = "DD National HD • Live",
            subtitle = "DD Free Dish • GSAT-15 (93.5° E) • Free-to-Air HLS",
            badge = "GSAT-15 • 93.5° E",
            contentType = ContentType.CHANNEL.name,
            contentId = "dd_national_hd",
            streamUrl = STREAM_DD_NATIONAL_HD,
            thumbnailKey = "cosmos",
            priority = 0,
            active = true
        ),
        Banner(
            id = "bn_cosmos_tos",
            title = "Tears of Steel",
            subtitle = "Sci-Fi • 2012 • 4K UHD Open Cinema Feature",
            badge = "FEATURED PREMIERE",
            contentType = ContentType.MOVIE.name,
            contentId = "mv_tears_of_steel",
            streamUrl = STREAM_TEARS_OF_STEEL,
            thumbnailKey = "cosmos",
            priority = 1,
            active = true
        ),
        Banner(
            id = "bn_cyber_series",
            title = "Chronicles of Open Cinema",
            subtitle = "2 Seasons • CC-BY Sci-Fi & Fantasy Anthology",
            badge = "TRENDING SERIES",
            contentType = ContentType.SERIES.name,
            contentId = "sr_open_cinema",
            streamUrl = STREAM_SINTEL,
            thumbnailKey = "cyber",
            priority = 2,
            active = true
        ),
        Banner(
            id = "bn_live_sports",
            title = "Apex Sports HD",
            subtitle = "Channel 201 • Live Adaptive Streaming 24/7",
            badge = "LIVE NOW",
            contentType = ContentType.CHANNEL.name,
            contentId = "ch_apex_sports",
            streamUrl = STREAM_DRIVE,
            thumbnailKey = "sports",
            priority = 3,
            active = true
        ),
        Banner(
            id = "bn_ocean_bbb",
            title = "Big Buck Bunny HLS",
            subtitle = "Multi-Bitrate Adaptive Stream • Family Animation",
            badge = "1080P HLS",
            contentType = ContentType.MOVIE.name,
            contentId = "mv_big_buck_bunny",
            streamUrl = STREAM_HLS_MUX_BBB,
            thumbnailKey = "ocean",
            priority = 4,
            active = true
        )
    )
}
