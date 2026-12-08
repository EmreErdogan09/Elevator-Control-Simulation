package elevator.cli;

import elevator.model.Direction;

/**
 * One parsed CLI command. {@link CommandParser} turns a typed line into one
 * of these; {@code SimulationCLI} then runs it against the controller.
 * <p>
 * Every value here has already been checked (floor exists, elevator id is
 * valid, and so on), so the code that runs a command needs no checks.
 */
public sealed interface Command {

    /** {@code call <floor> up|down}: a floor panel button. */
    record Call(int floor, Direction direction) implements Command {
    }

    /** {@code select <elevator> <floor>}: a button inside a car. */
    record Select(int elevatorId, int floor) implements Command {
    }

    /** {@code strategy nearest|direction|workload}: swaps the dispatch algorithm. */
    record SetStrategy(String strategyName) implements Command {
    }

    /** {@code step [n]}: advances the simulation n ticks (default 1). */
    record Step(int ticks) implements Command {
    }

    /** {@code status}: prints every elevator and the active strategy. */
    record Status() implements Command {
    }

    /** {@code stats}: prints average/longest wait, floors travelled and completed requests. */
    record Stats() implements Command {
    }

    /** {@code maintenance <elevator> on|off}. */
    record Maintenance(int elevatorId, boolean on) implements Command {
    }

    /** {@code display on|off}: turns the floor and car displays on or off. */
    record Display(boolean on) implements Command {
    }

    /** {@code help}. */
    record Help() implements Command {
    }

    /** {@code exit}. */
    record Exit() implements Command {
    }
}
