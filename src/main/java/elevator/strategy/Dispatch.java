package elevator.strategy;

import elevator.core.Elevator;
import elevator.model.Direction;
import elevator.model.Request;

/**
 * Small helpers shared by the concrete strategies.
 */
final class Dispatch {

    private Dispatch() {
    }

    /** Number of floors between the elevator and the request. */
    static int distance(Elevator elevator, Request request) {
        return Math.abs(elevator.getCurrentFloor() - request.getFloor());
    }

    /**
     * {@code true} if the elevator can pick the request up without turning
     * around: it is idle, or it is moving towards the floor in the same
     * direction the passenger wants to go.
     */
    static boolean isOnTheWay(Elevator elevator, Request request) {
        Direction moving = elevator.getDirection();
        int floor = elevator.getCurrentFloor();
        return switch (moving) {
            case NONE -> true;
            case UP -> request.getDirection() == Direction.UP && request.getFloor() >= floor;
            case DOWN -> request.getDirection() == Direction.DOWN && request.getFloor() <= floor;
        };
    }
}
