package app.jer.axon.agent.functions;

import app.jer.axon.service.WorldContext;
import io.github.sashirestela.openai.common.function.FunctionDef;
import io.github.sashirestela.openai.common.function.FunctionExecutor;
import io.github.sashirestela.openai.common.function.Functional;

public final class WorldFunctions {
    private WorldFunctions() {
    }

    public static void enrollFunctions(FunctionExecutor functionExecutor) {
        functionExecutor.enrollFunction(FunctionDef.builder()
                .name("get_player_state")
                .description("Read the player's current position, movement state, health, hunger, equipment and inventory. This is a factual snapshot; use it instead of guessing.")
                .functionalClass(GetPlayerStateTool.class)
                .strict(Boolean.TRUE)
                .build());
    }

    private static class GetPlayerStateTool implements Functional {
        @Override
        public String execute() {
            return WorldContext.getPlayerState().toPromptText();
        }
    }
}
