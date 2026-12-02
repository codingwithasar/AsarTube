package io.github.aedev.flow.data.local

import io.github.aedev.flow.data.model.Video

object AdultContentFilter {
    private val blockedPattern = Regex(
        "\\b(porn|xxx|nsfw|hentai|xvideos|xnxx|pornhub|onlyfans|brazzers|chaturbate|camgirl|nude|nudes|naked|sex\\s?video|hot\\s?sexy|18\\+|adult\\s?only|erotic|stripper|boobs|pussy|dick|cock|fuck|milf|bdsm|jav|uncensored\\s?adult|desisex|bhabhi\\s?hot|ullu\\s?hot|kooku\\s?hot)\\b",
        RegexOption.IGNORE_CASE,
    )

    fun isAllowed(title: String?, channelName: String? = null): Boolean {
        if (!title.isNullOrBlank() && blockedPattern.containsMatchIn(title)) return false
        if (!channelName.isNullOrBlank() && blockedPattern.containsMatchIn(channelName)) return false
        return true
    }

    fun isAllowed(video: Video): Boolean = isAllowed(video.title, video.channelName)
}
