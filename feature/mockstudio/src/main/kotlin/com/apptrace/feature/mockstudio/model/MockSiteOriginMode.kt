package com.apptrace.feature.mockstudio.model

import kotlinx.serialization.Serializable

/** How a mock website is created and served inside Mock Website Studio. */
@Serializable
enum class MockSiteSourceType {
    VISUAL_BUILDER,
    ZIP_IMPORT,
    URL_IMPORT,
}

/** Local origin strategy used when previewing a mock website inside WebView. */
@Serializable
enum class MockSiteOriginMode {
    VIRTUAL_HTTPS_ASSET_LOADER,
    DATA_HTML_FALLBACK,
}
