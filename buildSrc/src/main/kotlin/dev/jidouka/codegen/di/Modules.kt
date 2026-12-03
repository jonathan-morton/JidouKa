package dev.jidouka.codegen.di

import dev.jidouka.codegen.core.homeassistant.usecases.FetchCoreConfigurationUseCase
import dev.jidouka.codegen.core.homeassistant.usecases.FetchEntityStatesUseCase
import dev.jidouka.codegen.core.naming.ConvertToValidKotlinNameUseCase
import dev.jidouka.codegen.feature.entities.generation.GenerateEntitiesUseCase
import dev.jidouka.codegen.feature.entities.generation.repositories.RunRecordRepository
import dev.jidouka.codegen.feature.entities.generation.repositories.RunRecordRepositoryDefault
import dev.jidouka.codegen.feature.entities.naming.ResolveEntityNamesUseCase
import dev.jidouka.codegen.feature.entities.snapshot.BuildSnapshotUseCase
import dev.jidouka.common.client.WebSocketRequestClient
import dev.jidouka.common.network.JsonManager
import dev.jidouka.common.network.repositories.MessageRepository
import dev.jidouka.common.network.repositories.MessageRepositoryDefault
import dev.jidouka.common.usecases.AuthenticationUseCase
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module
import kotlin.time.Clock

internal val CodegenModule = module {
    singleOf(::JsonManager)
    singleOf(::MessageRepositoryDefault) bind MessageRepository::class
    singleOf(::AuthenticationUseCase)
    singleOf(::WebSocketRequestClient)
    singleOf(::FetchEntityStatesUseCase)

    single<Clock> { Clock.System }
    singleOf(::FetchCoreConfigurationUseCase)
    singleOf(::ConvertToValidKotlinNameUseCase)
    singleOf(::ResolveEntityNamesUseCase)
    singleOf(::BuildSnapshotUseCase)
    singleOf(::RunRecordRepositoryDefault) bind RunRecordRepository::class
    singleOf(::GenerateEntitiesUseCase)
}
