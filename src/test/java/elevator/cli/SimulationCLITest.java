package elevator.cli;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Runs the whole program (real controller, elevators and displays) from a script. */
class SimulationCLITest {

    /** Runs the commands in a 10-floor, 3-elevator building and returns everything printed. */
    private static String run(String... lines) {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(buffer, true, StandardCharsets.UTF_8);
        String script = String.join("\n", lines) + "\n";
        SimulationCLI.create(10, 3, "nearest",
                new ByteArrayInputStream(script.getBytes(StandardCharsets.UTF_8)), out, false).run();
        return buffer.toString(StandardCharsets.UTF_8);
    }

    @Test
    void floorCallIsServedAndShownInTheStatistics() {
        String output = run("display off", "call 4 up", "step 10", "stats");

        assertTrue(output.contains("Floor calls not served yet:    0"));
        assertTrue(output.contains("Requests completed:            1"));
        assertTrue(output.contains("Floors travelled (all cars):   4"));
    }

    @Test
    void displaysPrintWhileTheElevatorMoves() {
        String output = run("call 2 up", "step 3");

        assertTrue(output.contains("-- tick 1 --"));
        assertTrue(output.contains("[Elevator 1] Floor 2 ^ DOOR_OPEN"));
        assertTrue(output.contains("[Floor 2] E1: 2 ^"));
    }

    @Test
    void displayOffHidesTheDisplays() {
        String output = run("display off", "call 2 up", "step 3");

        assertFalse(output.contains("[Elevator 1]"));
        assertTrue(output.contains("Advanced 3 tick(s); now at tick 3."));
    }

    @Test
    void pressingALitButtonAgainIsReported() {
        String output = run("display off", "call 5 down", "call 5 down");

        assertTrue(output.contains("The down button on floor 5 is already lit"));
    }

    @Test
    void invalidInputPrintsAnErrorAndTheProgramContinues() {
        String output = run("fly", "call 99 up", "status");

        assertTrue(output.contains("Error: Unknown command 'fly'"));
        assertTrue(output.contains("Error: Floor 99 does not exist"));
        assertTrue(output.contains("Tick 0 | strategy 'nearest'"));
    }

    @Test
    void selectingAFloorInAnElevatorInMaintenanceDoesNotCrash() {
        String output = run("maintenance 1 on", "select 1 4", "status");

        assertTrue(output.contains("Error: Elevator 1 is in maintenance"));
        assertTrue(output.contains("E1: floor 0, MAINTENANCE"));
    }

    @Test
    void maintenanceMovesTheCallToAnotherElevator() {
        String output = run("display off", "call 7 down", "step 2", "maintenance 1 on", "step 15", "stats");

        assertTrue(output.contains("its floor calls were given to the other elevators"));
        assertTrue(output.contains("Floor calls not served yet:    0"));
    }

    @Test
    void strategyCanBeChanged() {
        String output = run("strategy workload", "status");

        assertTrue(output.contains("Dispatch strategy is now 'workload'."));
        assertTrue(output.contains("strategy 'workload'"));
    }

    @Test
    void statusDrawsTheBuilding() {
        String output = run("display off", "select 2 3", "step 6", "status");   // arrived, door closed

        assertTrue(output.contains("Floor  E1   E2   E3   Calls"));
        assertTrue(output.contains("   3    .   [-]   ."));
    }

    @Test
    void commentsAndBlankLinesAreSkipped() {
        String output = run("# a comment", "", "   ", "status");

        assertFalse(output.contains("Error"));
        assertFalse(output.contains("> # a comment"));
    }

    @Test
    void exitStopsReadingTheRest() {
        String output = run("exit", "status");

        assertTrue(output.contains("Bye."));
        assertFalse(output.contains("Tick 0"));
    }

    @Test
    void redirectedCommandsAreEchoed() {
        String output = run("help");

        assertTrue(output.contains("> help"));
        assertTrue(output.contains("Commands:"));
    }
}
