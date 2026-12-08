package elevator.model;

/**
 * Where a request comes from.
 */
public enum RequestType {
    /** A floor button pressed inside an elevator car. */
    INTERNAL,
    /** An up/down call made from a floor panel. */
    EXTERNAL
}
