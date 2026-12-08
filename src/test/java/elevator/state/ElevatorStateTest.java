package elevator.state;

import elevator.core.Elevator;
import elevator.mediator.ElevatorMediator;
import elevator.model.Direction;
import elevator.model.Request;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

import static org.junit.jupiter.api.Assertions.*;

class ElevatorStateTest {

    private final RecordingMediator mediator = new RecordingMediator();
    private final Elevator elevator = new Elevator(1, mediator);

    @ParameterizedTest
    @CsvSource({"5, MOVING_UP, UP", "1, MOVING_DOWN, DOWN", "3, DOOR_OPEN, NONE"})
    void idleChoosesTheStateFromTheTarget(int target, String state, Direction direction) {
        elevator.setCurrentFloor(3);

        elevator.selectFloor(target);

        assertEquals(state, elevator.getState().getName());
        assertEquals(direction, elevator.getDirection());
        assertEquals(3, elevator.getCurrentFloor(), "Accepting a request must not move a floor");
    }

    @Test
    void idleStaysStillWithoutRequestsAndCanOpenItsDoor() {
        ElevatorState idle = elevator.getState();
        elevator.step();
        elevator.closeDoor();
        assertSame(idle, elevator.getState());
        assertEquals(0, elevator.getCurrentFloor());

        elevator.openDoor();
        assertInstanceOf(DoorOpenState.class, elevator.getState());
        elevator.step();
        elevator.step();

        assertInstanceOf(IdleState.class, elevator.getState());
        assertTrue(mediator.completed.isEmpty());
    }

    @Test
    void movingUpTravelsOneFloorPerTickAndStopsAtANewIntermediateRequest() {
        elevator.selectFloor(4);
        elevator.step();
        assertEquals(1, elevator.getCurrentFloor());
        assertInstanceOf(MovingUpState.class, elevator.getState());

        elevator.selectFloor(2);
        elevator.step();

        assertEquals(2, elevator.getCurrentFloor());
        assertInstanceOf(DoorOpenState.class, elevator.getState());
        assertTrue(mediator.completed.isEmpty(), "Arrival alone does not complete a request");
        assertEquals(2, elevator.getRequests().size());
    }

    @Test
    void movingDownTravelsOneFloorPerTickAndOpensOnArrival() {
        elevator.setCurrentFloor(5);
        elevator.selectFloor(2);
        for (int expected = 4; expected >= 2; expected--) {
            elevator.step();
            assertEquals(expected, elevator.getCurrentFloor());
        }

        assertInstanceOf(DoorOpenState.class, elevator.getState());
        assertEquals(Direction.DOWN, elevator.getDirection());
        assertTrue(mediator.completed.isEmpty());
    }

    @ParameterizedTest
    @CsvSource({"0, 3", "5, 2"})
    void doorCommandsAreIgnoredDuringTravel(int start, int target) {
        elevator.setCurrentFloor(start);
        elevator.selectFloor(target);
        ElevatorState travelling = elevator.getState();

        elevator.openDoor();
        elevator.closeDoor();

        assertSame(travelling, elevator.getState());
        assertEquals(start, elevator.getCurrentFloor());
        assertEquals(List.of(Request.internal(target)), elevator.getRequests());
    }

    @Test
    void currentFloorRequestOpensTheDoorWithoutMovementAndCompletesAfterTwoTicks() {
        Request request = Request.external(0, Direction.UP);
        elevator.addRequest(request);
        assertInstanceOf(DoorOpenState.class, elevator.getState());

        elevator.step();
        assertInstanceOf(DoorOpenState.class, elevator.getState());
        assertTrue(mediator.completed.isEmpty());
        elevator.step();

        assertInstanceOf(IdleState.class, elevator.getState());
        assertEquals(0, elevator.getCurrentFloor());
        assertEquals(Direction.NONE, elevator.getDirection());
        assertTrue(elevator.getRequests().isEmpty());
        assertEquals(List.of(request), mediator.completed);
        elevator.closeDoor();
        elevator.step();
        assertEquals(1, mediator.completed.size());
    }

    @Test
    void openDoorRestartsTheCountdown() {
        elevator.selectFloor(0);
        elevator.step();
        elevator.openDoor();

        elevator.step();
        assertInstanceOf(DoorOpenState.class, elevator.getState());
        assertTrue(mediator.completed.isEmpty());
        elevator.step();

        assertInstanceOf(IdleState.class, elevator.getState());
        assertEquals(1, mediator.completed.size());
    }

    @Test
    void openDoorIgnoresCurrentFloorRequestsAndQueuesOtherFloorsWithoutResettingTimer() {
        elevator.openDoor();
        elevator.step();
        elevator.selectFloor(0);
        elevator.addRequest(Request.external(0, Direction.UP));
        elevator.selectFloor(3);

        assertEquals(List.of(Request.internal(3)), elevator.getRequests());
        elevator.step();

        assertInstanceOf(MovingUpState.class, elevator.getState());
        assertEquals(0, elevator.getCurrentFloor());
        assertTrue(mediator.completed.isEmpty());
    }

    @Test
    void doorsCanBeClosedManuallyBeforeTheTimerExpires() {
        elevator.selectFloor(0);
        elevator.selectFloor(2);

        elevator.closeDoor();

        assertEquals(List.of(Request.internal(0)), mediator.completed);
        assertEquals(List.of(Request.internal(2)), elevator.getRequests());
        assertInstanceOf(MovingUpState.class, elevator.getState());
    }

