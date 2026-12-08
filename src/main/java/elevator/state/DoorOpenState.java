package elevator.state;

import elevator.core.Elevator;
import elevator.model.Request;

/** An open door with its own two-tick countdown for this car and stop. */
public class DoorOpenState implements ElevatorState {

    private static final int OPEN_TICKS = 2;
    private int remainingTicks = OPEN_TICKS;

    /** Queues destinations on other floors; the current floor is already being served. */
    @Override
    public void handleRequest(Elevator elevator, Request request) {
        if (request.getFloor() != elevator.getCurrentFloor()) {
            elevator.enqueueRequest(request);
        }
    }

    /** Counts down one tick and closes the door when the two ticks have elapsed. */
    @Override
    public void move(Elevator elevator) {
        if (--remainingTicks == 0) {
            elevator.closeDoor();
        }
    }

    /** Restarts the two-tick countdown. */
    @Override
    public void openDoor(Elevator elevator) {
        remainingTicks = OPEN_TICKS;
    }

    /** Completes the current request and selects the next travel or idle state. */
    @Override
    public void closeDoor(Elevator elevator) {
        elevator.completeRequest();
        IdleState.dispatchNext(elevator);
    }

    /** Returns the display name DOOR_OPEN. */
    @Override
    public String getName() {
        return "DOOR_OPEN";
    }
}
