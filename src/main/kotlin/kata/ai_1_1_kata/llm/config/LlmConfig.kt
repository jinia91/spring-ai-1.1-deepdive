package kata.ai_1_1_kata.llm.config

import io.modelcontextprotocol.client.McpSyncClient
import java.util.function.Supplier
import javax.sql.DataSource
import kata.ai_1_1_kata.llm.DefaultToolBox
import kata.ai_1_1_kata.llm.ReReadingAdvisor
import org.springframework.ai.chat.client.ChatClient
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor
import org.springframework.ai.chat.memory.ChatMemory
import org.springframework.ai.chat.memory.ChatMemoryRepository
import org.springframework.ai.chat.memory.MessageWindowChatMemory
import org.springframework.ai.chat.memory.repository.jdbc.JdbcChatMemoryRepository
import org.springframework.ai.chat.memory.repository.jdbc.JdbcChatMemoryRepositoryDialect
import org.springframework.ai.chat.prompt.ChatOptions
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider
import org.springframework.ai.model.ollama.autoconfigure.OllamaConnectionDetails
import org.springframework.ai.model.ollama.autoconfigure.OllamaConnectionProperties
import org.springframework.ai.ollama.OllamaChatModel
import org.springframework.ai.ollama.api.OllamaApi
import org.springframework.ai.rag.advisor.RetrievalAugmentationAdvisor
import org.springframework.ai.rag.generation.augmentation.ContextualQueryAugmenter
import org.springframework.ai.rag.retrieval.search.VectorStoreDocumentRetriever
import org.springframework.ai.vectorstore.VectorStore
import org.springframework.ai.vertexai.gemini.VertexAiGeminiChatModel
import org.springframework.beans.factory.ObjectProvider
import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.web.client.ResponseErrorHandler
import org.springframework.web.client.RestClient
import org.springframework.web.reactive.function.client.WebClient


@Configuration
class OllamaConfig {
    @Bean
    fun ollamaApi(): OllamaApi {
        return OllamaApi.builder()
            .baseUrl("http://localhost:11434")
            .build()
    }
}

