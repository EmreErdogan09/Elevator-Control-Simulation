package elevator.strategy;

import elevator.core.Elevator;
import elevator.model.Direction;
import elevator.model.Request;
import elevator.testutil.FakeElevator;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DispatchStrategyTest {

    private static final List<DispatchStrategy> ALL = List.of(
            new NearestElevatorStrategy(), new DirectionAwareStrategy(), new WorkloadAwareStrategy());

    // ------------------------------------------------------------ rules every strategy follows

    @Test
    void everyStrategySkipsUnavailableElevators() {
        FakeElevator broken = new FakeElevator(1).at(5, Direction.NONE).unavailable();
        FakeElevator far = new FakeElevator(2).at(0, Direction.NONE);
        Request call = Request.external(5, Direction.UP);

        for (DispatchStrategy strategy : ALL) {
            assertSame(far, strategy.selectElevator(List.of(broken, far), call), strategy.getName());
        }
    }

    @Test
    void everyStrategyReturnsNullWhenNoElevatorIsAvailable() {
        List<Elevator> elevators = List.of(new FakeElevator(1).unavailable(), new FakeElevator(2).unavailable());

        for (DispatchStrategy strategy : ALL) {
            assertNull(strategy.selectElevator(elevators, Request.external(3, Direction.UP)), strategy.getName());
            assertNull(strategy.selectElevator(List.of(), Request.external(3, Direction.UP)), strategy.getName());
        }
    }

    @Test
    void namesMatchTheCliCommand() {
        assertEquals(List.of("nearest", "direction", "workload"),
                ALL.stream().map(DispatchStrategy::getName).toList());
    }

    // ------------------------------------------------------------ nearest

    @Test
    void nearestPicksTheClosestElevator() {
        FakeElevator e1 = new FakeElevator(1).at(0, Direction.NONE);
        FakeElevator e2 = new FakeElevator(2).at(6, Direction.UP);
        FakeElevator e3 = new FakeElevator(3).at(9, Direction.NONE);

        assertSame(e2, new NearestElevatorStrategy()
                .selectElevator(List.of(e1, e2, e3), Request.external(5, Direction.DOWN)));
    }

    @Test
    void nearestBreaksTiesByLowestId() {
        FakeElevator e1 = new FakeElevator(1).at(2, Direction.NONE);
        FakeElevator e2 = new FakeElevator(2).at(6, Direction.NONE);

        assertSame(e1, new NearestElevatorStrategy()
                .selectElevator(List.of(e2, e1), Request.external(4, Direction.UP)));
    }

    // ------------------------------------------------------------ direction aware

    @Test
    void directionPrefersAnElevatorAlreadyComingTheRightWay() {
        // e1 is closer but moving away; e2 is further but coming up towards floor 5.
        FakeElevator e1 = new FakeElevator(1).at(6, Direction.UP);
        FakeElevator e2 = new FakeElevator(2).at(2, Direction.UP);

        assertSame(e2, new DirectionAwareStrategy()
                .selectElevator(List.of(e1, e2), Request.external(5, Direction.UP)));
    }

    @Test
    void directionIgnoresAnElevatorGoingTheOtherWay() {
        // e1 passes floor 5 on its way up, but the passenger wants to go down.
        FakeElevator e1 = new FakeElevator(1).at(4, Direction.UP);
        FakeElevator e2 = new FakeElevator(2).at(0, Direction.NONE);

        assertSame(e2, new DirectionAwareStrategy()
                .selectElevator(List.of(e1, e2), Request.external(5, Direction.DOWN)));
    }

    @Test
    void directionCountsADownwardCarAboveTheFloorAsOnTheWay() {
        FakeElevator e1 = new FakeElevator(1).at(8, Direction.DOWN);
        FakeElevator e2 = new FakeElevator(2).at(1, Direction.UP);

        assertSame(e1, new DirectionAwareStrategy()
                .selectElevator(List.of(e1, e2), Request.external(4, Direction.DOWN)));
    }

    @Test
    void directionFallsBackToTheNearestWhenNoneIsOnTheWay() {
        FakeElevator e1 = new FakeElevator(1).at(9, Direction.UP);
        FakeElevator e2 = new FakeElevator(2).at(6, Direction.UP);

        assertSame(e2, new DirectionAwareStrategy()
                .selectElevator(List.of(e1, e2), Request.external(3, Direction.UP)));
    }

    // ------------------------------------------------------------ workload aware

    @Test
    void workloadPicksTheLeastBusyElevator() {
        FakeElevator busyButClose = new FakeElevator(1).at(5, Direction.NONE).withLoad(3);
        FakeElevator freeButFar = new FakeElevator(2).at(0, Direction.NONE).withLoad(1);

        assertSame(freeButFar, new WorkloadAwareStrategy()
                .selectElevator(List.of(busyButClose, freeButFar), Request.external(5, Direction.UP)));
    }

    @Test
    void workloadBreaksTiesByDistance() {
        FakeElevator e1 = new FakeElevator(1).at(0, Direction.NONE).withLoad(2);
        FakeElevator e2 = new FakeElevator(2).at(4, Direction.NONE).withLoad(2);

        assertSame(e2, new WorkloadAwareStrategy()
                .selectElevator(List.of(e1, e2), Request.external(5, Direction.UP)));
    }

    // ------------------------------------------------------------ factory

    @Test
    void factoryCreatesEveryStrategyByName() {
        assertInstanceOf(NearestElevatorStrategy.class, StrategyFactory.create("nearest"));
        assertInstanceOf(DirectionAwareStrategy.class, StrategyFactory.create("direction"));
        assertInstanceOf(WorkloadAwareStrategy.class, StrategyFactory.create("WORKLOAD"));
    }

    @Test
    void factoryRejectsUnknownNames() {
        assertThrows(IllegalArgumentException.class, () -> StrategyFactory.create("fastest"));
    }
}
