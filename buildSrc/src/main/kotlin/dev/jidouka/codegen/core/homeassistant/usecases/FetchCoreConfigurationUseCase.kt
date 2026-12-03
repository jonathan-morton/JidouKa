package dev.jidouka.codegen.core.homeassistant.usecases

import dev.jidouka.codegen.core.homeassistant.HomeAssistantNotRunningException
import dev.jidouka.common.client.WebSocketRequestClient
import dev.jidouka.common.configuration.HomeAssistantConfiguration
import dev.jidouka.common.network.models.hass.HomeAssistantCoreState
import dev.jidouka.common.network.models.hass.websocket.CoreConfigurationData
import dev.jidouka.common.network.models.hass.websocket.HaRequest
import dev.jidouka.common.network.repositories.MessageRepository
import kotlin.coroutines.cancellation.CancellationException

internal class FetchCoreConfigurationUseCase(
    private val webSocketRequestClient: WebSocketRequestClient,
    private val messageRepository: MessageRepository
) {
    /**
     * Fetches `get_config` and checks that Home Assistant is fully running.
     *
     * @param configuration How to reach Home Assistant
     * @return The configuration, or a failure: [HomeAssistantNotRunningException] when the core isn't
     * [HomeAssistantCoreState.Running], or the client's or repository's exception
     */
    suspend fun fetchRunningConfiguration(configuration: HomeAssistantConfiguration): Result<CoreConfigurationData> {
        return try {
            val result = webSocketRequestClient.request(
                configuration = configuration,
                request = HaRequest.GetConfigRequest(id = REQUEST_ID)
            ) ?: return Result.failure(IllegalStateException("get_config returned no result"))

            val coreConfiguration = messageRepository.parseConfiguration(result)
            return if (coreConfiguration.coreState == HomeAssistantCoreState.Running) {
                Result.success(coreConfiguration)
            } else {
                Result.failure(HomeAssistantNotRunningException(coreConfiguration))
            }
        } catch (cancellationException: CancellationException) {
            throw cancellationException
        } catch (exception: Exception) {
            Result.failure(exception)
        }
    }

    private companion object {
        private const val REQUEST_ID = 1
    }
}