package elevator.core;

import elevator.mediator.ElevatorMediator;
import elevator.model.Direction;
import elevator.model.Request;
import elevator.model.RequestType;
import elevator.state.ElevatorState;
import elevator.state.IdleState;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ElevatorTest {

    private final RecordingMediator mediator = new RecordingMediator();
    private final Elevator elevator = new Elevator(1, mediator);

    @Test
    void startsIdleAtGroundFloor() {
        assertEquals(1, elevator.getId());
        assertEquals(0, elevator.getCurrentFloor());
        assertEquals(Direction.NONE, elevator.getDirection());
        assertInstanceOf(IdleState.class, elevator.getState());
        assertTrue(elevator.getRequests().isEmpty());
        assertNull(elevator.getNextRequest());
        assertTrue(elevator.isAvailable());
        assertSame(mediator, elevator.getMediator());
    }

    @Test
    void requestsAreAnImmutableSnapshot() {
        elevator.selectFloor(3);
        List<Request> snapshot = elevator.getRequests();

        assertThrows(UnsupportedOperationException.class, () -> snapshot.add(Request.internal(4)));
        assertThrows(UnsupportedOperationException.class, snapshot::clear);
        elevator.selectFloor(5);

        assertEquals(List.of(Request.internal(3)), snapshot);
        assertEquals(List.of(Request.internal(3), Request.internal(5)), elevator.getRequests());
    }

    @Test
    void onlyOneRequestPerFloorIsQueuedRegardlessOfTypeOrDirection() {
        Request first = Request.external(4, Direction.UP);
        elevator.addRequest(first);
        elevator.addRequest(Request.external(4, Direction.DOWN));
        elevator.selectFloor(4);

        assertEquals(List.of(first), elevator.getRequests());
    }

    @Test
    void requestsAndInternalSelectionsAreHandledByTheState() {
        RecordingState state = new RecordingState();
        elevator.setState(state);
        Request external = Request.external(5, Direction.DOWN);

        elevator.addRequest(external);
        assertSame(external, state.lastRequest);
        elevator.selectFloor(2);

        assertSame(elevator, state.context);
        assertEquals(Request.internal(2), state.lastRequest);
        assertEquals(RequestType.INTERNAL, state.lastRequest.getType());
        assertTrue(elevator.getRequests().isEmpty(), "Only an accepting state may queue a request");
    }

    @Test
    void behaviourIsDelegatedToTheCurrentState() {
        RecordingState state = new RecordingState();
        elevator.setState(state);

        elevator.step();
        elevator.move();
        elevator.openDoor();
        elevator.closeDoor();

        assertEquals(2, state.moves);
        assertEquals(1, state.opens);
        assertEquals(1, state.closes);
        assertSame(elevator, state.context);
    }

    @ParameterizedTest
    @CsvSource({
            "3, UP, 5, 1, 5",
            "4, DOWN, 1, 5, 1",
            "3, NONE, 8, 1, 1",
            "7, UP, 1, 5, 5",
            "0, DOWN, 5, 2, 2",
            "3, UP, 7, 4, 4",
            "6, DOWN, 1, 4, 4"
    })
    void nextTargetPrefersTheNearestFloorInTheCurrentDirection(
            int floor, Direction direction, int first, int second, int expected) {
        elevator.setCurrentFloor(floor);
        elevator.selectFloor(first);
        elevator.selectFloor(second);
        elevator.setDirection(direction);

        assertEquals(expected, elevator.getNextRequest().getFloor());
        assertEquals(2, elevator.getRequests().size(), "Selecting a target must not remove it");
    }

    @Test
    void completionOnlyRemovesTheCurrentFloorAndReportsItOnce() {
        Request request = Request.external(2, Direction.DOWN);
        elevator.addRequest(request);
        elevator.selectFloor(5);
        elevator.completeRequest();
        assertTrue(mediator.completed.isEmpty());

        elevator.setCurrentFloor(2);
        elevator.completeRequest();
        elevator.completeRequest();

        assertEquals(List.of(request), mediator.completed);
        assertSame(request, mediator.completed.get(0));
        assertSame(elevator, mediator.reportingElevator);
        assertEquals(List.of(Request.internal(5)), elevator.getRequests());
    }

    @Test
    void observersSeeTheUpdatedFloorAndState() {
        List<Integer> floors = new ArrayList<>();
        List<ElevatorState> states = new ArrayList<>();
        elevator.addObserver(car -> {
            floors.add(car.getCurrentFloor());
            states.add(car.getState());
        });
        ElevatorState state = new RecordingState();

        elevator.setState(state);
        elevator.setCurrentFloor(1);

        assertEquals(List.of(0, 1), floors);
        assertEquals(List.of(state, state), states);
    }

    @Test
    void invalidInputDoesNotCorruptTheCar() {
        ElevatorState original = elevator.getState();
        assertThrows(NullPointerException.class, () -> elevator.addRequest(null));
        assertThrows(NullPointerException.class, () -> elevator.setState(null));
        assertThrows(NullPointerException.class, () -> elevator.setDirection(null));
        assertThrows(IllegalArgumentException.class, () -> elevator.selectFloor(-1));
        assertThrows(IllegalArgumentException.class, () -> elevator.setCurrentFloor(-1));

        assertSame(original, elevator.getState());
        assertEquals(0, elevator.getCurrentFloor());
        assertTrue(elevator.getRequests().isEmpty());
    }

    private static class RecordingMediator implements ElevatorMediator {
        final List<Request> completed = new ArrayList<>();
        Elevator reportingElevator;

        @Override
        public void requestElevator(int floor, Direction direction) {
        }

        @Override
        public void requestCompleted(Elevator elevator, Request request) {
            reportingElevator = elevator;
            completed.add(request);
        }
    }

    private static class RecordingState implements ElevatorState {
        Elevator context;
        Request lastRequest;
        int moves;
        int opens;
        int closes;

        @Override
        public void handleRequest(Elevator elevator, Request request) {
            context = elevator;
            lastRequest = request;
        }

        @Override
        public void move(Elevator elevator) {
            context = elevator;
            moves++;
        }

        @Override
        public void openDoor(Elevator elevator) {
            context = elevator;
            opens++;
        }

        @Override
        public void closeDoor(Elevator elevator) {
            context = elevator;
            closes++;
        }

        @Override
        public String getName() {
            return "RECORDING";
        }
    }

    @Test
    void releaseExternalRequestsKeepsPassengerDestinations() {
        elevator.addRequest(Request.external(5, Direction.UP));
        elevator.selectFloor(3);

        List<Request> released = elevator.releaseExternalRequests();

        assertEquals(List.of(Request.external(5, Direction.UP)), released);
        assertEquals(List.of(Request.internal(3)), elevator.getRequests());
    }

    @Test
    void releaseExternalRequestsWithNoFloorCallsReturnsNothing() {
        elevator.selectFloor(4);

        assertTrue(elevator.releaseExternalRequests().isEmpty());
        assertEquals(List.of(Request.internal(4)), elevator.getRequests());
    }
}
