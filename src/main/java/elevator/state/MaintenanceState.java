package elevator.state;

import elevator.core.Elevator;
import elevator.model.Request;

/** An unavailable car; the controller must retain and retry unassigned requests. */
public class MaintenanceState implements ElevatorState {

    /** Rejects a request rather than silently accepting and losing it. */
    @Override
    public void handleRequest(Elevator elevator, Request request) {
        throw new IllegalStateException("Elevator " + elevator.getId() + " is in maintenance");
    }

    /** A car in maintenance does not move. */
    @Override
    public void move(Elevator elevator) {
    }

    /** Door commands have no effect during maintenance. */
    @Override
    public void openDoor(Elevator elevator) {
    }

    /** Door commands have no effect during maintenance. */
    @Override
    public void closeDoor(Elevator elevator) {
    }

    /** Returns the display name MAINTENANCE. */
    @Override
    public String getName() {
        return "MAINTENANCE";
    }
}
