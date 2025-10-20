package kata.ai_1_1_kata

import org.springframework.ai.tool.annotation.Tool
import org.springframework.stereotype.Component

@Component
class DefaultToolBox {
    @Tool(
        name = "current_time",
        description = "Get the current system time in ISO 8601 format."
    )
    fun getCurrentTime(): String {
        return java.time.OffsetDateTime.now().toString()
    }
}