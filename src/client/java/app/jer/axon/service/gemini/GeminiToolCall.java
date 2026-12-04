package app.jer.axon.service.gemini;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.databind.JsonNode;
import io.github.sashirestela.openai.common.function.FunctionCall;
import io.github.sashirestela.openai.common.tool.ToolCall;
import io.github.sashirestela.openai.common.tool.ToolType;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A Simple-OpenAI ToolCall that retains provider-specific fields.
 *
 * Gemini's OpenAI-compatible endpoint places thought signatures in
 * extra_content.google.thought_signature. Keeping the complete extra_content
 * JSON object here allows Jackson to send it back unchanged in later requests.
 */
public final class GeminiToolCall extends ToolCall {
    private final Map<String, JsonNode> providerFields;

    public GeminiToolCall(
            Integer index,
            String id,
            ToolType type,
            FunctionCall function,
            Map<String, JsonNode> providerFields
    ) {
        super(index, id, type, function);
        this.providerFields = providerFields == null
                ? Collections.emptyMap()
                : new LinkedHashMap<>(providerFields);
    }

    @JsonAnyGetter
    public Map<String, JsonNode> providerFields() {
        return providerFields;
    }
}
