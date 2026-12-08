package elevator.mediator;

import elevator.model.Direction;
import elevator.model.Request;
import elevator.strategy.NearestElevatorStrategy;
import elevator.strategy.WorkloadAwareStrategy;
import elevator.testutil.FakeElevator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ElevatorControllerTest {

    /** Floors 0-9, elevators 1-3, built as FakeElevators all at floor 0. */
    private ElevatorController controller;
    private FakeElevator e1;
    private FakeElevator e2;
    private FakeElevator e3;

    @BeforeEach
    void setUp() {
        controller = new ElevatorController(10, 3, new NearestElevatorStrategy(), FakeElevator::new);
        e1 = (FakeElevator) controller.getElevator(1);
        e2 = (FakeElevator) controller.getElevator(2);
        e3 = (FakeElevator) controller.getElevator(3);
    }

    // ------------------------------------------------------------ setup

    @Test
    void buildsElevatorsAndPanelsThatKnowTheController() {
        assertEquals(3, controller.getElevators().size());
        assertEquals(10, controller.getFloorCount());
        assertSame(controller, e1.getMediator());
        assertEquals(List.of(1, 2, 3), controller.getElevators().stream().map(e -> e.getId()).toList());
    }

    @Test
    void rejectsImpossibleBuildings() {
        assertThrows(IllegalArgumentException.class,
                () -> new ElevatorController(1, 3, new NearestElevatorStrategy(), FakeElevator::new));
        assertThrows(IllegalArgumentException.class,
                () -> new ElevatorController(10, 0, new NearestElevatorStrategy(), FakeElevator::new));
    }

    @Test
    void rejectsUnknownElevatorsAndFloors() {
        assertThrows(IllegalArgumentException.class, () -> controller.getElevator(4));
        assertThrows(IllegalArgumentException.class, () -> controller.getFloorPanel(10));
        assertThrows(IllegalArgumentException.class, () -> controller.selectFloor(1, -1));
    }

    // ------------------------------------------------------------ dispatching (mediator + strategy)

    @Test
    void floorCallGoesToTheElevatorChosenByTheStrategy() {
        e1.at(0, Direction.NONE);
        e2.at(6, Direction.NONE);
        e3.at(9, Direction.NONE);

        controller.callElevator(5, Direction.UP);

        assertEquals(List.of(Request.external(5, Direction.UP)), e2.getReceived());
        assertTrue(e1.getReceived().isEmpty());
        assertTrue(controller.getFloorPanel(5).isLightOn(Direction.UP));
    }

    @Test
    void swappingTheStrategyChangesWhoIsSent() {
        e1.at(5, Direction.NONE).withLoad(3);
        e2.at(0, Direction.NONE);
        e3.at(0, Direction.NONE).withLoad(1);

        controller.setStrategy(new WorkloadAwareStrategy());
        controller.callElevator(5, Direction.UP);

        assertEquals("workload", controller.getStrategy().getName());
        assertEquals(1, e2.getReceived().size());
        assertTrue(e1.getReceived().isEmpty());
    }

    @Test
    void sameCallTwiceIsDispatchedOnce() {
        controller.callElevator(4, Direction.DOWN);
        assertFalse(controller.callElevator(4, Direction.DOWN));
        controller.requestElevator(4, Direction.DOWN); // even when it skips the panel

        int total = e1.getReceived().size() + e2.getReceived().size() + e3.getReceived().size();
        assertEquals(1, total);
    }

    @Test
    void completedCallTurnsOffThePanelLight() {
        controller.callElevator(4, Direction.DOWN);

        controller.requestCompleted(e1, Request.external(4, Direction.DOWN));

        assertFalse(controller.getFloorPanel(4).isLightOn(Direction.DOWN));
        assertEquals(1, controller.getCompletedRequests());
    }

    @Test
    void callReportedTwiceIsCountedOnce() {
        controller.callElevator(4, Direction.DOWN);
        controller.step();

        controller.requestCompleted(e1, Request.external(4, Direction.DOWN));
        controller.requestCompleted(e1, Request.external(4, Direction.DOWN));

        assertEquals(1, controller.getCompletedRequests());
        assertEquals(1.0, controller.getAverageWaitTicks());
    }

    @Test
    void callStillInTheQueueIsNotServedByAnotherStop() {
        controller.callElevator(4, Direction.DOWN); // goes to e1 (all at floor 0, lowest id)
        assertEquals(1, e1.getReceived().size());

        // e1 reports another request at floor 4; the call is still in its queue, so it is not served yet.
        controller.requestCompleted(e1, Request.internal(4));
        assertTrue(controller.getFloorPanel(4).isLightOn(Direction.DOWN));
    }

    // ------------------------------------------------------------ pending calls

    @Test
    void callIsKeptPendingWhileNoElevatorIsAvailable() {
        controller.setMaintenance(1, true);
        controller.setMaintenance(2, true);
        controller.setMaintenance(3, true);

        controller.callElevator(7, Direction.DOWN);

        assertEquals(List.of(Request.external(7, Direction.DOWN)), controller.getPendingRequests());
        assertTrue(controller.getFloorPanel(7).isLightOn(Direction.DOWN));
    }

    @Test
    void pendingCallIsSentWhenAnElevatorLeavesMaintenance() {
        controller.setMaintenance(1, true);
        controller.setMaintenance(2, true);
        controller.setMaintenance(3, true);
        controller.callElevator(7, Direction.DOWN);

        controller.setMaintenance(2, false);

        assertTrue(controller.getPendingRequests().isEmpty());
        assertEquals(List.of(Request.external(7, Direction.DOWN)), e2.getReceived());
    }

    @Test
    void elevatorThatServesAtOnceDoesNotGetAPendingCallTwice() {
        ElevatorController building = new ElevatorController(10, 1, new NearestElevatorStrategy(),
                (id, mediator) -> new FakeElevator(id, mediator).servingImmediately());
        FakeElevator only = (FakeElevator) building.getElevator(1);
        building.setMaintenance(1, true);
        building.callElevator(3, Direction.UP);
        building.callElevator(5, Direction.UP);

        building.setMaintenance(1, false);

        assertEquals(List.of(Request.external(3, Direction.UP), Request.external(5, Direction.UP)),
                only.getReceived());
        assertTrue(building.getPendingRequests().isEmpty());
        assertEquals(2, building.getCompletedRequests());
    }

    // ------------------------------------------------------------ commands passed on to the elevators

    @Test
    void stepMovesEveryElevatorOnce() {
        controller.step();
        controller.step();

        assertEquals(2, controller.getTick());
        assertEquals(2, e1.getSteps());
        assertEquals(2, e3.getSteps());
    }

    @Test
    void selectFloorGoesToTheRightElevator() {
        controller.selectFloor(3, 8);

        assertEquals(List.of(8), e3.getSelectedFloors());
        assertTrue(e1.getSelectedFloors().isEmpty());
    }

    @Test
    void maintenanceIsPassedToTheElevator() {
        controller.setMaintenance(2, true);
        assertFalse(e2.isAvailable());

        controller.setMaintenance(2, false);
        assertTrue(e2.isAvailable());
    }

    // ------------------------------------------------------------ statistics

    @Test
    void waitingTimeIsMeasuredInTicks() {
        controller.callElevator(4, Direction.UP);   // made at tick 0
        controller.step();
        controller.callElevator(6, Direction.DOWN); // made at tick 1
        controller.step();
        controller.step();

        controller.requestCompleted(e1, Request.external(4, Direction.UP));   // waited 3
        controller.requestCompleted(e1, Request.external(6, Direction.DOWN)); // waited 2
        controller.requestCompleted(e1, Request.internal(9));                 // not a floor call

        assertEquals(3, controller.getCompletedRequests());
        assertEquals(2.5, controller.getAverageWaitTicks());
        assertEquals(3, controller.getLongestWaitTicks());
    }

    @Test
    void statisticsStartAtZero() {
        assertEquals(0, controller.getCompletedRequests());
        assertEquals(0.0, controller.getAverageWaitTicks());
        assertEquals(0, controller.getLongestWaitTicks());
    }
}
