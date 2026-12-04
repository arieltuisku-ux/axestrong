package app.jer.axon.service;

import app.jer.axon.service.gemini.GeminiObjectMapper;
import io.github.sashirestela.openai.SimpleOpenAIGeminiGoogle;
import net.fabricmc.loader.api.FabricLoader;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public class LLMService {
    private static final Path CONFIG_PATH = FabricLoader.getInstance()
            .getGameDir()
            .resolve("axon/llm.properties");
    private static final String KEY = "apiKey";
    private static final String MODEL_KEY = "model";
    // This matches the model the user has already tested successfully.
    private static final String DEFAULT_MODEL = "gemini-3.5-flash-lite";
    private static @Nullable SimpleOpenAIGeminiGoogle api = null;
    private static String model = DEFAULT_MODEL;

    public static @Nullable SimpleOpenAIGeminiGoogle getApi() {
        return api;
    }

    public static String getModel() {
        return model;
    }

    public static void setKey(String key) {
        api = getAPI(key);
        storeSetting(KEY, key);
    }

    public static void setModel(String modelName) {
        if (modelName == null || modelName.isBlank()) {
            throw new IllegalArgumentException("Gemini model name cannot be empty");
        }
        model = modelName.trim();
        storeSetting(MODEL_KEY, model);
    }

    public static void initialize() {
        Properties props = loadProperties();
        model = props.getProperty(MODEL_KEY, DEFAULT_MODEL).trim();
        api = getAPI(props.getProperty(KEY));
    }

    private static @Nullable SimpleOpenAIGeminiGoogle getAPI(@Nullable String key) {
        if (key == null || key.isEmpty()) {
            return null;
        }
        return SimpleOpenAIGeminiGoogle.builder()
                .apiKey(key)
                .objectMapper(GeminiObjectMapper.create())
                .build();
    }

    private static void storeSetting(String name, @Nullable String value) {
        Properties props = loadProperties();
        if (value == null || value.isBlank()) {
            props.remove(name);
        } else {
            props.setProperty(name, value);
        }
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            try (Writer writer = Files.newBufferedWriter(CONFIG_PATH)) {
                props.store(writer, "Axon LLM configuration");
            }
        } catch (IOException e) {
            throw new IllegalStateException("Could not save Axon LLM configuration", e);
        }
    }

    private static Properties loadProperties() {
        Properties props = new Properties();
        if (Files.exists(CONFIG_PATH)) {
            try (Reader reader = Files.newBufferedReader(CONFIG_PATH)) {
                props.load(reader);
            } catch (IOException e) {
                throw new IllegalStateException("Could not read Axon LLM configuration", e);
            }
        }
        return props;
    }
}
