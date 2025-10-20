package kata.ai_1_1_kata

import org.springframework.ai.chat.client.ChatClient
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor
import org.springframework.ai.chat.memory.ChatMemory
import org.springframework.ai.rag.advisor.RetrievalAugmentationAdvisor
import org.springframework.ai.rag.generation.augmentation.ContextualQueryAugmenter
import org.springframework.ai.rag.preretrieval.query.transformation.RewriteQueryTransformer
import org.springframework.ai.rag.retrieval.search.VectorStoreDocumentRetriever
import org.springframework.ai.vectorstore.VectorStore
import org.springframework.messaging.handler.annotation.MessageMapping
import org.springframework.messaging.handler.annotation.Payload
import org.springframework.messaging.simp.SimpMessagingTemplate
import org.springframework.stereotype.Controller

@Controller
internal class AiChatHandler(
    private val messagingTemplate: SimpMessagingTemplate,
    private val chatClient: ChatClient,
    private val vectorStore: VectorStore,
    private val chatBuilder: ChatClient.Builder,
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
        val retrievalAugmentationAdvisor = RetrievalAugmentationAdvisor.builder()
//            .queryTransformers(
//                RewriteQueryTransformer.builder()
//                    .chatClientBuilder(chatBuilder.build().mutate())
//                    .build()
//            )
            .documentRetriever(
                VectorStoreDocumentRetriever.builder()
                    .similarityThreshold(0.50)
                    .vectorStore(vectorStore)
                    .build()
            )
            .queryAugmenter(
                ContextualQueryAugmenter.builder()
                    .allowEmptyContext(true)
                    .build())
            .build()

        val reply = chatClient.prompt(chatMessage.message)
            .advisors {
                it.param(ChatMemory.CONVERSATION_ID, sessionId)
            }
            .advisors(retrievalAugmentationAdvisor)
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