package app.jer.axon.service;

public interface MovementController {
    void setInput(MovementInput input);

    void startTimedInput(MovementInput input, int ticks);

    void stop();

    MovementInput getDesiredInput();

    String getStatus();
}
