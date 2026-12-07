package com.shanto.protube.data.remote

import com.shanto.protube.data.model.ChannelDetails
import com.shanto.protube.data.model.HomeCategory
import com.shanto.protube.data.model.PagedVideos
import com.shanto.protube.data.model.StreamQualityOption
import com.shanto.protube.data.model.VideoDetails
import com.shanto.protube.data.model.VideoItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.Image
import org.schabi.newpipe.extractor.InfoItem
import org.schabi.newpipe.extractor.Page
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.channel.ChannelInfo
import org.schabi.newpipe.extractor.channel.tabs.ChannelTabInfo
import org.schabi.newpipe.extractor.kiosk.KioskInfo
import org.schabi.newpipe.extractor.linkhandler.ListLinkHandler
import org.schabi.newpipe.extractor.linkhandler.SearchQueryHandler
import org.schabi.newpipe.extractor.search.SearchInfo
import org.schabi.newpipe.extractor.stream.AudioStream
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import org.schabi.newpipe.extractor.stream.StreamType
import org.schabi.newpipe.extractor.stream.VideoStream

class YouTubeRepository {

    private val youtubeService = ServiceList.YouTube
    private var lastTrendingUrl: String? = null
    private var lastTrendingSearchHandler: SearchQueryHandler? = null
    private var lastSearchHandler: SearchQueryHandler? = null
    private var lastShortsHandler: SearchQueryHandler? = null
    private val channelTabHandlers = mutableMapOf<String, ListLinkHandler>()

    suspend fun getHomeFeed(category: HomeCategory, page: Page? = null): Result<PagedVideos> =
        withContext(Dispatchers.IO) {
            runCatching {
                when (category) {
                    HomeCategory.ALL -> fetchTrendingAll(page)
                    HomeCategory.MUSIC -> fetchCategorySearch("trending music official video", page)
                    HomeCategory.GAMING -> fetchCategorySearch("trending gaming gameplay", page)
                    HomeCategory.NEWS -> fetchCategorySearch("latest breaking news today", page)
                    HomeCategory.SPORTS -> fetchCategorySearch("sports highlights today", page)
                    HomeCategory.MOVIES -> fetchCategorySearch("new movie trailers 2026", page)
                }
            }
        }

    private fun fetchTrendingAll(page: Page?): PagedVideos {
        return try {
            if (page == null) {
                lastTrendingSearchHandler = null
                val kioskExtractor = youtubeService.kioskList.defaultKioskExtractor
                val kioskUrl = kioskExtractor.url
                lastTrendingUrl = kioskUrl
                val kioskInfo = KioskInfo.getInfo(youtubeService, kioskUrl)
                val items = kioskInfo.relatedItems.mapNotNull { it.toVideoItem() }
                if (items.isNotEmpty()) {
                    PagedVideos(items = items, nextPage = kioskInfo.nextPage)
                } else {
                    fetchCategorySearch("trending videos today", null)
                }
            } else {
                val url = lastTrendingUrl
                if (lastTrendingSearchHandler == null && url != null) {
                    val more = KioskInfo.getMoreItems(youtubeService, url, page)
                    PagedVideos(
                        items = more.items.mapNotNull { it.toVideoItem() },
                        nextPage = more.nextPage,
                    )
                } else {
                    fetchCategorySearch("trending videos today", page)
                }
            }
        } catch (_: Exception) {
            fetchCategorySearch("trending videos today", page)
        }
    }

    private fun fetchCategorySearch(query: String, page: Page?): PagedVideos {
        val searchHandler = youtubeService.searchQHFactory.fromQuery(query)
        lastTrendingSearchHandler = searchHandler
        return if (page == null) {
            val info = SearchInfo.getInfo(youtubeService, searchHandler)
            PagedVideos(
                items = info.relatedItems.mapNotNull { it.toVideoItem() },
                nextPage = info.nextPage,
            )
        } else {
            val more = SearchInfo.getMoreItems(youtubeService, searchHandler, page)
            PagedVideos(
                items = more.items.mapNotNull { it.toVideoItem() },
                nextPage = more.nextPage,
            )
        }
    }

