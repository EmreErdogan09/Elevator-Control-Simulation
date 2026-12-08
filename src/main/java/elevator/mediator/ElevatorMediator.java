package elevator.mediator;

import elevator.core.Elevator;
import elevator.model.Direction;
import elevator.model.Request;

/**
 * Mediator pattern: the "Mediator" role. Floor panels and elevators never
 * talk to each other directly; they only talk to the mediator.
 * <p>
 * ConcreteMediator (Person 2): ElevatorController.
 * Colleagues: {@link Elevator} and FloorPanel.
 */
public interface ElevatorMediator {

    /**
     * Called by a floor panel when its up or down button is pressed.
     *
     * @param floor     the floor the call was made from
     * @param direction {@link Direction#UP} or {@link Direction#DOWN}
     */
    void requestElevator(int floor, Direction direction);

    /**
     * Called by an elevator exactly once when it has served a request
     * (doors opened and closed at the request's floor). The mediator then
     * turns off the matching floor panel light and retries pending requests.
     */
    void requestCompleted(Elevator elevator, Request request);
}
