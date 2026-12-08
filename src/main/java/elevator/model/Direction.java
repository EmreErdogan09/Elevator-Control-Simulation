package elevator.model;

/**
 * Travel direction of an elevator, or the direction requested at a floor panel.
 */
public enum Direction {
    UP,
    DOWN,
    /** Not moving, or no direction attached (e.g. an internal request). */
    NONE
}