    suspend fun getShortsFeed(page: Page? = null): Result<PagedVideos> =
        withContext(Dispatchers.IO) {
            runCatching {
                val query = "trending shorts viral #shorts"
                val searchHandler = youtubeService.searchQHFactory.fromQuery(query)
                val (rawItems, nextPage) = if (page == null) {
                    lastShortsHandler = searchHandler
                    val info = SearchInfo.getInfo(youtubeService, searchHandler)
                    info.relatedItems to info.nextPage
                } else {
                    val handler = lastShortsHandler ?: searchHandler
                    val more = SearchInfo.getMoreItems(youtubeService, handler, page)
                    more.items to more.nextPage
                }
                val videos = rawItems.mapNotNull { it.toVideoItem() }
                    .filter { it.isShort || (it.durationSeconds in 1L..90L) }
                    .ifEmpty { rawItems.mapNotNull { it.toVideoItem() } }
                PagedVideos(items = videos, nextPage = nextPage)
            }
        }

    suspend fun search(query: String, page: Page? = null): Result<PagedVideos> =
        withContext(Dispatchers.IO) {
            runCatching {
                val trimmed = query.trim()
                if (trimmed.isEmpty()) return@runCatching PagedVideos(emptyList(), null)
                val searchHandler = youtubeService.searchQHFactory.fromQuery(trimmed)
                if (page == null) {
                    lastSearchHandler = searchHandler
                    val info = SearchInfo.getInfo(youtubeService, searchHandler)
                    PagedVideos(
                        items = info.relatedItems.mapNotNull { it.toVideoItem() },
                        nextPage = info.nextPage,
                    )
                } else {
                    val handler = lastSearchHandler ?: searchHandler
                    val more = SearchInfo.getMoreItems(youtubeService, handler, page)
                    PagedVideos(
                        items = more.items.mapNotNull { it.toVideoItem() },
                        nextPage = more.nextPage,
                    )
                }
            }
        }

