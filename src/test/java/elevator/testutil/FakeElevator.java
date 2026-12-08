package elevator.testutil;

import elevator.core.Elevator;
import elevator.mediator.ElevatorMediator;
import elevator.model.Direction;
import elevator.model.Request;

import java.util.ArrayList;
import java.util.List;

/**
 * Test double: an Elevator whose floor, direction, load and availability can
 * be set directly, and which records the calls it receives. Lets the
 * strategies and the controller be tested before Person 1's code exists.
 */
public class FakeElevator extends Elevator {

    public static final ElevatorMediator NO_OP_MEDIATOR = new ElevatorMediator() {
        @Override
        public void requestElevator(int floor, Direction direction) {
        }

        @Override
        public void requestCompleted(Elevator elevator, Request request) {
        }
    };

    private int floor;
    private boolean available = true;
    /** When set, every request is reported as served as soon as it arrives. */
    private boolean servesImmediately;
    private final List<Request> requests = new ArrayList<>();
    private final List<Request> received = new ArrayList<>();
    private final List<Integer> selectedFloors = new ArrayList<>();
    private int steps;

    public FakeElevator(int id) {
        this(id, NO_OP_MEDIATOR);
    }

    public FakeElevator(int id, ElevatorMediator mediator) {
        super(id, mediator);
    }

    // ------------------------------------------------------------ setup helpers

    public FakeElevator at(int floor, Direction direction) {
        this.floor = floor;
        setDirection(direction);
        return this;
    }

    /** Gives the elevator {@code count} internal requests, to simulate a workload. */
    public FakeElevator withLoad(int count) {
        for (int i = 0; i < count; i++) {
            requests.add(Request.internal(i));
        }
        return this;
    }

    public FakeElevator unavailable() {
        available = false;
        return this;
    }

    public FakeElevator servingImmediately() {
        servesImmediately = true;
        return this;
    }

    // ------------------------------------------------------------ recorded calls

    /** Requests received through {@link #addRequest}, oldest first. */
    public List<Request> getReceived() {
        return List.copyOf(received);
    }

    public List<Integer> getSelectedFloors() {
        return List.copyOf(selectedFloors);
    }

    public int getSteps() {
        return steps;
    }

    // ------------------------------------------------------------ overrides

    @Override
    public void addRequest(Request request) {
        received.add(request);
        if (servesImmediately) {
            getMediator().requestCompleted(this, request);
        } else {
            requests.add(request);
        }
    }

    @Override
    public void selectFloor(int floor) {
        selectedFloors.add(floor);
    }

    @Override
    public void step() {
        steps++;
    }

    @Override
    public void enterMaintenance() {
        available = false;
    }

    @Override
    public void exitMaintenance() {
        available = true;
    }

    @Override
    public boolean isAvailable() {
        return available;
    }

    @Override
    public int getCurrentFloor() {
        return floor;
    }

    @Override
    public List<Request> getRequests() {
        return List.copyOf(requests);
    }
}
