package dev.jidouka.codegen.feature.entities.snapshot.models

/**
 * One domain.
 *
 * @property domainId For example `media_player`
 * @property propertyName The domain's property on `HaEntities`, for example `mediaPlayer`
 * @property classPrefix The prefix of its generated classes, for example `MediaPlayer`
 * @property entities Its entities, sorted by ID
 */
internal data class DomainSummary(
    val domainId: String,
    val propertyName: String,
    val classPrefix: String,
    val entities: List<HaEntity>,
)
