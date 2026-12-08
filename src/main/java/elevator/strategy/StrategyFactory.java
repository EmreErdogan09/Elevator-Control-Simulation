package elevator.strategy;

import java.util.Locale;

/**
 * Creates a {@link DispatchStrategy} from the name used by the CLI
 * {@code strategy} command ("nearest", "direction", "workload").
 */
public final class StrategyFactory {

    private StrategyFactory() {
    }

    /** @throws IllegalArgumentException if the name is not a known strategy */
    public static DispatchStrategy create(String name) {
        return switch (name.toLowerCase(Locale.ROOT)) {
            case "nearest" -> new NearestElevatorStrategy();
            case "direction" -> new DirectionAwareStrategy();
            case "workload" -> new WorkloadAwareStrategy();
            default -> throw new IllegalArgumentException("Unknown strategy '" + name + "'.");
        };
    }
}
