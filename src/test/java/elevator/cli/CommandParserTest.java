package elevator.cli;

import elevator.model.Direction;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CommandParserTest {

    /** Floors 0-9, elevators 1-3. */
    private final CommandParser parser = new CommandParser(10, 3);

    private String errorFor(String line) {
        return assertThrows(IllegalArgumentException.class, () -> parser.parse(line)).getMessage();
    }

    // ------------------------------------------------------------ valid commands

    @Test
    void parsesCall() {
        assertEquals(new Command.Call(5, Direction.UP), parser.parse("call 5 up"));
        assertEquals(new Command.Call(5, Direction.DOWN), parser.parse("call 5 down"));
    }

    @Test
    void parsesSelect() {
        assertEquals(new Command.Select(1, 8), parser.parse("select 1 8"));
    }

    @Test
    void parsesEveryStrategy() {
        for (String name : CommandParser.STRATEGIES) {
            assertEquals(new Command.SetStrategy(name), parser.parse("strategy " + name));
        }
    }

    @Test
    void stepDefaultsToOneTick() {
        assertEquals(new Command.Step(1), parser.parse("step"));
        assertEquals(new Command.Step(3), parser.parse("step 3"));
    }

    @Test
    void parsesMaintenanceAndDisplay() {
        assertEquals(new Command.Maintenance(2, true), parser.parse("maintenance 2 on"));
        assertEquals(new Command.Maintenance(2, false), parser.parse("maintenance 2 off"));
        assertEquals(new Command.Display(false), parser.parse("display off"));
    }

    @Test
    void parsesCommandsWithoutArguments() {
        assertEquals(new Command.Status(), parser.parse("status"));
        assertEquals(new Command.Stats(), parser.parse("stats"));
        assertEquals(new Command.Help(), parser.parse("help"));
        assertEquals(new Command.Exit(), parser.parse("exit"));
        assertEquals(new Command.Exit(), parser.parse("quit"));
    }

    @Test
    void ignoresCaseAndExtraSpaces() {
        assertEquals(new Command.Call(2, Direction.UP), parser.parse("   CALL   2   Up  "));
    }

    @Test
    void uppercaseCommandsWorkUnderTurkishLocale() {
        java.util.Locale original = java.util.Locale.getDefault();
        try {
            java.util.Locale.setDefault(java.util.Locale.forLanguageTag("tr-TR"));
            assertEquals(new Command.Exit(), parser.parse("EXIT"));
            assertEquals(new Command.Display(true), parser.parse("DISPLAY ON"));
        } finally {
            java.util.Locale.setDefault(original);
        }
    }

    @Test
    void acceptsBoundaryFloors() {
        assertEquals(new Command.Call(0, Direction.UP), parser.parse("call 0 up"));
        assertEquals(new Command.Call(9, Direction.DOWN), parser.parse("call 9 down"));
        assertEquals(new Command.Step(CommandParser.MAX_STEPS), parser.parse("step " + CommandParser.MAX_STEPS));
    }

    // ------------------------------------------------------------ invalid input

    @Test
    void rejectsEmptyAndUnknownCommands() {
        assertTrue(errorFor("").contains("Empty command"));
        assertTrue(errorFor("   ").contains("Empty command"));
        assertTrue(errorFor(null).contains("Empty command"));
        assertTrue(errorFor("fly 3").contains("Unknown command 'fly'"));
    }

    @Test
    void rejectsFloorsOutsideTheBuilding() {
        assertTrue(errorFor("call 10 up").contains("Floor 10 does not exist"));
        assertTrue(errorFor("call -1 up").contains("does not exist"));
        assertTrue(errorFor("select 1 99").contains("Floor 99 does not exist"));
    }

    @Test
    void rejectsMissingButtonsAtTopAndBottom() {
        assertTrue(errorFor("call 9 up").contains("top floor"));
        assertTrue(errorFor("call 0 down").contains("bottom floor"));
    }

    @Test
    void rejectsUnknownElevators() {
        assertTrue(errorFor("select 0 5").contains("Elevator 0 does not exist"));
        assertTrue(errorFor("maintenance 4 on").contains("Elevator 4 does not exist"));
    }

    @Test
    void rejectsNonNumbers() {
        assertTrue(errorFor("select x 3").contains("'x' is not a whole number"));
        assertTrue(errorFor("step many").contains("not a whole number"));
    }

    @Test
    void rejectsWrongArgumentCountWithUsage() {
        assertEquals("Usage: call <floor> up|down", errorFor("call 5"));
        assertEquals("Usage: call <floor> up|down", errorFor("call 5 up now"));
        assertEquals("Usage: status", errorFor("status 2"));
        assertEquals("Usage: stats", errorFor("stats 2"));
    }

    @Test
    void rejectsBadKeywords() {
        assertTrue(errorFor("call 5 sideways").contains("'up' or 'down'"));
        assertTrue(errorFor("strategy fastest").contains("Unknown strategy 'fastest'"));
        assertTrue(errorFor("display maybe").contains("'on' or 'off'"));
    }

    @Test
    void rejectsStepCountsOutOfRange() {
        assertTrue(errorFor("step 0").contains("between 1 and"));
        assertTrue(errorFor("step 1001").contains("between 1 and"));
    }

    @Test
    void rejectsImpossibleBuildings() {
        assertThrows(IllegalArgumentException.class, () -> new CommandParser(1, 3));
        assertThrows(IllegalArgumentException.class, () -> new CommandParser(10, 0));
    }

    @Test
    void helpListsEveryCommand() {
        String help = parser.helpText();
        for (String name : new String[] {"call", "select", "strategy", "step", "status", "stats",
                "maintenance", "display", "help", "exit"}) {
            assertTrue(help.contains(name), "help text should mention " + name);
        }
    }
}
