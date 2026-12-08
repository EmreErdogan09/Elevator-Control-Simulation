package elevator.observer;

/**
 * Observer pattern: the "Subject" role. Implemented by
 * {@link elevator.core.Elevator} (ConcreteSubject).
 */
public interface ElevatorSubject {

    void addObserver(ElevatorObserver observer);

    void removeObserver(ElevatorObserver observer);

    /** Must be called every time the elevator's state or floor changes. */
    void notifyObservers();
}
