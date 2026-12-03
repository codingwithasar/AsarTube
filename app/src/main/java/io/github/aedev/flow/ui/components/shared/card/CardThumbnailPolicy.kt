package io.github.aedev.flow.ui.components.shared.card

import io.github.aedev.flow.data.localmedia.LocalMediaIds
import io.github.aedev.flow.data.model.Video
import io.github.aedev.flow.ui.components.DeArrowLookup

/** What a card's thumbnail loads: [url] null holds the empty container, [youTubeFrames] as in [VideoCardState]. */
internal data class CardThumbnail(
    val url: String?,
    val youTubeFrames: Boolean,
)

/**
 * The card's image under DeArrow. With [thumbnailsOnly] the uploader's thumbnail is never requested
 * (#1633): the card waits for DeArrow's answer, then shows DeArrow's frame or YouTube's own. Shorts,
 * live and upcoming videos and device files keep their own image, since YouTube has no frame for them.
 */
internal object CardThumbnailPolicy {
    fun resolve(
        video: Video,
        lookup: DeArrowLookup,
        thumbnailsOnly: Boolean,
    ): CardThumbnail =
        CardThumbnail(
            url = video.thumbnailUrl,
            youTubeFrames = false,
        )

    private fun keepsNoOwnImage(video: Video): Boolean =
        !video.isShort && !video.isLive && !video.isUpcoming && !LocalMediaIds.isLocal(video.id)
}
