package io.github.aedev.flow.ui

import androidx.compose.ui.graphics.TransformOrigin

object ShortsOpenOrigin {
    @Volatile
    var tabOrigin: TransformOrigin = TransformOrigin(0.30f, 0.94f)
        private set

    @Volatile
    var cardOrigin: TransformOrigin = TransformOrigin(0.5f, 0.5f)
        private set

    @Volatile
    var lastTappedShortId: String? = null
        private set

    @Volatile
    var lastTappedThumbnailUrl: String? = null
        private set

    fun setTabBounds(left: Int, top: Int, right: Int, bottom: Int, viewWidth: Int, viewHeight: Int) {
        if (viewWidth <= 0 || viewHeight <= 0) return
        val px = ((left + right) * 0.5f / viewWidth).coerceIn(0.08f, 0.92f)
        val py = ((top + bottom) * 0.5f / viewHeight).coerceIn(0.08f, 0.96f)
        tabOrigin = TransformOrigin(px, py)
    }

    fun setCardBounds(left: Int, top: Int, right: Int, bottom: Int, viewWidth: Int, viewHeight: Int) {
        if (viewWidth <= 0 || viewHeight <= 0) return
        val px = ((left + right) * 0.5f / viewWidth).coerceIn(0.08f, 0.92f)
        val py = ((top + bottom) * 0.5f / viewHeight).coerceIn(0.08f, 0.92f)
        cardOrigin = TransformOrigin(px, py)
    }

    fun setLastTappedShort(videoId: String, thumbnailUrl: String) {
        lastTappedShortId = videoId
        lastTappedThumbnailUrl = thumbnailUrl
    }
}
