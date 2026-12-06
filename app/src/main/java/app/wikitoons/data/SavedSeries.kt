package app.wikitoons.data

import app.wikitoons.core.model.Series

internal object SavedSeries {
    fun toggle(saved: List<Series>, series: Series): Pair<List<Series>, Boolean> {
        if (saved.any { it.id == series.id }) {
            return saved.filterNot { it.id == series.id } to false
        }
        return listOf(series) + saved.filterNot { it.id == series.id } to true
    }

    fun update(saved: List<Series>, series: Series): List<Series> = saved.map {
        if (it.id == series.id) series else it
    }
}
