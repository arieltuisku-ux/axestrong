package app.jer.axon.agent.functions;

import app.jer.axon.service.DirectNavigationService;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import io.github.sashirestela.openai.common.function.FunctionDef;
import io.github.sashirestela.openai.common.function.FunctionExecutor;
import io.github.sashirestela.openai.common.function.Functional;

public final class DirectNavigationFunctions {
    private DirectNavigationFunctions() {}

    public static void enrollFunctions(FunctionExecutor executor) {
        executor.enrollFunction(FunctionDef.builder()
                .name("direct_navigate_to")
                .description("Experimental Axestong-only straight-line navigation to horizontal world coordinates X and Z. Does not use Baritone. Only suitable for clear, relatively flat ground with no obstacles, cliffs, water or hazards. Starts asynchronously; check direct_navigation_status for the outcome.")
                .functionalClass(DirectNavigateTool.class)
                .strict(Boolean.TRUE)
                .build());
        executor.enrollFunction(FunctionDef.builder()
                .name("direct_navigation_status")
                .description("Get the current status and measured progress/result of Axestong's own direct navigation engine.")
                .functionalClass(DirectNavigationStatusTool.class)
                .strict(Boolean.TRUE)
                .build());
        executor.enrollFunction(FunctionDef.builder()
                .name("direct_stop_navigation")
                .description("Stop Axestong's own direct navigation and release its movement controls. Does not stop Baritone.")
                .functionalClass(DirectStopTool.class)
                .strict(Boolean.TRUE)
                .build());
    }

    private static class DirectNavigateTool implements Functional {
        @JsonPropertyDescription("Target world X coordinate.")
        @JsonProperty(required = true)
        public double x;

        @JsonPropertyDescription("Target world Z coordinate.")
        @JsonProperty(required = true)
        public double z;

        @JsonPropertyDescription("Maximum navigation duration in seconds, from 5 to 120.")
        @JsonProperty(required = true)
        public int timeout_seconds;

        @Override
        public String execute() {
            DirectNavigationService.start(x, z, timeout_seconds);
            return "Direct navigation start requested. Poll direct_navigation_status and report only its verified result.";
        }
    }

    private static class DirectNavigationStatusTool implements Functional {
        @Override
        public String execute() {
            return DirectNavigationService.getStatus();
        }
    }

    private static class DirectStopTool implements Functional {
        @Override
        public String execute() {
            DirectNavigationService.stop();
            return "Direct navigation stop requested. Check direct_navigation_status to confirm it has stopped.";
        }
    }
}
