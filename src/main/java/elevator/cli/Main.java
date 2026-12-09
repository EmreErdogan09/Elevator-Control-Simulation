package elevator.cli;

import java.io.Console;
import java.util.Locale;

/**
 * Entry point. Builds the building and starts the command line.
 * <pre>
 * java -jar target/elevator.jar [--floors N] [--elevators N] [--strategy nearest|direction|workload]
 * java -jar target/elevator.jar --strategy workload &lt; scenarios/morning-rush.txt
 * </pre>
 */
public final class Main {

    static final String USAGE =
            "Usage: java -jar elevator.jar [--floors N] [--elevators N] [--strategy nearest|direction|workload]";

    /** Settings taken from the command-line arguments. */
    record Options(int floors, int elevators, String strategy) {
    }

    private Main() {
    }

    public static void main(String[] args) {
        Options options;
        try {
            options = parseArgs(args);
        } catch (IllegalArgumentException e) {
            System.err.println("Error: " + e.getMessage());
            System.err.println(USAGE);
            System.exit(1);
            return;
        }
        SimulationCLI.create(options.floors(), options.elevators(), options.strategy(),
                System.in, System.out, isInteractive()).run();
    }

    /**
     * {@code true} when a person is typing at a terminal, {@code false} when the
     * input comes from a file ({@code < scenario.txt}). From JDK 22 on,
     * {@code System.console()} is not null even for redirected input, so
     * {@code Console.isTerminal()} (JDK 22+) is asked when it exists.
     */
    static boolean isInteractive() {
        Console console = System.console();
        if (console == null) {
            return false;
        }
        try {
            return (Boolean) Console.class.getMethod("isTerminal").invoke(console);
        } catch (ReflectiveOperationException e) {
            return true; // before JDK 22 a console means a terminal
        }
    }

    /** Defaults: 10 floors, 3 elevators, strategy "nearest". */
    static Options parseArgs(String[] args) {
        int floors = 10;
        int elevators = 3;
        String strategy = "nearest";
        for (int i = 0; i < args.length; i++) {
            String name = args[i].toLowerCase(Locale.ROOT);
            if (i + 1 >= args.length) {
                throw new IllegalArgumentException("Missing value after " + args[i]);
            }
            String value = args[++i];
            switch (name) {
                case "--floors" -> floors = positiveNumber(name, value, 2, 100);
                case "--elevators" -> elevators = positiveNumber(name, value, 1, 20);
                case "--strategy" -> {
                    strategy = value.toLowerCase(Locale.ROOT);
                    if (!CommandParser.STRATEGIES.contains(strategy)) {
                        throw new IllegalArgumentException("Unknown strategy '" + value + "'");
                    }
                }
                default -> throw new IllegalArgumentException("Unknown option " + args[i - 1]);
            }
        }
        return new Options(floors, elevators, strategy);
    }

    private static int positiveNumber(String option, String value, int min, int max) {
        int number;
        try {
            number = Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(option + " needs a whole number, not '" + value + "'");
        }
        if (number < min || number > max) {
            throw new IllegalArgumentException(option + " must be between " + min + " and " + max);
        }
        return number;
    }
}
