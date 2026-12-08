package app.wikitoons.core.chapter

import app.wikitoons.core.model.ChapterSelection
import app.wikitoons.core.model.ProviderChapters
import app.wikitoons.core.model.Series
import app.wikitoons.core.provider.ProviderPortfolio

class ChapterCoordinator {
    fun select(
        preferredProviderId: String?,
        providers: List<ProviderChapters>,
        series: Series? = null,
    ): ChapterSelection? {
        val usable = providers.filter { it.healthy && it.chapters.isNotEmpty() }
            .map { provider ->
                provider.copy(
                    chapters = ChapterNormalizer.normalize(provider.chapters)
                        .map { chapter -> chapter.copy(providerId = provider.providerId) },
                )
            }
            .filter { it.chapters.isNotEmpty() }
        if (usable.isEmpty()) return null

        val largest = usable.maxOf { it.chapters.size }
        val preferred = usable.firstOrNull { it.providerId == preferredProviderId }
        val selected = if (preferred != null && preferred.chapters.size * 100 >= largest * 80) {
            preferred
        } else {
            usable.maxWithOrNull(
                compareBy<ProviderChapters> { it.chapters.size }
                    .thenBy { provider ->
                        provider.chapters.maxOfOrNull { chapter ->
                            chapter.publishedAt?.toEpochMilli() ?: Long.MIN_VALUE
                        } ?: Long.MIN_VALUE
                    }
                    .thenBy { provider -> priority(provider.providerId, series) },
            )!!
        }
        val ordered = listOf(selected) + usable.filterNot { it.providerId == selected.providerId }
            .sortedByDescending { priority(it.providerId, series) }
        val merged = ChapterNormalizer.normalize(ordered.flatMap { it.chapters })
        return ChapterSelection(
            providerId = selected.providerId,
            chapters = merged,
            fellBack = preferredProviderId != null && selected.providerId != preferredProviderId,
        )
    }

    private fun priority(providerId: String, series: Series?): Int {
        val definition = ProviderPortfolio.get(providerId) ?: return 0
        return if (series == null) definition.priority else definition.priorityFor(series)
    }
}
