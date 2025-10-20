package kata.ai_1_1_kata

import org.springframework.ai.chat.client.ChatClient
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor
import org.springframework.ai.chat.memory.ChatMemory
import org.springframework.messaging.handler.annotation.MessageMapping
import org.springframework.messaging.handler.annotation.Payload
import org.springframework.messaging.simp.SimpMessagingTemplate
import org.springframework.stereotype.Controller

@Controller
internal class AiChatHandler(
    private val messagingTemplate: SimpMessagingTemplate,
    private val chatClient: ChatClient,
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
        val reply = chatClient.prompt(chatMessage.message)
            .advisors {
                it.param(ChatMemory.CONVERSATION_ID, sessionId)
            }
            .stream()
//            .call()
            .content()

        reply.subscribe(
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
//        messagingTemplate.convertAndSendToUser(
//            chatMessage.sessionId,
//            "/reply",
//            reply ?: "[NO RESPONSE]"
//        )
    }
}