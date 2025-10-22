package kata.ai_1_1_kata.llm

import org.springframework.ai.chat.client.ChatClient
import org.springframework.ai.chat.memory.ChatMemory
import org.springframework.stereotype.Component
import reactor.core.publisher.Flux

@Component
class MyAgent(
    private val intendRouteChatClient: ChatClient,
    private val mainModelChatClient: ChatClient,
    private val ragModelChatClient: ChatClient,
    private val advancedChatClient: ChatClient,
) {
    fun chat(message: String, sessionId: String): Flux<String> {
        // 1. 의도 파악하여 라우터 선택
        val router = intendRouteChatClient.mutate()
            .defaultAdvisors { it.param(ChatMemory.CONVERSATION_ID, sessionId) }
            .build()
            .prompt(message)
            .stream()
            .content()
            .collectList()
            .block()
            ?.joinToString(" ")

        // 전처리
        val routerCleaned = router
            ?.lowercase()
            ?.trim()
            ?.replace(Regex("[^a-z]"), "")

        // 2. 라우터에 따라 적절한 모델로 전달
        val selectedClient = when (routerCleaned?.lowercase()) {
            "mainmodel" -> mainModelChatClient
            "ragmodel" -> ragModelChatClient
            "advancedmodel" -> advancedChatClient
            else -> mainModelChatClient
        }

        // 3. 1차 질의
        val firstResponse = selectedClient.mutate()
            .defaultAdvisors { it.param(ChatMemory.CONVERSATION_ID, sessionId) }
            .build()
            .prompt(message)
            .stream()
            .content()

        // 4. main 모델로 후처리
        return mainModelChatClient.mutate()
            .defaultAdvisors { it.param(ChatMemory.CONVERSATION_ID, sessionId) }
            .build()
            .prompt(
                """
                다음은 사용자가 한 질문에 대한 초기 응답입니다:
                "${
                    firstResponse
                        .collectList()
                        .block()
                        ?.joinToString(" ")
                }"
                
                이 응답을 바탕으로 더 자연스럽고 완성도 높은 답변을 생성해 주세요.
                """.trimIndent()
            )
            .stream()
            .content()
    }
}
