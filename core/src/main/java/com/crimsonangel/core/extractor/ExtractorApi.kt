package com.crimsonangel.core.extractor

import com.crimsonangel.core.model.StreamSource

interface ExtractorApi {
    val name: String
    val mainUrl: String
    val requiresReferer: Boolean get() = true

    fun isHostFor(url: String): Boolean

    suspend fun extract(
        embedUrl: String,
        referer: String? = null,
        headers: Map<String, String> = emptyMap()
    ): List<StreamSource>
}
