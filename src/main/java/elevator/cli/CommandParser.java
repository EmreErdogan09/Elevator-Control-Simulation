package elevator.cli;

import elevator.model.Direction;

import java.util.List;
import java.util.Locale;

/**
 * Turns one line typed by the user into a {@link Command}.
 * <p>
 * Parsing is kept apart from running the command so it can be tested
 * without a controller, elevators or a console. Any invalid input throws an
 * {@link IllegalArgumentException} whose message can be shown to the user
 * as it is; the CLI catches it and keeps running.
 */
public final class CommandParser {

    /** Names accepted by the {@code strategy} command. */
    public static final List<String> STRATEGIES = List.of("nearest", "direction", "workload");

    /** Upper limit for {@code step n}, so a typo cannot freeze the program. */
    public static final int MAX_STEPS = 1000;

    private static final String HELP = String.join(System.lineSeparator(),
            "Commands:",
            "  call <floor> up|down            press a floor panel button",
            "  select <elevator> <floor>       press a button inside an elevator",
            "  strategy nearest|direction|workload",
            "                                  change the dispatch algorithm",
            "  step [n]                        advance the simulation n ticks (default 1)",
            "  status                          show every elevator",
            "  stats                           show waiting times and floors travelled",
            "  maintenance <elevator> on|off   take an elevator out of / back into service",
            "  display on|off                  turn the floor and car displays on or off",
            "  help                            show this list",
            "  exit                            quit");

    private final int floorCount;
    private final int elevatorCount;

    /**
     * @param floorCount    floors are numbered 0 .. floorCount - 1
     * @param elevatorCount elevators are numbered 1 .. elevatorCount
     */
    public CommandParser(int floorCount, int elevatorCount) {
        if (floorCount < 2) {
            throw new IllegalArgumentException("A building needs at least 2 floors");
        }
        if (elevatorCount < 1) {
            throw new IllegalArgumentException("A building needs at least 1 elevator");
        }
        this.floorCount = floorCount;
        this.elevatorCount = elevatorCount;
    }

    /**
     * Parses one line. Upper/lower case and extra spaces are ignored.
     *
     * @throws IllegalArgumentException with a user-facing message if the line is not valid
     */
    public Command parse(String line) {
        if (line == null || line.isBlank()) {
            throw new IllegalArgumentException("Empty command. Type 'help' to see the commands.");
        }
        // Locale.ROOT: under a Turkish locale "EXIT".toLowerCase() would give "exıt".
        String[] tokens = line.trim().toLowerCase(Locale.ROOT).split("\\s+");
        return switch (tokens[0]) {
            case "call" -> parseCall(tokens);
            case "select" -> parseSelect(tokens);
            case "strategy" -> parseStrategy(tokens);
            case "step" -> parseStep(tokens);
            case "status" -> noArguments(tokens, "status", new Command.Status());
            case "stats" -> noArguments(tokens, "stats", new Command.Stats());
            case "maintenance" -> parseMaintenance(tokens);
            case "display" -> parseDisplay(tokens);
            case "help" -> noArguments(tokens, "help", new Command.Help());
            case "exit", "quit" -> noArguments(tokens, "exit", new Command.Exit());
            default -> throw new IllegalArgumentException(
                    "Unknown command '" + tokens[0] + "'. Type 'help' to see the commands.");
        };
    }

    /** The command list shown by {@code help}. */
    public String helpText() {
        return HELP;
    }

    // ------------------------------------------------------------ one method per command

    private Command parseCall(String[] tokens) {
        expectArguments(tokens, 2, "call <floor> up|down");
        int floor = floor(tokens[1]);
        Direction direction = switch (tokens[2]) {
            case "up" -> Direction.UP;
            case "down" -> Direction.DOWN;
            default -> throw new IllegalArgumentException(
                    "Direction must be 'up' or 'down', not '" + tokens[2] + "'.");
        };
        if (direction == Direction.UP && floor == floorCount - 1) {
            throw new IllegalArgumentException(
                    "Floor " + floor + " is the top floor; it has no 'up' button.");
        }
        if (direction == Direction.DOWN && floor == 0) {
            throw new IllegalArgumentException("Floor 0 is the bottom floor; it has no 'down' button.");
        }
        return new Command.Call(floor, direction);
    }

    private Command parseSelect(String[] tokens) {
        expectArguments(tokens, 2, "select <elevator> <floor>");
        return new Command.Select(elevatorId(tokens[1]), floor(tokens[2]));
    }

    private Command parseStrategy(String[] tokens) {
        String usage = "strategy " + String.join("|", STRATEGIES);
        expectArguments(tokens, 1, usage);
        if (!STRATEGIES.contains(tokens[1])) {
            throw new IllegalArgumentException(
                    "Unknown strategy '" + tokens[1] + "'. Usage: " + usage);
        }
        return new Command.SetStrategy(tokens[1]);
    }

    private Command parseStep(String[] tokens) {
        if (tokens.length == 1) {
            return new Command.Step(1);
        }
        expectArguments(tokens, 1, "step [n]");
        int ticks = number(tokens[1]);
        if (ticks < 1 || ticks > MAX_STEPS) {
            throw new IllegalArgumentException("Step count must be between 1 and " + MAX_STEPS + ".");
        }
        return new Command.Step(ticks);
    }

    private Command parseMaintenance(String[] tokens) {
        expectArguments(tokens, 2, "maintenance <elevator> on|off");
        return new Command.Maintenance(elevatorId(tokens[1]), onOff(tokens[2]));
    }

    private Command parseDisplay(String[] tokens) {
        expectArguments(tokens, 1, "display on|off");
        return new Command.Display(onOff(tokens[1]));
    }

    private static Command noArguments(String[] tokens, String usage, Command command) {
        expectArguments(tokens, 0, usage);
        return command;
    }

    // ------------------------------------------------------------ value checks

    private static void expectArguments(String[] tokens, int count, String usage) {
        if (tokens.length - 1 != count) {
            throw new IllegalArgumentException("Usage: " + usage);
        }
    }

    private int floor(String token) {
        int floor = number(token);
        if (floor < 0 || floor >= floorCount) {
            throw new IllegalArgumentException(
                    "Floor " + floor + " does not exist. Floors are 0 to " + (floorCount - 1) + ".");
        }
        return floor;
    }

    private int elevatorId(String token) {
        int id = number(token);
        if (id < 1 || id > elevatorCount) {
            throw new IllegalArgumentException(
                    "Elevator " + id + " does not exist. Elevators are 1 to " + elevatorCount + ".");
        }
        return id;
    }

    private static int number(String token) {
        try {
            return Integer.parseInt(token);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("'" + token + "' is not a whole number.");
        }
    }

    private static boolean onOff(String token) {
        return switch (token) {
            case "on" -> true;
            case "off" -> false;
            default -> throw new IllegalArgumentException("Expected 'on' or 'off', not '" + token + "'.");
        };
    }
}
