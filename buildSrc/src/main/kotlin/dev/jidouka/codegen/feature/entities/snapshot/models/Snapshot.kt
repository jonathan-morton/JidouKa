package dev.jidouka.codegen.feature.entities.snapshot.models

/**
 * Everything the generators need, sorted by domain ID, and within each domain by entity ID.
 *
 * @property domains The domains that weren't excluded
 */
internal data class Snapshot(val domains: List<DomainSummary>)
