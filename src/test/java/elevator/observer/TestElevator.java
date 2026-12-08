package elevator.observer;

import elevator.core.Elevator;
import elevator.mediator.ElevatorMediator;
import elevator.model.Direction;
import elevator.model.Request;
import elevator.state.ElevatorState;

import java.util.ArrayList;
import java.util.List;

/**
 * Test double: an Elevator whose floor, state and requests can be set
 * directly, so the displays can be tested before Person 1's code exists.
 */
class TestElevator extends Elevator {

    static final ElevatorMediator NO_OP_MEDIATOR = new ElevatorMediator() {
        @Override
        public void requestElevator(int floor, Direction direction) {
        }

        @Override
        public void requestCompleted(Elevator elevator, Request request) {
        }
    };

    private int floor;
    private ElevatorState state;
    private final List<Request> requests = new ArrayList<>();

    TestElevator(int id) {
        super(id, NO_OP_MEDIATOR);
    }

    /** Moves the car and notifies observers, like the real one will. */
    TestElevator at(int floor, Direction direction) {
        this.floor = floor;
        setDirection(direction);
        notifyObservers();
        return this;
    }

    TestElevator inState(String name) {
        this.state = new NamedState(name);
        return this;
    }

    TestElevator withTargets(int... floors) {
        requests.clear();
        for (int f : floors) {
            requests.add(Request.internal(f));
        }
        return this;
    }

    @Override
    public int getCurrentFloor() {
        return floor;
    }

    @Override
    public ElevatorState getState() {
        return state;
    }

    @Override
    public List<Request> getRequests() {
        return List.copyOf(requests);
    }

    /** A state that only has a name; its behaviour is not used by the displays. */
    private record NamedState(String name) implements ElevatorState {
        @Override
        public void handleRequest(Elevator elevator, Request request) {
        }

        @Override
        public void move(Elevator elevator) {
        }

        @Override
        public void openDoor(Elevator elevator) {
        }

        @Override
        public void closeDoor(Elevator elevator) {
        }

        @Override
        public String getName() {
            return name;
        }
    }
}
