package app.wikitoons.data

import app.wikitoons.core.model.Chapter
import app.wikitoons.core.model.ContentRating
import app.wikitoons.core.model.ExternalId
import app.wikitoons.core.model.MetadataSource
import app.wikitoons.core.model.Score
import app.wikitoons.core.model.Series
import app.wikitoons.core.model.SeriesKind
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant

internal fun Series.toJson(): JSONObject = JSONObject()
    .put("id", id)
    .put("title", title)
    .put("alternativeTitles", alternativeTitles.toJsonArray())
    .put("synopsis", synopsis)
    .put("coverUrl", coverUrl)
    .put("coverFallbackUrl", coverFallbackUrl)
    .put("coverLocked", coverLocked)
    .put("kind", kind.name)
    .put("contentRating", contentRating.name)
    .put("genres", genres.toJsonArray())
    .put("authors", authors.toJsonArray())
    .put("artists", artists.toJsonArray())
    .put("status", status)
    .put("year", year)
    .put("externalIds", JSONArray().also { ids ->
        externalIds.forEach { ids.put(JSONObject().put("namespace", it.namespace).put("value", it.value)) }
    })
    .put("score", score?.let {
        JSONObject().put("source", it.source.name).put("value", it.value.toDouble()).put("maximum", it.maximum)
    })
    .put("popularity", popularity)
    .put("rank", rank)

internal fun JSONObject.toSeries(): Series = Series(
    id = getString("id"),
    title = getString("title"),
    alternativeTitles = optJSONArray("alternativeTitles").toStringSet(),
    synopsis = stringOrNull("synopsis"),
    coverUrl = stringOrNull("coverUrl"),
    coverFallbackUrl = stringOrNull("coverFallbackUrl"),
    coverLocked = optBoolean("coverLocked"),
    kind = optString("kind", SeriesKind.UNKNOWN.name).toEnum(SeriesKind.UNKNOWN),
    contentRating = optString("contentRating", ContentRating.GENERAL.name).toEnum(ContentRating.GENERAL),
    genres = optJSONArray("genres").toStringSet(),
    authors = optJSONArray("authors").toStringSet(),
    artists = optJSONArray("artists").toStringSet(),
    status = stringOrNull("status"),
    year = if (has("year") && !isNull("year")) optInt("year") else null,
    externalIds = (optJSONArray("externalIds") ?: JSONArray()).toList {
        ExternalId(it.getString("namespace"), it.getString("value"))
    }.toSet(),
    score = optJSONObject("score")?.let {
        Score(MetadataSource.valueOf(it.getString("source")), it.getDouble("value").toFloat(), it.getInt("maximum"))
    },
    popularity = if (has("popularity") && !isNull("popularity")) optLong("popularity") else null,
    rank = if (has("rank") && !isNull("rank")) optInt("rank") else null,
)

internal fun Chapter.toJson(): JSONObject = JSONObject()
    .put("id", id)
    .put("title", title)
    .put("number", number?.toPlainString())
    .put("volume", volume)
    .put("publishedAt", publishedAt?.toEpochMilli())
    .put("url", url)
    .put("providerId", providerId)

internal fun JSONObject.toChapter(): Chapter = Chapter(
    id = getString("id"),
    title = getString("title"),
    number = stringOrNull("number")?.toBigDecimalOrNull(),
    volume = if (has("volume") && !isNull("volume")) optInt("volume") else null,
    publishedAt = if (has("publishedAt") && !isNull("publishedAt")) Instant.ofEpochMilli(getLong("publishedAt")) else null,
    url = getString("url"),
    providerId = stringOrNull("providerId"),
)

internal fun JSONObject.stringOrNull(name: String): String? = if (has(name) && !isNull(name)) getString(name) else null

internal inline fun <reified T : Enum<T>> String.toEnum(default: T): T =
    enumValues<T>().firstOrNull { it.name == this } ?: default

internal fun Set<String>.toJsonArray(): JSONArray = JSONArray().also { array -> forEach { array.put(it) } }

internal fun JSONArray?.toStringSet(): Set<String> {
    if (this == null) return emptySet()
    return buildSet { for (index in 0 until length()) add(getString(index)) }
}

internal inline fun <T> JSONArray.toList(convert: (JSONObject) -> T): List<T> = buildList {
    for (index in 0 until length()) add(convert(getJSONObject(index)))
}
