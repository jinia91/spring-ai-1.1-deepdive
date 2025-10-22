package kata.ai_1_1_kata.llm

import org.springframework.messaging.handler.annotation.MessageMapping
import org.springframework.messaging.handler.annotation.Payload
import org.springframework.messaging.simp.SimpMessagingTemplate
import org.springframework.stereotype.Controller

@Controller
internal class AiChatHandler(
    private val messagingTemplate: SimpMessagingTemplate,
    private val myAgent: MyAgent
    ) {

    data class ChatMessage(
        val sessionId: String,
        val message: String,
    )

    @MessageMapping("/ask")
    fun handleMessage(
        @Payload chatMessage: ChatMessage,
    ) {
        val sessionId = chatMessage.sessionId
        myAgent.chat(chatMessage.message, sessionId).subscribe(
            { chunk ->
                messagingTemplate.convertAndSendToUser(
                    chatMessage.sessionId,
                    "/reply",
                    chunk
                )
            },
            {},
            {
                messagingTemplate.convertAndSendToUser(
                    chatMessage.sessionId,
                    "/reply",
                    "[DONE]"
                )
            }
        )
    }
}