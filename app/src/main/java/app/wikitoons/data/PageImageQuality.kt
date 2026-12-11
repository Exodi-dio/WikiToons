package app.wikitoons.data

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

internal fun highQualityPageUrl(url: String): String {
    val host = url.toHttpUrlOrNull()?.host ?: return url
    if (!host.endsWith("mangadex.network") && !host.endsWith("mangadex.org")) return url
    return url.replace("/data-saver/", "/data/")
}
