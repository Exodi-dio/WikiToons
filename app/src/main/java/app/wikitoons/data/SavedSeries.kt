package app.wikitoons.data

import app.wikitoons.core.metadata.CatalogDeduplicator
import app.wikitoons.core.model.Series

internal object SavedSeries {
    fun toggle(saved: List<Series>, series: Series): Pair<List<Series>, Boolean> {
        if (saved.any { CatalogDeduplicator.areSameWork(it, series) }) {
            return saved.filterNot { CatalogDeduplicator.areSameWork(it, series) } to false
        }
        return listOf(series) + saved to true
    }

    fun update(saved: List<Series>, series: Series): List<Series> {
        val updated = saved.map { existing ->
            if (CatalogDeduplicator.areSameWork(existing, series)) {
                if (existing.id == series.id) {
                    series
                } else {
                    series.copy(
                        id = existing.id,
                        alternativeTitles = (series.allTitles + existing.allTitles) - series.title,
                        externalIds = series.externalIds + existing.externalIds,
                    )
                }
            } else {
                existing
            }
        }
        return CatalogDeduplicator.deduplicate(updated)
    }
}
