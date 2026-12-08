package elevator.state;

import elevator.core.Elevator;
import elevator.model.Request;

/**
 * State pattern: the "State" role. {@link Elevator} is the Context and
 * forwards every behaviour call to its current state.
 * <p>
 * Concrete states (Person 1): IdleState, MovingUpState, MovingDownState,
 * DoorOpenState, MaintenanceState. The expected behaviour of each method in
 * each state is listed in the "Durum davranış tablosu" of the team plan.
 */
public interface ElevatorState {

    /** A new request has been given to this elevator. */
    void handleRequest(Elevator elevator, Request request);

    /** One simulation tick: move a floor, count down the door timer, etc. */
    void move(Elevator elevator);

    void openDoor(Elevator elevator);

    void closeDoor(Elevator elevator);

    /** Short display name, e.g. "IDLE", "MOVING_UP", "DOOR_OPEN". */
    String getName();
}
