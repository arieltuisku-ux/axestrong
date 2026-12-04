package app.jer.axon.service.gemini;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.ObjectCodec;
import com.fasterxml.jackson.databind.node.ObjectNode;
import io.github.sashirestela.openai.common.function.FunctionCall;
import io.github.sashirestela.openai.common.tool.ToolCall;
import io.github.sashirestela.openai.common.tool.ToolType;

import java.io.IOException;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Reads the standard OpenAI ToolCall fields and retains all additional
 * provider-specific fields rather than silently discarding them.
 */
public final class GeminiToolCallDeserializer extends JsonDeserializer<ToolCall> {
    @Override
    public ToolCall deserialize(JsonParser parser, DeserializationContext context) throws IOException {
        ObjectCodec codec = parser.getCodec();
        JsonNode node = codec.readTree(parser);
        if (!(node instanceof ObjectNode objectNode)) {
            throw JsonMappingException.from(parser, "Gemini tool call must be a JSON object");
        }

        Integer index = objectNode.hasNonNull("index") ? objectNode.get("index").asInt() : null;
        String id = objectNode.hasNonNull("id") ? objectNode.get("id").asText() : null;
        ToolType type = objectNode.hasNonNull("type")
                ? codec.treeToValue(objectNode.get("type"), ToolType.class)
                : null;
        FunctionCall function = objectNode.hasNonNull("function")
                ? codec.treeToValue(objectNode.get("function"), FunctionCall.class)
                : null;

        Map<String, JsonNode> providerFields = new LinkedHashMap<>();
        Iterator<Map.Entry<String, JsonNode>> fields = objectNode.fields();
        while (fields.hasNext()) {
            Map.Entry<String, JsonNode> field = fields.next();
            if (!field.getKey().equals("index")
                    && !field.getKey().equals("id")
                    && !field.getKey().equals("type")
                    && !field.getKey().equals("function")) {
                providerFields.put(field.getKey(), field.getValue().deepCopy());
            }
        }

        return new GeminiToolCall(index, id, type, function, providerFields);
    }
}
