package elevator.strategy;

import elevator.core.Elevator;
import elevator.model.Request;

import java.util.Comparator;
import java.util.List;

/**
 * Strategy pattern: ConcreteStrategy. Spreads the work: sends the available
 * elevator with the fewest pending requests. Ties go to the nearest one, then
 * to the lowest id.
 */
public class WorkloadAwareStrategy implements DispatchStrategy {

    @Override
    public Elevator selectElevator(List<Elevator> elevators, Request request) {
        return elevators.stream()
                .filter(Elevator::isAvailable)
                .min(Comparator.comparingInt((Elevator e) -> e.getRequests().size())
                        .thenComparingInt(e -> Dispatch.distance(e, request))
                        .thenComparingInt(Elevator::getId))
                .orElse(null);
    }

    @Override
    public String getName() {
        return "workload";
    }
}
