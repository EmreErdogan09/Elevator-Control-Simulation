package elevator.mediator;

import elevator.core.Elevator;
import elevator.model.Direction;
import elevator.model.Request;
import elevator.strategy.DirectionAwareStrategy;
import elevator.strategy.NearestElevatorStrategy;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The controller together with the real Elevator and its states. */
class ElevatorControllerIntegrationTest {

    /** Floors 0-9, real elevators. */
    private static ElevatorController building(int elevatorCount) {
        return new ElevatorController(10, elevatorCount, new NearestElevatorStrategy());
    }

    private static void run(ElevatorController controller, int ticks) {
        for (int i = 0; i < ticks; i++) {
            controller.step();
        }
    }

    private static String state(Elevator elevator) {
        return elevator.getState().getName();
    }

    @Test
    void floorCallIsServedAndItsLightTurnedOff() {
        ElevatorController controller = building(1);

        controller.callElevator(3, Direction.UP);
        run(controller, 10);

        Elevator elevator = controller.getElevator(1);
        assertEquals(3, elevator.getCurrentFloor());
        assertEquals("IDLE", state(elevator));
        assertFalse(controller.getFloorPanel(3).isLightOn(Direction.UP));
        assertEquals(1, controller.getCompletedRequests());
        assertTrue(controller.getLongestWaitTicks() > 0);
        assertTrue(controller.callElevator(3, Direction.UP), "a new call is possible again");
    }

    @Test
    void callIsGoneToTheNearestRealElevator() {
        ElevatorController controller = building(2);
        controller.selectFloor(2, 8);
        run(controller, 15);                       // elevator 2 now waits at floor 8

        controller.callElevator(7, Direction.DOWN);
        run(controller, 10);

        assertEquals(7, controller.getElevator(2).getCurrentFloor());
        assertEquals(0, controller.getElevator(1).getCurrentFloor());
        assertFalse(controller.getFloorPanel(7).isLightOn(Direction.DOWN));
    }

    @Test
    void callForAFloorTheCarIsAlreadyGoingToIsServedWithIt() {
        // The elevator keeps one request per floor, so the call is not queued.
        ElevatorController controller = building(1);
        controller.selectFloor(1, 5);
        controller.callElevator(5, Direction.UP);

        run(controller, 15);

        assertEquals(5, controller.getElevator(1).getCurrentFloor());
        assertFalse(controller.getFloorPanel(5).isLightOn(Direction.UP));
        assertEquals(2, controller.getCompletedRequests());
        assertTrue(controller.callElevator(5, Direction.UP), "the button works again");
    }

    @Test
    void bothCallsOnOneFloorAreServedByOneStop() {
        ElevatorController controller = building(1);
        controller.callElevator(4, Direction.UP);
        controller.callElevator(4, Direction.DOWN);

        run(controller, 15);

        assertFalse(controller.getFloorPanel(4).isLightOn(Direction.UP));
        assertFalse(controller.getFloorPanel(4).isLightOn(Direction.DOWN));
        assertEquals(2, controller.getCompletedRequests());
    }

    @Test
    void callAtAFloorWhereTheDoorIsOpenIsServedAtOnce() {
        ElevatorController controller = building(1);
        controller.selectFloor(1, 2);
        run(controller, 2);
        assertEquals("DOOR_OPEN", state(controller.getElevator(1)));

        controller.callElevator(2, Direction.UP);

        assertFalse(controller.getFloorPanel(2).isLightOn(Direction.UP));
        assertEquals(0, controller.getLongestWaitTicks());
    }

    @Test
    void callWaitsWhileEveryElevatorIsInMaintenance() {
        ElevatorController controller = building(2);
        controller.setMaintenance(1, true);
        controller.setMaintenance(2, true);

        controller.callElevator(6, Direction.DOWN);
        run(controller, 5);
        assertEquals(List.of(Request.external(6, Direction.DOWN)), controller.getPendingRequests());

        controller.setMaintenance(2, false);
        run(controller, 15);

        assertTrue(controller.getPendingRequests().isEmpty());
        assertEquals(6, controller.getElevator(2).getCurrentFloor());
        assertFalse(controller.getFloorPanel(6).isLightOn(Direction.DOWN));
    }

    @Test
    void directionStrategyWorksWithRealElevators() {
        ElevatorController controller = building(2);
        controller.setStrategy(new DirectionAwareStrategy());
        controller.selectFloor(1, 9);
        run(controller, 2);                        // elevator 1 is moving up

        controller.callElevator(6, Direction.UP);  // on elevator 1's way up
        run(controller, 20);

        assertFalse(controller.getFloorPanel(6).isLightOn(Direction.UP));
        assertEquals(0, controller.getElevator(2).getCurrentFloor(), "elevator 2 was not needed");
    }
}
