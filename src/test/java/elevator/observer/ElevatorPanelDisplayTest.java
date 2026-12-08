package elevator.observer;

import elevator.model.Direction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ElevatorPanelDisplayTest {

    private ByteArrayOutputStream buffer;
    private ElevatorPanelDisplay display;
    private TestElevator own;
    private TestElevator other;

    @BeforeEach
    void setUp() {
        buffer = new ByteArrayOutputStream();
        display = new ElevatorPanelDisplay(2, new PrintStream(buffer, true, StandardCharsets.UTF_8));
        own = new TestElevator(2);
        other = new TestElevator(1);
        own.addObserver(display);
        other.addObserver(display);
    }

    private String[] printedLines() {
        String text = buffer.toString(StandardCharsets.UTF_8).strip();
        return text.isEmpty() ? new String[0] : text.split("\\R");
    }

    @Test
    void showsFloorDirectionStateAndTargets() {
        own.inState("DOOR_OPEN").withTargets(1, 0).at(4, Direction.DOWN);

        assertEquals("[Elevator 2] Floor 4 v DOOR_OPEN | Targets: [1, 0]", printedLines()[0]);
    }

    @Test
    void ignoresOtherElevators() {
        other.inState("MOVING_UP").at(5, Direction.UP);

        assertEquals(0, printedLines().length);
        assertNull(display.getLastLine());
    }

    @Test
    void printsOnlyWhenSomethingChanged() {
        own.inState("IDLE").at(0, Direction.NONE);
        own.notifyObservers();
        own.inState("MOVING_UP").at(1, Direction.UP);

        assertEquals(2, printedLines().length);
        assertEquals("[Elevator 2] Floor 1 ^ MOVING_UP | Targets: []", printedLines()[1]);
    }

    @Test
    void showsDashBeforeAnyStateIsSet() {
        own.at(0, Direction.NONE);

        assertEquals("[Elevator 2] Floor 0 - - | Targets: []", printedLines()[0]);
    }

    @Test
    void disabledDisplayPrintsNothingButRemembersTheLastLine() {
        display.setEnabled(false);
        own.inState("IDLE").at(2, Direction.NONE);

        assertEquals(0, printedLines().length);
        assertEquals("[Elevator 2] Floor 2 - IDLE | Targets: []", display.getLastLine());
    }
}
