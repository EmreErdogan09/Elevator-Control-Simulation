package elevator.state;

import elevator.core.Elevator;
import elevator.model.Direction;
import elevator.model.Request;

/** A stationary car, ready to accept a request or open its door. */
public class IdleState implements ElevatorState {

    /** Queues the request and selects the next state without moving a floor. */
    @Override
    public void handleRequest(Elevator elevator, Request request) {
        elevator.enqueueRequest(request);
        dispatchNext(elevator);
    }

    /** Selects a travel direction if requests are waiting. */
    @Override
    public void move(Elevator elevator) {
        if (elevator.getNextRequest() != null) {
            dispatchNext(elevator);
        }
    }

    /** Opens the door at the current floor. */
    @Override
    public void openDoor(Elevator elevator) {
        elevator.setState(new DoorOpenState());
    }

    /** The door is already closed. */
    @Override
    public void closeDoor(Elevator elevator) {
    }

    /** Returns the display name IDLE. */
    @Override
    public String getName() {
        return "IDLE";
    }

    // Also used when closing a door or when a travel direction is exhausted.
    static void dispatchNext(Elevator elevator) {
        Request next = elevator.getNextRequest();
        if (next == null) {
            elevator.setDirection(Direction.NONE);
            elevator.setState(new IdleState());
        } else if (next.getFloor() > elevator.getCurrentFloor()) {
            elevator.setDirection(Direction.UP);
            elevator.setState(new MovingUpState());
        } else if (next.getFloor() < elevator.getCurrentFloor()) {
            elevator.setDirection(Direction.DOWN);
            elevator.setState(new MovingDownState());
        } else {
            elevator.setState(new DoorOpenState());
        }
    }
}
