package elevator.strategy;

import elevator.core.Elevator;
import elevator.model.Request;

import java.util.Comparator;
import java.util.List;

/**
 * Strategy pattern: ConcreteStrategy. Sends the available elevator that is
 * closest to the calling floor, whatever it is doing. Ties go to the lowest id.
 */
public class NearestElevatorStrategy implements DispatchStrategy {

    @Override
    public Elevator selectElevator(List<Elevator> elevators, Request request) {
        return elevators.stream()
                .filter(Elevator::isAvailable)
                .min(Comparator.comparingInt((Elevator e) -> Dispatch.distance(e, request))
                        .thenComparingInt(Elevator::getId))
                .orElse(null);
    }

    @Override
    public String getName() {
        return "nearest";
    }
}
