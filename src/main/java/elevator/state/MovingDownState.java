package elevator.state;

import elevator.core.Elevator;
import elevator.model.Request;

/** A car travelling downward one floor per tick. */
public class MovingDownState implements ElevatorState {

    /** Accepts an additional destination without interrupting travel. */
    @Override
    public void handleRequest(Elevator elevator, Request request) {
        elevator.enqueueRequest(request);
    }

    /** Moves one floor down and opens the door on reaching the next target. */
    @Override
    public void move(Elevator elevator) {
        Request next = elevator.getNextRequest();
        if (next == null || next.getFloor() >= elevator.getCurrentFloor()) {
            IdleState.dispatchNext(elevator);
            return;
        }
        elevator.setCurrentFloor(elevator.getCurrentFloor() - 1);
        if (elevator.getCurrentFloor() == next.getFloor()) {
            elevator.setState(new DoorOpenState());
        }
    }

    /** Door commands have no effect while the car is moving. */
    @Override
    public void openDoor(Elevator elevator) {
    }

    /** Door commands have no effect while the car is moving. */
    @Override
    public void closeDoor(Elevator elevator) {
    }

    /** Returns the display name MOVING_DOWN. */
    @Override
    public String getName() {
        return "MOVING_DOWN";
    }
}
