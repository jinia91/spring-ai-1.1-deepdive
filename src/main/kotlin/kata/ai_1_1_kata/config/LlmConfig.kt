package kata.ai_1_1_kata.config

import kata.ai_1_1_kata.ReReadingAdvisor
import org.springframework.ai.chat.client.ChatClient
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor
import org.springframework.ai.chat.memory.MessageWindowChatMemory
import org.springframework.ai.ollama.api.OllamaApi
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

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
class LlmChatClientConfig(
    private val chatBuilder: ChatClient.Builder,
) {
    @Bean
    fun chatClient(): ChatClient {
        return chatBuilder
            .defaultAdvisors(
                MessageChatMemoryAdvisor.builder(MessageWindowChatMemory.builder().build()).build(),
                SimpleLoggerAdvisor(),
                ReReadingAdvisor()
            )
            .build()
    }
}