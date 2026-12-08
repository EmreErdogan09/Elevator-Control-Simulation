package elevator.mediator;

import elevator.model.Direction;

import java.util.Objects;

/**
 * Mediator pattern: Colleague. The up/down call buttons on one floor.
 * <p>
 * A pressed button lights up and the call goes to the mediator; the panel
 * never talks to an elevator. The light stays on until the mediator turns it
 * off when an elevator has served the call, so pressing a lit button again
 * does not send a second call.
 */
public class FloorPanel {

    private final int floor;
    private final int topFloor;
    private final ElevatorMediator mediator;
    private boolean upLight;
    private boolean downLight;

    /**
     * @param floor    the floor this panel is mounted on
     * @param topFloor the highest floor of the building (it has no up button)
     * @param mediator the controller calls are sent to
     */
    public FloorPanel(int floor, int topFloor, ElevatorMediator mediator) {
        if (floor < 0 || floor > topFloor) {
            throw new IllegalArgumentException("Floor " + floor + " is outside 0.." + topFloor);
        }
        this.floor = floor;
        this.topFloor = topFloor;
        this.mediator = Objects.requireNonNull(mediator, "mediator");
    }

    /**
     * Presses the up or down button.
     *
     * @return {@code true} if a new call was sent, {@code false} if the button was already lit
     * @throws IllegalArgumentException if this floor has no such button
     */
    public boolean press(Direction direction) {
        if (!hasButton(direction)) {
            throw new IllegalArgumentException("Floor " + floor + " has no " + direction + " button.");
        }
        if (isLightOn(direction)) {
            return false;
        }
        setLight(direction, true);
        mediator.requestElevator(floor, direction);
        return true;
    }

    /** Called by the mediator once an elevator has served the call. */
    public void turnOffLight(Direction direction) {
        if (hasButton(direction)) {
            setLight(direction, false);
        }
    }

    public boolean isLightOn(Direction direction) {
        return switch (direction) {
            case UP -> upLight;
            case DOWN -> downLight;
            case NONE -> false;
        };
    }

    /** The bottom floor has no down button and the top floor has no up button. */
    public boolean hasButton(Direction direction) {
        return switch (direction) {
            case UP -> floor < topFloor;
            case DOWN -> floor > 0;
            case NONE -> false;
        };
    }

    public int getFloor() {
        return floor;
    }

    private void setLight(Direction direction, boolean on) {
        if (direction == Direction.UP) {
            upLight = on;
        } else {
            downLight = on;
        }
    }
}
