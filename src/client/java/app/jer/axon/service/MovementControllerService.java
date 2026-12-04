package app.jer.axon.service;

public final class MovementControllerService {
    private static final ClientMovementController CONTROLLER = new ClientMovementController();

    private MovementControllerService() {
    }

    public static void initialize() {
        CONTROLLER.initialize();
    }

    public static MovementController getController() {
        return CONTROLLER;
    }

    public static void stop() {
        CONTROLLER.stop();
    }
}