    suspend fun getSuggestions(query: String): List<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val trimmed = query.trim()
                if (trimmed.length < 2) return@runCatching emptyList()
                youtubeService.suggestionExtractor.suggestionList(trimmed)
            }.getOrDefault(emptyList())
        }

    suspend fun getVideoDetails(videoUrl: String): Result<VideoDetails> =
        withContext(Dispatchers.IO) {
            runCatching {
                val info = StreamInfo.getInfo(youtubeService, videoUrl)
                val bestAudio = selectBestAudioStream(info.audioStreams)
                val bestAudioUrl = bestAudio?.content

                val qualities = buildQualityOptions(
                    muxedStreams = info.videoStreams,
                    videoOnlyStreams = info.videoOnlyStreams,
                    bestAudio = bestAudio,
                )

                val thumbUrl = bestImageUrl(info.thumbnails).ifBlank {
                    "https://i.ytimg.com/vi/${info.id}/hqdefault.jpg"
                }

                val videoItem = VideoItem(
                    id = info.id,
                    url = info.url,
                    title = info.name.orEmpty(),
                    channelName = info.uploaderName.orEmpty(),
                    channelUrl = info.uploaderUrl.orEmpty(),
                    channelAvatarUrl = bestImageUrl(info.uploaderAvatars).ifBlank { null },
                    thumbnailUrl = thumbUrl,
                    durationSeconds = info.duration,
                    viewCount = info.viewCount,
                    uploadDateText = info.textualUploadDate.orEmpty(),
                    isShort = info.url.contains("/shorts/"),
                    isLive = info.streamType == StreamType.LIVE_STREAM || info.streamType == StreamType.AUDIO_LIVE_STREAM,
                )

                VideoDetails(
                    video = videoItem,
                    description = info.description?.content.orEmpty(),
                    likeCount = info.likeCount,
                    subscriberCount = info.uploaderSubscriberCount,
                    channelAvatarUrl = bestImageUrl(info.uploaderAvatars).ifBlank { null },
                    qualities = qualities,
                    audioStreamUrl = bestAudioUrl,
                    relatedVideos = info.relatedItems.mapNotNull { it.toVideoItem() },
                )
            }
        }

    suspend fun getChannelDetails(channelUrl: String, page: Page? = null): Result<ChannelDetails> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (page == null) {
                    val channelInfo = ChannelInfo.getInfo(youtubeService, channelUrl)
                    val videosTabHandler = channelInfo.tabs.firstOrNull()
                    var videos = emptyList<VideoItem>()
                    var nextPage: Page? = null
                    if (videosTabHandler != null) {
                        channelTabHandlers[channelUrl] = videosTabHandler
                        val tabInfo = ChannelTabInfo.getInfo(youtubeService, videosTabHandler)
                        videos = tabInfo.relatedItems.mapNotNull { it.toVideoItem() }
                        nextPage = tabInfo.nextPage
                    }
                    ChannelDetails(
                        name = channelInfo.name.orEmpty(),
                        url = channelInfo.url.orEmpty(),
                        avatarUrl = bestImageUrl(channelInfo.avatars).ifBlank { null },
                        bannerUrl = bestImageUrl(channelInfo.banners).ifBlank { null },
                        subscriberCount = channelInfo.subscriberCount,
                        description = channelInfo.description.orEmpty(),
                        videos = videos,
                        nextPage = nextPage,
                    )
                } else {
                    val handler = channelTabHandlers[channelUrl]
                        ?: throw IllegalStateException("Channel tab handler missing")
                    val more = ChannelTabInfo.getMoreItems(youtubeService, handler, page)
                    ChannelDetails(
                        name = "",
                        url = channelUrl,
                        avatarUrl = null,
                        bannerUrl = null,
                        subscriberCount = -1L,
                        description = "",
                        videos = more.items.mapNotNull { it.toVideoItem() },
                        nextPage = more.nextPage,
                    )
                }
            }
        }

    suspend fun getChannelLatestVideos(channelUrl: String): List<VideoItem> =
        withContext(Dispatchers.IO) {
            runCatching {
                val channelInfo = ChannelInfo.getInfo(youtubeService, channelUrl)
                val tabHandler = channelInfo.tabs.firstOrNull() ?: return@runCatching emptyList()
                val tabInfo = ChannelTabInfo.getInfo(youtubeService, tabHandler)
                val avatar = bestImageUrl(channelInfo.avatars).ifBlank { null }
                tabInfo.relatedItems.mapNotNull { item ->
                    item.toVideoItem()?.copy(channelAvatarUrl = avatar)
                }.take(8)
            }.getOrDefault(emptyList())
        }

    private fun selectBestAudioStream(audioStreams: List<AudioStream>): AudioStream? {
        return audioStreams
            .filter { !it.content.isNullOrBlank() }
            .sortedWith(
                compareByDescending<AudioStream> {
                    it.format?.suffix.equals("m4a", ignoreCase = true)
                }.thenByDescending { it.averageBitrate }
            )
            .firstOrNull()
    }

    private fun buildQualityOptions(
        muxedStreams: List<VideoStream>,
        videoOnlyStreams: List<VideoStream>,
        bestAudio: AudioStream?,
    ): List<StreamQualityOption> {
        val optionsByHeight = linkedMapOf<Int, StreamQualityOption>()
        val targetHeights = listOf(1080, 720, 480, 360)

        // Prefer video-only + audio for 1080p/480p and muxed for 720p/360p if available
        val validMuxed = muxedStreams.filter { !it.content.isNullOrBlank() }
        val validVideoOnly = videoOnlyStreams.filter { !it.content.isNullOrBlank() }

        for (target in targetHeights) {
            val muxedMatch = validMuxed.firstOrNull { parseResolutionHeight(it.resolution) == target }
            if (muxedMatch != null) {
                optionsByHeight[target] = StreamQualityOption(
                    id = "${target}p",
                    label = "${target}p",
                    height = target,
                    videoUrl = muxedMatch.content,
                    audioUrl = null,
                    isVideoOnly = false,
                    isAudioOnly = false,
                    formatSuffix = muxedMatch.format?.suffix ?: "mp4",
                )
            } else if (bestAudio != null) {
                val adaptiveMatch = validVideoOnly
                    .filter { parseResolutionHeight(it.resolution) == target }
                    .sortedByDescending { it.format?.suffix.equals("mp4", ignoreCase = true) }
                    .firstOrNull()
                if (adaptiveMatch != null) {
                    optionsByHeight[target] = StreamQualityOption(
                        id = "${target}p",
                        label = "${target}p",
                        height = target,
                        videoUrl = adaptiveMatch.content,
                        audioUrl = bestAudio.content,
                        isVideoOnly = true,
                        isAudioOnly = false,
                        formatSuffix = adaptiveMatch.format?.suffix ?: "mp4",
                    )
                }
            }
        }

        // Fallback if none of the standard heights matched exactly
        if (optionsByHeight.isEmpty()) {
            validMuxed.firstOrNull()?.let { s ->
                val h = parseResolutionHeight(s.resolution).coerceAtLeast(360)
                optionsByHeight[h] = StreamQualityOption(
                    id = s.resolution.ifBlank { "${h}p" },
                    label = s.resolution.ifBlank { "${h}p" },
                    height = h,
                    videoUrl = s.content,
                    audioUrl = null,
                    isVideoOnly = false,
                    isAudioOnly = false,
                    formatSuffix = s.format?.suffix ?: "mp4",
                )
            }
        }

        val result = optionsByHeight.values.sortedByDescending { it.height }.toMutableList()

        if (bestAudio != null) {
            result.add(
                StreamQualityOption(
                    id = "audio_only",
                    label = "Audio Only",
                    height = 0,
                    videoUrl = null,
                    audioUrl = bestAudio.content,
                    isVideoOnly = false,
                    isAudioOnly = true,
                    formatSuffix = bestAudio.format?.suffix ?: "m4a",
                )
            )
        }

        return result
    }

    private fun parseResolutionHeight(resolution: String?): Int {
        if (resolution.isNullOrBlank()) return 0
        val digits = resolution.takeWhile { it.isDigit() }
        return digits.toIntOrNull() ?: 0
    }

    private fun InfoItem.toVideoItem(): VideoItem? {
        if (this !is StreamInfoItem) return null
        val url = this.url ?: return null
        val thumb = bestImageUrl(this.thumbnails).ifBlank {
            val vid = extractVideoId(url)
            if (vid.isNotBlank()) "https://i.ytimg.com/vi/$vid/hqdefault.jpg" else ""
        }
        return VideoItem(
            id = extractVideoId(url),
            url = url,
            title = this.name.orEmpty(),
            channelName = this.uploaderName.orEmpty(),
            channelUrl = this.uploaderUrl.orEmpty(),
            channelAvatarUrl = bestImageUrl(this.uploaderAvatars).ifBlank { null },
            thumbnailUrl = thumb,
            durationSeconds = this.duration,
            viewCount = this.viewCount,
            uploadDateText = this.textualUploadDate.orEmpty(),
            isShort = this.isShortFormContent || url.contains("/shorts/"),
            isLive = this.streamType == StreamType.LIVE_STREAM || this.streamType == StreamType.AUDIO_LIVE_STREAM,
        )
    }

    private fun bestImageUrl(images: List<Image>?): String {
        if (images.isNullOrEmpty()) return ""
        return images.maxByOrNull { it.height * it.width }?.url ?: images.last().url
    }

    private fun extractVideoId(url: String): String {
        val watchIndex = url.indexOf("v=")
        if (watchIndex != -1) {
            return url.substring(watchIndex + 2).takeWhile { it != '&' && it != '#' }
        }
        if (url.contains("/shorts/")) {
            return url.substringAfter("/shorts/").takeWhile { it != '?' && it != '/' }
        }
        return url.substringAfterLast('/').takeWhile { it != '?' }
    }
}
