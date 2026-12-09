package elevator.core;

import elevator.mediator.ElevatorMediator;
import elevator.model.Direction;
import elevator.model.Request;
import elevator.model.RequestType;
import elevator.observer.ElevatorObserver;
import elevator.observer.ElevatorSubject;
import elevator.state.ElevatorState;
import elevator.state.IdleState;
import elevator.state.MaintenanceState;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * One elevator car.
 * <ul>
 *   <li>State pattern: Context. Behaviour is forwarded to {@link ElevatorState}.</li>
 *   <li>Mediator pattern: Colleague. Reports finished requests to {@link ElevatorMediator}.</li>
 *   <li>Observer pattern: ConcreteSubject. Notifies {@link ElevatorObserver}s on every change.</li>
 * </ul>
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
        this.state = new IdleState();
    }

    // ------------------------------------------------------------ requests

    /** Gives a request to this elevator. Forwards to {@code state.handleRequest}. */
    public void addRequest(Request request) {
        state.handleRequest(this, Objects.requireNonNull(request, "request"));
    }

    /** Used by accepting states to queue a request, keeping at most one request per floor. */
    public void enqueueRequest(Request request) {
        Objects.requireNonNull(request, "request");
        if (requests.stream().noneMatch(pending -> pending.getFloor() == request.getFloor())) {
            requests.add(request);
            notifyObservers();
        }
    }

    /** A floor button pressed inside the car: creates an INTERNAL request. */
    public void selectFloor(int floor) {
        addRequest(Request.internal(floor));
    }

    /** Next target: nearest in the current direction, else nearest overall; null if empty. */
    public Request getNextRequest() {
        Comparator<Request> byDistance = Comparator.comparingInt(
                request -> Math.abs(request.getFloor() - currentFloor));
        return requests.stream()
                .filter(request -> switch (direction) {
                    case UP -> request.getFloor() >= currentFloor;
                    case DOWN -> request.getFloor() <= currentFloor;
                    case NONE -> true;
                })
                .min(byDistance)
                .orElseGet(() -> requests.stream().min(byDistance).orElse(null));
    }

    /** Removes the request at the current floor and calls {@code mediator.requestCompleted}. */
    public void completeRequest() {
        Request completed = requests.stream()
                .filter(request -> request.getFloor() == currentFloor)
                .findFirst().orElse(null);
        if (completed != null) {
            requests.remove(completed);
            notifyObservers();
            mediator.requestCompleted(this, completed);
        }
    }

    /**
     * Removes every floor call (EXTERNAL request) from the queue and returns them,
     * so the controller can give them to another elevator. Passengers' own
     * destinations (INTERNAL requests) stay with this car. Used when the car
     * goes into maintenance.
     */
    public List<Request> releaseExternalRequests() {
        List<Request> released = requests.stream()
                .filter(request -> request.getType() == RequestType.EXTERNAL)
                .toList();
        if (!released.isEmpty()) {
            requests.removeAll(released);
            notifyObservers();
        }
        return released;
    }

    // ------------------------------------------------------------ behaviour (delegates to state)

    /** One simulation tick. Forwards to {@code state.move(this)}. */
    public void step() {
        state.move(this);
    }

    /** Delegates movement to the current state, just like {@link #step()}. */
    public void move() {
        state.move(this);
    }

    /** Asks the current state to open the door. */
    public void openDoor() {
        state.openDoor(this);
    }

    /** Asks the current state to close the door. */
    public void closeDoor() {
        state.closeDoor(this);
    }

    /** Changes state and must call {@link #notifyObservers()}. Used by the state classes. */
    public void setState(ElevatorState state) {
        this.state = Objects.requireNonNull(state, "state");
        notifyObservers();
    }

    /** Stops the car in maintenance, preserving requests already accepted. */
    public void enterMaintenance() {
        setDirection(Direction.NONE);
        setState(new MaintenanceState());
    }

    /** Returns to idle; the next tick resumes any pending requests. */
    public void exitMaintenance() {
        setDirection(Direction.NONE);
        setState(new IdleState());
    }

    /** {@code false} only while in maintenance. */
    public boolean isAvailable() {
        return !(state instanceof MaintenanceState);
    }

    // ------------------------------------------------------------ used by the state classes

    /**
     * Moves the car to a floor. Only the state classes should call this.
     * Must call {@link #notifyObservers()}.
     */
    public void setCurrentFloor(int floor) {
        if (floor < 0) {
            throw new IllegalArgumentException("Floor cannot be negative: " + floor);
        }
        if (currentFloor != floor) {
            currentFloor = floor;
            notifyObservers();
        }
    }

    /** Only the state classes should call this. */
    public void setDirection(Direction direction) {
        this.direction = Objects.requireNonNull(direction, "direction");
    }

    // ------------------------------------------------------------ getters

    /** Returns the car's identifier. */
    public int getId() {
        return id;
    }

    /** Returns the car's current floor. */
    public int getCurrentFloor() {
        return currentFloor;
    }

    /** Returns the current travel direction. */
    public Direction getDirection() {
        return direction;
    }

    /** Returns the state handling this car's behaviour. */
    public ElevatorState getState() {
        return state;
    }

    /** Read-only copy of the pending requests. */
    public List<Request> getRequests() {
        return List.copyOf(requests);
    }

    /** Returns the controller receiving completion notifications. */
    public ElevatorMediator getMediator() {
        return mediator;
    }

    // ------------------------------------------------------------ observer (subject side)

    /** Registers an observer for this car's changes. */
    @Override
    public void addObserver(ElevatorObserver observer) {
        observers.add(Objects.requireNonNull(observer, "observer"));
    }

    /** Unregisters an observer. */
    @Override
    public void removeObserver(ElevatorObserver observer) {
        observers.remove(observer);
    }

    /** Notifies a snapshot, allowing observers to unsubscribe during an update. */
    @Override
    public void notifyObservers() {
        for (ElevatorObserver observer : List.copyOf(observers)) {
            observer.update(this);
        }
    }
}
