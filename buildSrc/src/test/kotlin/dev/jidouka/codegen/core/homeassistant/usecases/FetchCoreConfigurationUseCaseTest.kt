package dev.jidouka.codegen.core.homeassistant.usecases

import dev.jidouka.codegen.BaseUnitTest
import dev.jidouka.codegen.core.homeassistant.HomeAssistantNotRunningException
import dev.jidouka.common.client.WebSocketRequestClient
import dev.jidouka.common.configuration.HomeAssistantConfiguration
import dev.jidouka.common.network.models.hass.websocket.CoreConfigurationData
import dev.jidouka.common.network.models.hass.websocket.HaRequest
import dev.jidouka.common.network.repositories.MessageRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.impl.annotations.MockK
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame

class FetchCoreConfigurationUseCaseTest : BaseUnitTest() {
    @MockK
    private lateinit var webSocketRequestClient: WebSocketRequestClient

    @MockK
    private lateinit var messageRepository: MessageRepository

    private lateinit var useCase: FetchCoreConfigurationUseCase

    override fun setUp() {
        super.setUp()
        useCase = FetchCoreConfigurationUseCase(webSocketRequestClient, messageRepository)
        coEvery { webSocketRequestClient.request(configuration, any()) } returns configurationPayload
    }

    @Test
    fun `returns the configuration when Home Assistant is running`() = runTest {
        coEvery { messageRepository.parseConfiguration(configurationPayload) } returns running

        assertEquals(running, useCase.fetchRunningConfiguration(configuration).getOrThrow())
    }

    @Test
    fun `sends a get_config request`() = runTest {
        coEvery { messageRepository.parseConfiguration(configurationPayload) } returns running

        useCase.fetchRunningConfiguration(configuration)

        coVerify { webSocketRequestClient.request(configuration, ofType<HaRequest.GetConfigRequest>()) }
    }

    @Test
    fun `fails with the configuration while Home Assistant is starting`() = runTest {
        coEvery { messageRepository.parseConfiguration(configurationPayload) } returns starting

        val exception = useCase.fetchRunningConfiguration(configuration).exceptionOrNull()

        assertEquals(starting, assertIs<HomeAssistantNotRunningException>(exception).configuration)
    }

    @Test
    fun `fails for a state it doesn't know`() = runTest {
        coEvery { messageRepository.parseConfiguration(configurationPayload) } returns unknownState

        assertIs<HomeAssistantNotRunningException>(useCase.fetchRunningConfiguration(configuration).exceptionOrNull())
    }

    @Test
    fun `fails when get_config returns no result`() = runTest {
        coEvery { webSocketRequestClient.request(configuration, any()) } returns null

        assertIs<IllegalStateException>(useCase.fetchRunningConfiguration(configuration).exceptionOrNull())
        coVerify(exactly = 0) { messageRepository.parseConfiguration(any()) }
    }

    @Test
    fun `fails with the client's exception when the request throws`() = runTest {
        val failure = IllegalStateException()
        coEvery { webSocketRequestClient.request(configuration, any()) } throws failure

        assertSame(failure, useCase.fetchRunningConfiguration(configuration).exceptionOrNull())
    }

    private companion object {
        private const val ACCESS_TOKEN = "token"
        private const val RUNNING = "RUNNING"
        private const val STARTING = "STARTING"
        private const val FUTURE_STATE = "HIBERNATING"
        private const val VERSION = "2026.11.3"

        private val configuration = HomeAssistantConfiguration(accessToken = ACCESS_TOKEN)
        private val configurationPayload = JsonObject(emptyMap())
        private val running = CoreConfigurationData(state = RUNNING, version = VERSION)
        private val starting = CoreConfigurationData(state = STARTING, version = VERSION)
        private val unknownState = CoreConfigurationData(state = FUTURE_STATE, version = VERSION)
    }
}
