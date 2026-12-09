package elevator.cli;

import elevator.core.Elevator;
import elevator.mediator.ElevatorController;
import elevator.model.Direction;
import elevator.model.Request;
import elevator.observer.ElevatorPanelDisplay;
import elevator.observer.FloorDisplay;
import elevator.strategy.StrategyFactory;

import java.io.InputStream;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Scanner;
import java.util.stream.Collectors;

/**
 * The command-line interface: reads one command per line, runs it against the
 * controller and prints the result.
 * <p>
 * Parsing is done by {@link CommandParser}; this class only runs commands.
 * Input can be typed by hand or redirected from a scenario file. Lines that
 * start with {@code #} are comments. Invalid input prints an error and the
 * program keeps running.
 */
public class SimulationCLI {

    /** Assumed time for one tick (one floor of travel), used to show waits in seconds. */
    public static final int SECONDS_PER_TICK = 3;

    private final ElevatorController controller;
    private final CommandParser parser;
    private final List<FloorDisplay> floorDisplays;
    private final List<ElevatorPanelDisplay> panelDisplays;
    private final Scanner scanner;
    private final PrintStream out;
    private final boolean interactive;

    /**
     * @param interactive {@code true} when a person types the commands (a prompt is shown);
     *                    {@code false} for redirected input (each command is echoed instead)
     */
    public SimulationCLI(ElevatorController controller, List<FloorDisplay> floorDisplays,
                         List<ElevatorPanelDisplay> panelDisplays, InputStream in, PrintStream out,
                         boolean interactive) {
        this.controller = Objects.requireNonNull(controller, "controller");
        this.parser = new CommandParser(controller.getFloorCount(), controller.getElevators().size());
        this.floorDisplays = List.copyOf(floorDisplays);
        this.panelDisplays = List.copyOf(panelDisplays);
        this.scanner = new Scanner(Objects.requireNonNull(in, "in"));
        this.out = Objects.requireNonNull(out, "out");
        this.interactive = interactive;
    }

    /**
     * Builds a whole building and the CLI around it: the controller, one
     * display per floor (watching every elevator) and one display per car
     * (watching its own elevator).
     */
    public static SimulationCLI create(int floorCount, int elevatorCount, String strategyName,
                                       InputStream in, PrintStream out, boolean interactive) {
        ElevatorController controller = new ElevatorController(
                floorCount, elevatorCount, StrategyFactory.create(strategyName));

        List<FloorDisplay> floorDisplays = new ArrayList<>();
        for (int floor = 0; floor < floorCount; floor++) {
            floorDisplays.add(new FloorDisplay(floor, out));
        }
        List<ElevatorPanelDisplay> panelDisplays = new ArrayList<>();
        for (Elevator elevator : controller.getElevators()) {
            ElevatorPanelDisplay panel = new ElevatorPanelDisplay(elevator.getId(), out);
            panelDisplays.add(panel);
            elevator.addObserver(panel);
            floorDisplays.forEach(elevator::addObserver);
        }

        // Let every display learn the starting positions without printing them.
        floorDisplays.forEach(d -> d.setEnabled(false));
        panelDisplays.forEach(d -> d.setEnabled(false));
        controller.getElevators().forEach(Elevator::notifyObservers);
        floorDisplays.forEach(d -> d.setEnabled(true));
        panelDisplays.forEach(d -> d.setEnabled(true));

        return new SimulationCLI(controller, floorDisplays, panelDisplays, in, out, interactive);
    }

    /** Reads and runs commands until {@code exit} or the end of the input. */
    public void run() {
        out.println("Elevator Control Simulation: " + controller.getFloorCount() + " floors, "
                + controller.getElevators().size() + " elevators, strategy '"
                + controller.getStrategy().getName() + "'. Type 'help' for the commands.");
        while (true) {
            if (interactive) {
                out.print("> ");
                out.flush();
            }
            if (!scanner.hasNextLine()) {
                break;
            }
            String line = scanner.nextLine().strip();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            if (!interactive) {
                out.println("> " + line);
            }
            try {
                if (!execute(parser.parse(line))) {
                    break;
                }
            } catch (IllegalArgumentException | IllegalStateException e) {
                // IllegalStateException: e.g. a floor button pressed in an elevator in maintenance
                out.println("Error: " + e.getMessage());
            }
        }
        out.println("Bye.");
    }

