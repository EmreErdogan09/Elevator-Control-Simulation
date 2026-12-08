package elevator.model;

import java.util.Objects;

/**
 * An immutable request for an elevator to stop at a floor.
 * <p>
 * External requests come from a floor panel and carry the direction the
 * passenger wants to travel. Internal requests come from inside a car and
 * always carry {@link Direction#NONE}.
 */
public final class Request {

    private final int floor;
    private final Direction direction;
    private final RequestType type;

    public Request(int floor, Direction direction, RequestType type) {
        if (floor < 0) {
            throw new IllegalArgumentException("Floor cannot be negative: " + floor);
        }
        this.direction = Objects.requireNonNull(direction, "direction");
        this.type = Objects.requireNonNull(type, "type");
        if (type == RequestType.EXTERNAL && direction == Direction.NONE) {
            throw new IllegalArgumentException("An external request needs UP or DOWN");
        }
        if (type == RequestType.INTERNAL && direction != Direction.NONE) {
            throw new IllegalArgumentException("An internal request has no direction");
        }
        this.floor = floor;
    }

    /** A call made from a floor panel. */
    public static Request external(int floor, Direction direction) {
        return new Request(floor, direction, RequestType.EXTERNAL);
    }

    /** A floor button pressed inside a car. */
    public static Request internal(int floor) {
        return new Request(floor, Direction.NONE, RequestType.INTERNAL);
    }

    public int getFloor() {
        return floor;
    }

    public Direction getDirection() {
        return direction;
    }

    public RequestType getType() {
        return type;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Request other)) {
            return false;
        }
        return floor == other.floor && direction == other.direction && type == other.type;
    }

    @Override
    public int hashCode() {
        return Objects.hash(floor, direction, type);
    }

    @Override
    public String toString() {
        return type == RequestType.INTERNAL
                ? "Request[floor=" + floor + ", INTERNAL]"
                : "Request[floor=" + floor + ", " + direction + ", EXTERNAL]";
    }
}
