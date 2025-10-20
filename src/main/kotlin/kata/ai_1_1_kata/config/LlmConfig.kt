package kata.ai_1_1_kata.config

import io.modelcontextprotocol.client.McpSyncClient
import javax.sql.DataSource
import kata.ai_1_1_kata.DefaultToolBox
import kata.ai_1_1_kata.ReReadingAdvisor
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
import org.springframework.ai.ollama.api.OllamaApi
import org.springframework.ai.rag.advisor.RetrievalAugmentationAdvisor
import org.springframework.ai.rag.generation.augmentation.ContextualQueryAugmenter
import org.springframework.ai.rag.preretrieval.query.transformation.RewriteQueryTransformer
import org.springframework.ai.rag.retrieval.search.VectorStoreDocumentRetriever
import org.springframework.ai.vectorstore.VectorStore
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.jdbc.core.JdbcTemplate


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


@Configuration
class LlmChatClientConfig(
    private val chatBuilder: ChatClient.Builder,
    private val chatMemory: ChatMemory,
    private val toolBox: DefaultToolBox,
    private val mcpSyncClients: List<McpSyncClient>,
) {
    @Bean
    fun chatClient(): ChatClient {
        return chatBuilder
            .defaultSystem("mcp로 다양한 툴을 사용하는 ai 어시스턴트")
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
}