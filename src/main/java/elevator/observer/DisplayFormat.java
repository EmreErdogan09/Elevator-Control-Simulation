package elevator.observer;

import elevator.core.Elevator;
import elevator.model.Direction;

/**
 * Formatting helpers shared by the displays. Plain ASCII is used on purpose
 * so the output looks the same in every terminal, including Windows cmd.
 */
final class DisplayFormat {

    private DisplayFormat() {
    }

    /** "^" for up, "v" for down, "-" when not moving. */
    static String arrow(Direction direction) {
        return switch (direction) {
            case UP -> "^";
            case DOWN -> "v";
            case NONE -> "-";
        };
    }

    /** The current state's name, or "-" while no state is set yet. */
    static String stateName(Elevator elevator) {
        return elevator.getState() == null ? "-" : elevator.getState().getName();
    }
}
