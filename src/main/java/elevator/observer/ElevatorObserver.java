package elevator.observer;

import elevator.core.Elevator;

/**
 * Observer pattern: the "Observer" role (pull model).
 * <p>
 * ConcreteObservers (Person 3): FloorDisplay, ElevatorPanelDisplay.
 */
public interface ElevatorObserver {

    /**
     * Called by the elevator after a change. Implementations only read the
     * elevator through its getters and must never change it.
     */
    void update(Elevator elevator);
}
