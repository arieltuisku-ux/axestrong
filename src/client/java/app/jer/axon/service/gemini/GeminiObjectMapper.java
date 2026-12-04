package app.jer.axon.service.gemini;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;
import io.github.sashirestela.openai.common.tool.ToolCall;

/**
 * ObjectMapper configuration for Gemini's OpenAI-compatible API.
 *
 * Simple-OpenAI's default ToolCall model only declares the standard OpenAI
 * fields. This module preserves additional Gemini metadata on tool calls.
 * Null properties are omitted because Gemini's API rejects null values where
 * it expects structured message or tool-call objects.
 */
public final class GeminiObjectMapper {
    private GeminiObjectMapper() {
    }

    public static ObjectMapper create() {
        SimpleModule geminiModule = new SimpleModule("axon-gemini-metadata");
        geminiModule.addDeserializer(ToolCall.class, new GeminiToolCallDeserializer());

        ObjectMapper mapper = new ObjectMapper();
        mapper.setSerializationInclusion(JsonInclude.Include.NON_NULL);
        mapper.registerModule(geminiModule);
        return mapper;
    }
}
