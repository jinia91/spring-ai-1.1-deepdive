package kata.ai_1_1_kata

import java.security.Principal
import org.springframework.ai.chat.client.ChatClient
import org.springframework.messaging.handler.annotation.MessageMapping
import org.springframework.messaging.handler.annotation.Payload
import org.springframework.messaging.simp.SimpMessagingTemplate
import org.springframework.stereotype.Controller
import reactor.core.publisher.Flux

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
        val reply: Flux<String> = chatClient.prompt(chatMessage.message)
            .stream()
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
    }
}