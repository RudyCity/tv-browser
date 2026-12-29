package io.rudycity.tvbrowser.compose

/** Progressive disclosure protects address width and short landscape viewports. */
internal data class ChromeHeaderLayout(
    val compact: Boolean,
    val showForward: Boolean,
    val showReload: Boolean,
    val showHome: Boolean,
    val showTabStrip: Boolean
) {
    companion object {
        fun forViewport(widthDp: Int, heightDp: Int): ChromeHeaderLayout =
            ChromeHeaderLayout(
                compact = widthDp < 420,
                showForward = widthDp >= 420,
                showReload = widthDp >= 600,
                showHome = widthDp >= 720,
                showTabStrip = widthDp >= 600 && heightDp >= 420
            )
    }
}
