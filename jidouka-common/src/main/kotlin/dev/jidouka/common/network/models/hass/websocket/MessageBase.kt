package dev.jidouka.common.network.models.hass.websocket

import dev.jidouka.common.network.serializers.EventResponseSerializer
import dev.jidouka.common.network.serializers.MessageBaseSerializer
import dev.jidouka.common.network.serializers.ResultResponseSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

//region BASE MESSAGE

@Serializable(with = MessageBaseSerializer::class)
public sealed class MessageBase {
    public abstract val id: Int

    @SerialName("type")
    internal abstract val messageType: MessageType
}

//endregion

//region REQUESTS (Outgoing)

public sealed class HaRequest : MessageBase() {

    @Serializable
    internal data class SubscribeTriggerRequest(
        override val id: Int,
        @SerialName("trigger")
        val trigger: TriggerConfiguration
    ) : HaRequest() {
        @SerialName("type")
        override val messageType: MessageType = MessageType.SubscribeTrigger
    }

    @Serializable
    internal data class SubscribeEventsRequest(
        override val id: Int,
        @SerialName("event_type")
        val eventType: String //TODO create enum
    ) : HaRequest() {
        @SerialName("type")
        override val messageType: MessageType = MessageType.SubscribeEvents
    }

    @Serializable
    internal data class UnsubscribeEventsRequest(
        override val id: Int,
        @SerialName("subscription")
        val subscriptionId: Int
    ) : HaRequest() {
        @SerialName("type")
        override val messageType: MessageType = MessageType.UnsubscribeEvents
    }

    @Serializable
    internal data class CallServiceActionRequest(
        override val id: Int,
        @SerialName("domain")
        val domain: String,
        @SerialName("service")
        val action: String,
        @SerialName("target")
        val target: ActionTarget? = null,
        @SerialName("service_data")
        val actionData: JsonObject? = null,
        @SerialName("return_response")
        val returnResponse: Boolean = false
    ) : HaRequest() {
        @SerialName("type")
        override val messageType: MessageType = MessageType.CallServiceAction
    }

    @Serializable
    public data class GetStatesRequest(
        override val id: Int
    ) : HaRequest() {
        @SerialName("type")
        override val messageType: MessageType = MessageType.GetStates
    }

    @Serializable
    public data class GetConfigRequest(
        override val id: Int
    ) : HaRequest() {
        @SerialName("type")
        override val messageType: MessageType = MessageType.GetConfig
    }

    @Serializable
    internal data class PingRequest(
        override val id: Int
    ) : HaRequest() {
        @SerialName("type")
        override val messageType: MessageType = MessageType.Ping
    }
}

//endregion

//region RESPONSES (Incoming)

@Serializable
public sealed class HaResponse : MessageBase() {
    @Serializable
    internal data class Pong(
        override val id: Int
    ) : HaResponse() {
        @SerialName("type")
        override val messageType: MessageType = MessageType.Pong
    }
}

//region RESULT RESPONSE

@Serializable(with = ResultResponseSerializer::class)
public sealed class ResultResponse : HaResponse() {
    public abstract val success: Boolean

    @SerialName("type")
    override val messageType: MessageType = MessageType.Result

    @Serializable
    public data class Success(
        override val id: Int,
        override val success: Boolean = true,
        @SerialName("result")
        val result: JsonElement?
    ) : ResultResponse() {

        @Serializable
        public data class Data(
            @SerialName("context")
            val context: Context? = null,
            @SerialName("response")
            val response: JsonObject? = null
        )
    }

    @Serializable
    internal data class Error(
        override val id: Int,
        override val success: Boolean = false,
        @SerialName("error")
        val error: JsonObject
    ) : ResultResponse() {

        val code: String
            get() = error["code"]?.toString()?.removeSurrounding("\"") ?: "unknown_error"

        val message: String
            get() = error["message"]?.toString()?.removeSurrounding("\"") ?: "Unknown error occurred"
    }
}

//endregion

//region EVENT RESPONSE

@Serializable(with = EventResponseSerializer::class)
internal sealed class EventResponse : HaResponse() {
    @SerialName("type")
    override val messageType: MessageType = MessageType.Event

    @Serializable
    public data class TriggerEventResponse(
        override val id: Int,
        @SerialName("event")
        val event: TriggerEvent
    ) : EventResponse()
}


//endregion

//endregion

//region CONTEXT

@Serializable
public data class Context(
    @SerialName("id")
    public val id: String,
    @SerialName("parent_id")
    public val parentId: String?,
    @SerialName("user_id")
    public val userId: String?
)

//endregion

