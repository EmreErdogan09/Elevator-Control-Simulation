package elevator.strategy;

import elevator.core.Elevator;
import elevator.model.Request;

import java.util.List;

/**
 * Strategy pattern: the "Strategy" role. Decides which elevator answers an
 * external call. The controller (Context) can swap strategies at runtime.
 * <p>
 * ConcreteStrategies (Person 2): NearestElevatorStrategy,
 * DirectionAwareStrategy, WorkloadAwareStrategy.
 */
public interface DispatchStrategy {

    /**
     * Picks the elevator that should serve the request.
     * Elevators whose {@link Elevator#isAvailable()} is {@code false} must be skipped.
     *
     * @return the chosen elevator, or {@code null} if none is available
     */
    Elevator selectElevator(List<Elevator> elevators, Request request);

    /** Name used by the CLI {@code strategy} command, e.g. "nearest". */
    String getName();
}
