package elevator.observer;

import elevator.core.Elevator;

import java.io.PrintStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.StringJoiner;
import java.util.TreeMap;

/**
 * Observer pattern: ConcreteObserver. The display mounted on one floor.
 * <p>
 * It is attached to every elevator and remembers where each one is. To keep
 * the console readable it only prints when a change touches its own floor:
 * an elevator arrives at it, leaves it, or changes direction while there.
 * <pre>
 * [Floor 3] E1: 3 - | E2: 0 - | E3: 7 v
 * </pre>
 */
public class FloorDisplay implements ElevatorObserver {

    private final int floorNumber;
    private final PrintStream out;
    /** Elevator id to its last shown position, e.g. "5 ^". Sorted by id. */
    private final Map<Integer, String> positions = new TreeMap<>();
    private final Map<Integer, Integer> lastFloors = new HashMap<>();
    private boolean enabled = true;

    public FloorDisplay(int floorNumber) {
        this(floorNumber, System.out);
    }

    /** @param out where to print; tests pass their own stream */
    public FloorDisplay(int floorNumber, PrintStream out) {
        if (floorNumber < 0) {
            throw new IllegalArgumentException("Floor cannot be negative: " + floorNumber);
        }
        this.floorNumber = floorNumber;
        this.out = Objects.requireNonNull(out, "out");
    }

    @Override
    public void update(Elevator elevator) {
        int id = elevator.getId();
        int floor = elevator.getCurrentFloor();
        String position = floor + " " + DisplayFormat.arrow(elevator.getDirection());

        Integer previousFloor = lastFloors.put(id, floor);
        String previousPosition = positions.put(id, position);
        if (position.equals(previousPosition)) {
            return;
        }
        boolean touchesThisFloor = floor == floorNumber
                || (previousFloor != null && previousFloor == floorNumber);
        if (enabled && touchesThisFloor) {
            out.println(render());
        }
    }

    /** The current line of this display, even when printing is turned off. */
    public String render() {
        StringJoiner line = new StringJoiner(" | ", "[Floor " + floorNumber + "] ", "");
        positions.forEach((id, position) -> line.add("E" + id + ": " + position));
        return line.toString();
    }

    public int getFloorNumber() {
        return floorNumber;
    }

    /** Turned off by the CLI {@code display off} command. Positions are still tracked. */
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isEnabled() {
        return enabled;
    }
}