@Configuration
class ChatClientConfig(
    private val chatMemory: ChatMemory,
    private val toolBox: DefaultToolBox,
    private val mcpSyncClients: List<McpSyncClient>,
) {
    @Bean
    fun intendRouteChatClient(
        ollamaChatModel: OllamaChatModel,
    ): ChatClient {
        return ChatClient.builder(ollamaChatModel)
            .defaultSystem("""
                너는 사용자의 의도와 사용할 에이전트를 선택하는 ai 어시스턴트다.
                너는 사용자가 질문하면 그 질문을 분석하여 적절한 에이전트를 선택하고 정해진 OUTPUT 형식에 맞게 응답하여야 한다.
                너는 MCP툴도 없으므로 다른행동은 하지말아라.
                에이전트는 다음과 같다.
                
                1. mainModel: mcp로 다양한 툴을 사용하는 ai 어시스턴트로 일반적인 질문에 답변할 수 있다.
                2. ragModel: 벡터 DB에서 문서를 검색하여 답변하는 ai 어시스턴트다. 현재는 LOL 챔피언에 대한 문서만 가지고 있다.
                3. advancedModel: 아주 복잡하며 심층적인 질문을 처리할 수 있는 ai 어시스턴트다.
                
                OUTPUT 형식: "<선택한 에이전트 이름 | mainModel | ragModel | advancedModel>",
            """.trimIndent())
            .defaultAdvisors(
                MessageChatMemoryAdvisor.builder(chatMemory).build(),
                SimpleLoggerAdvisor(),
            )
            .defaultOptions(
                ChatOptions.builder()
                    .temperature(0.0)
                    .build()
            )
            .build()
    }

    @Bean
    fun mainModelChatClient(
        ollamaChatModel: OllamaChatModel,
    ): ChatClient {
        return ChatClient.builder(ollamaChatModel)
            .defaultSystem("""
                너는 mcp로 다양한 툴을 사용하는 ai 어시스턴트다.
                일반적인 질문에대해 답변할 수 있으며, 필요하다면
                사용자의 질문에 답변하기 위해 적절한 툴을 선택하고 사용할 수 있다.
                사용자가 질문하면 그 질문을 분석하여 적절한 툴을 사용하고 최종 답변을 생성하여야 한다.
                
                만약 답변에 대해 확신이 없고, 더 뛰어난 추론이 필요하다고 생각되면 "고급모델" 에이전트를 사용하여 추가적인 분석과 답변 생성을 요청할 수 있다.
                
                고급 모델이 필요하다면 너의 답변 마지막에 다음과 같은 형식으로 고급 모델에게 요청을 해야 한다.
               
                REQUEST AdvancedModel: {
                    "question": "<고급 모델에게 요청할 질문 내용>"
                }
                [AdvancedModel]
            """.trimIndent())
            .defaultToolCallbacks(SyncMcpToolCallbackProvider.builder().mcpClients(mcpSyncClients).build())
            .defaultAdvisors(
                MessageChatMemoryAdvisor.builder(chatMemory).build(),
                ReReadingAdvisor(),
                SimpleLoggerAdvisor(),
            )
            .defaultTools(toolBox)
            .defaultOptions(
                ChatOptions.builder()
                    .temperature(0.1)
                    .build()
            )
            .build()
    }

    @Bean
    fun ragModelChatClient(
        ollamaChatModel: OllamaChatModel,
        vectorStore: VectorStore,
    ): ChatClient {
        return ChatClient.builder(ollamaChatModel)
            .defaultSystem("""
                너는 리그 오브 레전드, LOL, 롤의 챔피언 설명 봇이다. 제공되는 문맥을 참고하여 최대한 사실을 기반으로 대답한다. 답을 모르거나 문맥이 부족한경우 모른다고만 말한다.
            """.trimIndent())
            .defaultAdvisors(
                RetrievalAugmentationAdvisor.builder()
                    .documentRetriever(
                        VectorStoreDocumentRetriever.builder()
                            .vectorStore(vectorStore)
                            .topK(5)
                            .similarityThreshold(0.3)
                            .build()
                    )
                    .queryAugmenter(
                        ContextualQueryAugmenter.builder()
                            .build()
                    )
                    .build(),
                SimpleLoggerAdvisor(),
            )
            .defaultOptions(
                ChatOptions.builder()
                    .temperature(0.0)
                    .build()
            )
            .build()
    }

    @Bean
    fun advancedChatClient(
        vertexAiGeminiChatModel: VertexAiGeminiChatModel,
    ): ChatClient {
        return ChatClient.builder(vertexAiGeminiChatModel)
            .defaultSystem("복잡한 질문을 처리할 수 있는 ai 어시스턴트")
            .defaultAdvisors(
                MessageChatMemoryAdvisor.builder(chatMemory).build(),
                ReReadingAdvisor(),
                SimpleLoggerAdvisor(),
            )
            .defaultOptions(
                ChatOptions.builder()
                    .temperature(0.1)
                    .build()
            )
            .build()
    }
}

@Configuration
class JdbcChatConfig(
    private val jdbcTemplate: JdbcTemplate,
    private val dataSource: DataSource,
) {

    @Bean
    fun chatMemoryRepository(): ChatMemoryRepository {
        val dialect = JdbcChatMemoryRepositoryDialect.from(dataSource)
        return JdbcChatMemoryRepository.builder()
            .jdbcTemplate(jdbcTemplate)
            .dialect(dialect)
            .build()
    }

    @Bean
    fun chatMemory(chatMemoryRepository: ChatMemoryRepository): ChatMemory {
        return MessageWindowChatMemory.builder()
            .chatMemoryRepository(chatMemoryRepository)
            .maxMessages(20)
            .build()
    }
}