    /**
     * Runs one command.
     *
     * @return {@code false} if the program should stop
     */
    private boolean execute(Command command) {
        if (command instanceof Command.Call c) {
            if (!controller.callElevator(c.floor(), c.direction())) {
                out.println("The " + word(c.direction()) + " button on floor " + c.floor()
                        + " is already lit; an elevator is on its way.");
            }
        } else if (command instanceof Command.Select s) {
            controller.selectFloor(s.elevatorId(), s.floor());
        } else if (command instanceof Command.SetStrategy s) {
            controller.setStrategy(StrategyFactory.create(s.strategyName()));
            out.println("Dispatch strategy is now '" + s.strategyName() + "'.");
        } else if (command instanceof Command.Step s) {
            step(s.ticks());
        } else if (command instanceof Command.Status) {
            printStatus();
        } else if (command instanceof Command.Stats) {
            printStats();
        } else if (command instanceof Command.Maintenance m) {
            controller.setMaintenance(m.elevatorId(), m.on());
            out.println("Elevator " + m.elevatorId() + (m.on()
                    ? " is in maintenance; its floor calls were given to the other elevators."
                    : " is back in service."));
        } else if (command instanceof Command.Display d) {
            floorDisplays.forEach(display -> display.setEnabled(d.on()));
            panelDisplays.forEach(display -> display.setEnabled(d.on()));
            out.println("Displays are " + (d.on() ? "on." : "off."));
        } else if (command instanceof Command.Help) {
            out.println(parser.helpText());
        } else if (command instanceof Command.Exit) {
            return false;
        }
        return true;
    }

    private void step(int ticks) {
        boolean showTicks = displaysOn();
        for (int i = 0; i < ticks; i++) {
            if (showTicks) {
                out.println("-- tick " + (controller.getTick() + 1) + " --");
            }
            controller.step();
        }
        if (!showTicks) {
            out.println("Advanced " + ticks + " tick(s); now at tick " + controller.getTick() + ".");
        }
    }

    /** Prints the building, one row per floor, plus a line per elevator. */
    private void printStatus() {
        List<Elevator> elevators = controller.getElevators();
        out.println("Tick " + controller.getTick() + " | strategy '" + controller.getStrategy().getName()
                + "' | unassigned calls: " + controller.getPendingRequests().size());

        StringBuilder header = new StringBuilder("Floor ");
        elevators.forEach(e -> header.append(String.format(Locale.ROOT, " E%-3d", e.getId())));
        out.println(header.append(" Calls"));
        for (int floor = controller.getFloorCount() - 1; floor >= 0; floor--) {
            StringBuilder row = new StringBuilder(String.format(Locale.ROOT, "%4d  ", floor));
            for (Elevator e : elevators) {
                row.append(e.getCurrentFloor() == floor ? " [" + carSymbol(e) + "] " : "  .  ");
            }
            row.append(' ').append(lights(floor));
            out.println(row.toString().stripTrailing());
        }

        for (Elevator e : elevators) {
            String targets = e.getRequests().stream()
                    .map(Request::getFloor).map(String::valueOf)
                    .collect(Collectors.joining(", ", "[", "]"));
            out.println("E" + e.getId() + ": floor " + e.getCurrentFloor() + ", "
                    + e.getState().getName() + ", targets " + targets);
        }
    }

    /** Prints the measurements used to compare the strategies. */
    private void printStats() {
        double average = controller.getAverageWaitTicks();
        int longest = controller.getLongestWaitTicks();
        out.println("Statistics after " + controller.getTick() + " ticks (strategy '"
                + controller.getStrategy().getName() + "')");
        out.println(String.format(Locale.ROOT, "  Average wait for a floor call: %.1f ticks (~%.0f s)",
                average, average * SECONDS_PER_TICK));
        out.println(String.format(Locale.ROOT, "  Longest wait for a floor call: %d ticks (~%d s)",
                longest, longest * SECONDS_PER_TICK));
        out.println("  Requests completed:            " + controller.getCompletedRequests());
        out.println("  Floors travelled (all cars):   " + controller.getFloorsTravelled());
        out.println("  Floor calls not served yet:    " + unservedCalls());
        out.println("  (1 tick is assumed to be about " + SECONDS_PER_TICK + " seconds)");
    }

    // ------------------------------------------------------------ helpers

    private boolean displaysOn() {
        return floorDisplays.stream().anyMatch(FloorDisplay::isEnabled)
                || panelDisplays.stream().anyMatch(ElevatorPanelDisplay::isEnabled);
    }

    /** A lit button means a call that no elevator has served yet. */
    private int unservedCalls() {
        int count = 0;
        for (int floor = 0; floor < controller.getFloorCount(); floor++) {
            for (Direction d : List.of(Direction.UP, Direction.DOWN)) {
                if (controller.getFloorPanel(floor).isLightOn(d)) {
                    count++;
                }
            }
        }
        return count;
    }

    private String lights(int floor) {
        String up = controller.getFloorPanel(floor).isLightOn(Direction.UP) ? "^" : "";
        String down = controller.getFloorPanel(floor).isLightOn(Direction.DOWN) ? "v" : "";
        return up + down;
    }

    /** "^" up, "v" down, "x" maintenance, "-" stopped. */
    private static String carSymbol(Elevator e) {
        if (!e.isAvailable()) {
            return "x";
        }
        return switch (e.getDirection()) {
            case UP -> "^";
            case DOWN -> "v";
            case NONE -> "-";
        };
    }

    private static String word(Direction direction) {
        return direction == Direction.UP ? "up" : "down";
    }
}
