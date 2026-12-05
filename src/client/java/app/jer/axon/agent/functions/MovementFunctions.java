package app.jer.axon.agent.functions;

import app.jer.axon.agent.AxonAgent;
import app.jer.axon.service.MovementControllerService;
import app.jer.axon.service.MovementInput;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import io.github.sashirestela.openai.common.function.FunctionDef;
import io.github.sashirestela.openai.common.function.FunctionExecutor;
import io.github.sashirestela.openai.common.function.Functional;

public final class MovementFunctions {
    private MovementFunctions() {
    }

    public static void enrollFunctions(FunctionExecutor functionExecutor) {
        functionExecutor.enrollFunction(FunctionDef.builder()
                .name("test_direct_movement")
                .description("Run a short, bounded test of Axestong's own movement controller, without using Baritone. Record player state before and after to verify the result.")
                .functionalClass(TestDirectMovementTool.class)
                .strict(Boolean.TRUE)
                .build());
        functionExecutor.enrollFunction(FunctionDef.builder()
                .name("stop_direct_movement")
                .description("Immediately request release of all movement inputs controlled by Axestong's direct movement controller.")
                .functionalClass(StopDirectMovementTool.class)
                .strict(Boolean.TRUE)
                .build());
    }

    private static class TestDirectMovementTool implements Functional {
        @JsonPropertyDescription("One movement direction: forward, backward, left, right, jump, sprint_forward, or sneak_forward")
        @JsonProperty(required = true)
        public String direction;

        @JsonPropertyDescription("Duration in Minecraft client ticks. Must be between 1 and 20 (at most about one second).")
        @JsonProperty(required = true)
        public int duration_ticks;

        @Override
        public AxonAgent.WaitAction execute() {
            if (direction == null) {
                throw new IllegalArgumentException("Direction is required");
            }
            if (duration_ticks < 1 || duration_ticks > 20) {
                throw new IllegalArgumentException("Duration must be between 1 and 20 ticks");
            }

            MovementInput input = switch (direction.toLowerCase().trim()) {
                case "forward" -> new MovementInput(true, false, false, false, false, false, false);
                case "backward" -> new MovementInput(false, true, false, false, false, false, false);
                case "left" -> new MovementInput(false, false, true, false, false, false, false);
                case "right" -> new MovementInput(false, false, false, true, false, false, false);
                case "jump" -> new MovementInput(false, false, false, false, true, false, false);
                case "sprint_forward" -> new MovementInput(true, false, false, false, false, true, false);
                case "sneak_forward" -> new MovementInput(true, false, false, false, false, false, true);
                default -> throw new IllegalArgumentException(
                        "Unsupported direction. Use forward, backward, left, right, jump, sprint_forward, or sneak_forward."
                );
            };

            MovementControllerService.getController().startTimedInput(input, duration_ticks);
            long waitUntil = System.currentTimeMillis() + duration_ticks * 50L + 250L;
            return new AxonAgent.WaitAction(waitUntil);
        }
    }

    private static class StopDirectMovementTool implements Functional {
        @Override
        public String execute() {
            MovementControllerService.stop();
            return "Axestong has requested release of its direct movement inputs. Check the player state to confirm it has stopped.";
        }
    }
}