    @Test
    void eachStopGetsAFreshTwoTickCountdown() {
        elevator.selectFloor(1);
        elevator.selectFloor(2);
        elevator.step();
        elevator.step();
        elevator.step();
        assertInstanceOf(MovingUpState.class, elevator.getState());

        elevator.step();
        assertInstanceOf(DoorOpenState.class, elevator.getState());
        elevator.step();
        assertInstanceOf(DoorOpenState.class, elevator.getState());
        assertEquals(1, mediator.completed.size());
        elevator.step();

        assertInstanceOf(IdleState.class, elevator.getState());
        assertEquals(List.of(Request.internal(1), Request.internal(2)), mediator.completed);
    }

    @Test
    void doorCountdownsAreIndependentBetweenCars() {
        Elevator other = new Elevator(2, mediator);
        elevator.selectFloor(0);
        other.selectFloor(0);
        elevator.step();
        other.step();
        elevator.step();

        assertInstanceOf(IdleState.class, elevator.getState());
        assertInstanceOf(DoorOpenState.class, other.getState());
        other.step();
        assertInstanceOf(IdleState.class, other.getState());
    }

    @Test
    void maintenanceRejectsNewRequestsAndFreezesTheCarWithoutLosingAcceptedRequests() {
        elevator.selectFloor(3);
        elevator.step();
        elevator.enterMaintenance();

        assertFalse(elevator.isAvailable());
        assertInstanceOf(MaintenanceState.class, elevator.getState());
        assertEquals(Direction.NONE, elevator.getDirection());
        assertThrows(IllegalStateException.class, () -> elevator.selectFloor(5));
        assertThrows(IllegalStateException.class,
                () -> elevator.addRequest(Request.external(4, Direction.UP)));
        elevator.openDoor();
        elevator.closeDoor();
        for (int tick = 0; tick < 5; tick++) {
            elevator.step();
        }
        assertEquals(1, elevator.getCurrentFloor());
        assertInstanceOf(MaintenanceState.class, elevator.getState());
        assertEquals(List.of(Request.internal(3)), elevator.getRequests());
        assertTrue(mediator.completed.isEmpty());

        elevator.exitMaintenance();
        assertTrue(elevator.isAvailable());
        assertInstanceOf(IdleState.class, elevator.getState());
        elevator.step();
        assertInstanceOf(MovingUpState.class, elevator.getState());
        assertEquals(1, elevator.getCurrentFloor(), "The idle tick only selects a direction");
        elevator.step();
        elevator.step();
        elevator.step();
        elevator.step();

        assertEquals(3, elevator.getCurrentFloor());
        assertInstanceOf(IdleState.class, elevator.getState());
        assertEquals(List.of(Request.internal(3)), mediator.completed);
    }

    @Test
    void maintenanceDuringAnOpenDoorDoesNotPrematurelyCompleteTheRequest() {
        elevator.selectFloor(0);
        elevator.step();
        elevator.enterMaintenance();
        elevator.step();
        assertTrue(mediator.completed.isEmpty());

        elevator.exitMaintenance();
        elevator.step();
        assertInstanceOf(DoorOpenState.class, elevator.getState());
        elevator.step();
        assertTrue(mediator.completed.isEmpty());
        elevator.step();

        assertEquals(List.of(Request.internal(0)), mediator.completed);
    }

    @Test
    void mixedRequestsContinueInTheSameDirectionBeforeReversing() {
        elevator.setCurrentFloor(3);
        elevator.selectFloor(5);
        elevator.selectFloor(1);
        elevator.selectFloor(4);
        elevator.selectFloor(7);

        int ticks = 0;
        while (!elevator.getRequests().isEmpty() && ticks < 50) {
            elevator.step();
            ticks++;
        }

        assertEquals(List.of(Request.internal(4), Request.internal(5),
                Request.internal(7), Request.internal(1)), mediator.completed);
        assertEquals(18, ticks, "Ten floor movements plus two door ticks at each of four stops");
        assertTrue(elevator.getRequests().isEmpty());
        assertEquals(1, elevator.getCurrentFloor());
        assertInstanceOf(IdleState.class, elevator.getState());
        assertEquals(Direction.NONE, elevator.getDirection());
    }

    @Test
    void aRequestAssignedDuringTheCompletionCallbackIsNotLost() {
        mediator.onCompletion = (car, request) -> {
            if (request.getFloor() == 0) {
                car.selectFloor(2);
            }
        };
        elevator.selectFloor(0);
        elevator.step();
        elevator.step();

        assertInstanceOf(MovingUpState.class, elevator.getState());
        assertEquals(List.of(Request.internal(2)), elevator.getRequests());
        for (int tick = 0; tick < 4; tick++) {
            elevator.step();
        }

        assertEquals(List.of(Request.internal(0), Request.internal(2)), mediator.completed);
        assertInstanceOf(IdleState.class, elevator.getState());
    }

    private static class RecordingMediator implements ElevatorMediator {
        final List<Request> completed = new ArrayList<>();
        BiConsumer<Elevator, Request> onCompletion = (car, request) -> { };

        @Override
        public void requestElevator(int floor, Direction direction) {
        }

        @Override
        public void requestCompleted(Elevator elevator, Request request) {
            completed.add(request);
            onCompletion.accept(elevator, request);
        }
    }
}
