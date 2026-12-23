package com.example.network

data class ChatTurn(
    val role: String, // "user" or "assistant"
    val content: String
)

data class AiResponse(
    val text: String,
    val provider: String,
    val model: String
)

data class ConnectionTestResult(
    val success: Boolean,
    val message: String
)

sealed class AgentAction {
    data class OpenApp(val target: String) : AgentAction()
    data class PlayStoreSearch(val query: String) : AgentAction()
    data class TapNode(val nodeId: Int) : AgentAction()
    data class TapCoordinates(val x: Float, val y: Float) : AgentAction()
    data class TypeText(val nodeId: Int?, val text: String, val submit: Boolean) : AgentAction()
    data class Scroll(val direction: String) : AgentAction()
    data class GlobalAction(val name: String) : AgentAction()
    data class Wait(val ms: Long) : AgentAction()
    data class AskUser(val question: String, val isSensitive: Boolean = true) : AgentAction()
    data class Done(val summary: String) : AgentAction()
    data class Unknown(val raw: String) : AgentAction()
}

data class AgentDecision(
    val thought: String,
    val action: AgentAction,
    val actionLabel: String,
    val provider: String
)

sealed class AiResult<out T> {
    data class Success<T>(val value: T) : AiResult<T>()
    data class Error(val message: String) : AiResult<Nothing>()
}
