package elevator.strategy;

import elevator.core.Elevator;
import elevator.model.Request;

import java.util.Comparator;
import java.util.List;

/**
 * Strategy pattern: ConcreteStrategy. Prefers elevators that can serve the
 * call without turning around: idle ones, or ones already moving towards the
 * floor in the passenger's direction. Among those the nearest wins. If no
 * elevator is on the way, falls back to the nearest available one.
 */
public class DirectionAwareStrategy implements DispatchStrategy {

    @Override
    public Elevator selectElevator(List<Elevator> elevators, Request request) {
        // false sorts before true, so elevators on the way come first.
        return elevators.stream()
                .filter(Elevator::isAvailable)
                .min(Comparator.comparing((Elevator e) -> !Dispatch.isOnTheWay(e, request))
                        .thenComparingInt(e -> Dispatch.distance(e, request))
                        .thenComparingInt(Elevator::getId))
                .orElse(null);
    }

    @Override
    public String getName() {
        return "direction";
    }
}
