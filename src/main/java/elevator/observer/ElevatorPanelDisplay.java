package elevator.observer;

import elevator.core.Elevator;
import elevator.model.Request;

import java.io.PrintStream;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Observer pattern: ConcreteObserver. The screen inside one elevator car.
 * <p>
 * It is attached to its own elevator only, ignores updates from any other
 * elevator, and prints a line only when something it shows has changed.
 * <pre>
 * [Elevator 2] Floor 4 v DOOR_OPEN | Targets: [1, 0]
 * </pre>
 */
public class ElevatorPanelDisplay implements ElevatorObserver {

    private final int elevatorId;
    private final PrintStream out;
    private String lastLine;
    private boolean enabled = true;

    public ElevatorPanelDisplay(int elevatorId) {
        this(elevatorId, System.out);
    }

    /** @param out where to print; tests pass their own stream */
    public ElevatorPanelDisplay(int elevatorId, PrintStream out) {
        this.elevatorId = elevatorId;
        this.out = Objects.requireNonNull(out, "out");
    }

    @Override
    public void update(Elevator elevator) {
        if (elevator.getId() != elevatorId) {
            return;
        }
        String line = render(elevator);
        if (line.equals(lastLine)) {
            return;
        }
        lastLine = line;
        if (enabled) {
            out.println(line);
        }
    }

    /** Builds the line for the given elevator without printing it. */
    public String render(Elevator elevator) {
        String targets = elevator.getRequests().stream()
                .map(Request::getFloor)
                .map(String::valueOf)
                .collect(Collectors.joining(", ", "[", "]"));
        return "[Elevator " + elevator.getId() + "] Floor " + elevator.getCurrentFloor()
                + " " + DisplayFormat.arrow(elevator.getDirection())
                + " " + DisplayFormat.stateName(elevator)
                + " | Targets: " + targets;
    }

    /** The last line this display showed, or {@code null} before the first update. */
    public String getLastLine() {
        return lastLine;
    }

    public int getElevatorId() {
        return elevatorId;
    }

    /** Turned off by the CLI {@code display off} command. The last line is still tracked. */
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isEnabled() {
        return enabled;
    }
}
