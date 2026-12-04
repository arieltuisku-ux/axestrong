package app.jer.axon.service.gemini;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;
import io.github.sashirestela.openai.common.tool.ToolCall;

/**
 * ObjectMapper configuration for Gemini's OpenAI-compatible API.
 *
 * Simple-OpenAI's default ToolCall model only declares the standard OpenAI
 * fields. This module preserves additional Gemini metadata on tool calls.
 */
public final class GeminiObjectMapper {
    private GeminiObjectMapper() {
    }

    public static ObjectMapper create() {
        SimpleModule geminiModule = new SimpleModule("axon-gemini-metadata");
        geminiModule.addDeserializer(ToolCall.class, new GeminiToolCallDeserializer());
        return new ObjectMapper().registerModule(geminiModule);
    }
}
