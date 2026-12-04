package app.jer.axon.service;

public interface MovementController {
    void setInput(MovementInput input);

    void stop();

    MovementInput getDesiredInput();

    String getStatus();
}
