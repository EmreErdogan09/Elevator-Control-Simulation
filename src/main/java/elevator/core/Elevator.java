package elevator.core;

import elevator.mediator.ElevatorMediator;
import elevator.model.Direction;
import elevator.model.Request;
import elevator.observer.ElevatorObserver;
import elevator.observer.ElevatorSubject;
import elevator.state.ElevatorState;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * One elevator car.
 * <ul>
 *   <li>State pattern: Context. Behaviour is forwarded to {@link ElevatorState}.</li>
 *   <li>Mediator pattern: Colleague. Reports finished requests to {@link ElevatorMediator}.</li>
 *   <li>Observer pattern: ConcreteSubject. Notifies {@link ElevatorObserver}s on every change.</li>
 * </ul>
 * SKELETON: signatures are fixed by the team; bodies marked TODO belong to Person 1.
 * Changing a public signature needs the agreement of all three members.
 */
public class Elevator implements ElevatorSubject {

    private final int id;
    private int currentFloor;
    private Direction direction;
    private ElevatorState state;
    private final List<Request> requests = new ArrayList<>();
    private final List<ElevatorObserver> observers = new ArrayList<>();
    private final ElevatorMediator mediator;

    /**
     * Creates an elevator waiting at floor 0.
     *
     * @param id       unique id shown in the CLI (1, 2, 3 ...)
     * @param mediator the controller this elevator reports to
     */
    public Elevator(int id, ElevatorMediator mediator) {
        this.id = id;
        this.mediator = Objects.requireNonNull(mediator, "mediator");
        this.currentFloor = 0;
        this.direction = Direction.NONE;
        // TODO (Person 1): this.state = new IdleState();
    }

    // ------------------------------------------------------------ requests

    /** Gives a request to this elevator. Forwards to {@code state.handleRequest}. */
    public void addRequest(Request request) {
        throw new UnsupportedOperationException("TODO (Person 1)");
    }

    /** A floor button pressed inside the car: creates an INTERNAL request. */
    public void selectFloor(int floor) {
        throw new UnsupportedOperationException("TODO (Person 1)");
    }

    /** Next target: nearest in the current direction, else the nearest overall. */
    public Request getNextRequest() {
        throw new UnsupportedOperationException("TODO (Person 1)");
    }

    /** Removes the request at the current floor and calls {@code mediator.requestCompleted}. */
    public void completeRequest() {
        throw new UnsupportedOperationException("TODO (Person 1)");
    }

    // ------------------------------------------------------------ behaviour (delegates to state)

    /** One simulation tick. Forwards to {@code state.move(this)}. */
    public void step() {
        throw new UnsupportedOperationException("TODO (Person 1)");
    }

    public void move() {
        throw new UnsupportedOperationException("TODO (Person 1)");
    }

    public void openDoor() {
        throw new UnsupportedOperationException("TODO (Person 1)");
    }

    public void closeDoor() {
        throw new UnsupportedOperationException("TODO (Person 1)");
    }

    /** Changes state and must call {@link #notifyObservers()}. Used by the state classes. */
    public void setState(ElevatorState state) {
        throw new UnsupportedOperationException("TODO (Person 1)");
    }

    public void enterMaintenance() {
        throw new UnsupportedOperationException("TODO (Person 1)");
    }

    public void exitMaintenance() {
        throw new UnsupportedOperationException("TODO (Person 1)");
    }

    /** {@code false} only while in maintenance. */
    public boolean isAvailable() {
        throw new UnsupportedOperationException("TODO (Person 1)");
    }

    // ------------------------------------------------------------ used by the state classes

    /**
     * Moves the car to a floor. Only the state classes should call this.
     * Must call {@link #notifyObservers()}.
     */
    public void setCurrentFloor(int floor) {
        throw new UnsupportedOperationException("TODO (Person 1)");
    }

    /** Only the state classes should call this. */
    public void setDirection(Direction direction) {
        this.direction = Objects.requireNonNull(direction, "direction");
    }

    // ------------------------------------------------------------ getters

    public int getId() {
        return id;
    }

    public int getCurrentFloor() {
        return currentFloor;
    }

    public Direction getDirection() {
        return direction;
    }

    public ElevatorState getState() {
        return state;
    }

    /** Read-only copy of the pending requests. */
    public List<Request> getRequests() {
        return List.copyOf(requests);
    }

    public ElevatorMediator getMediator() {
        return mediator;
    }

    // ------------------------------------------------------------ observer (subject side)

    @Override
    public void addObserver(ElevatorObserver observer) {
        observers.add(Objects.requireNonNull(observer, "observer"));
    }

    @Override
    public void removeObserver(ElevatorObserver observer) {
        observers.remove(observer);
    }

    @Override
    public void notifyObservers() {
        for (ElevatorObserver observer : List.copyOf(observers)) {
            observer.update(this);
        }
    }
}
