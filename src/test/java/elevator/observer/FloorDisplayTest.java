package elevator.observer;

import elevator.model.Direction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FloorDisplayTest {

    private ByteArrayOutputStream buffer;
    private FloorDisplay display;
    private TestElevator e1;
    private TestElevator e2;

    @BeforeEach
    void setUp() {
        buffer = new ByteArrayOutputStream();
        display = new FloorDisplay(3, new PrintStream(buffer, true, StandardCharsets.UTF_8));
        e1 = new TestElevator(1);
        e2 = new TestElevator(2);
        e1.addObserver(display);
        e2.addObserver(display);
    }

    private String[] printedLines() {
        String text = buffer.toString(StandardCharsets.UTF_8).strip();
        return text.isEmpty() ? new String[0] : text.split("\\R");
    }

    @Test
    void printsWhenAnElevatorArrivesAtItsFloor() {
        e1.at(3, Direction.UP);

        assertEquals(1, printedLines().length);
        assertEquals("[Floor 3] E1: 3 ^", printedLines()[0]);
    }

    @Test
    void staysQuietWhenAnElevatorLeavesItsFloorButKeepsTracking() {
        e1.at(3, Direction.UP);
        e1.at(4, Direction.UP);

        assertEquals(1, printedLines().length);
        assertEquals("[Floor 3] E1: 4 ^", display.render());
    }

    @Test
    void ignoresMovementOnOtherFloors() {
        e1.at(5, Direction.UP);
        e1.at(6, Direction.UP);

        assertEquals(0, printedLines().length);
    }

    @Test
    void printsWhenDirectionChangesAtItsFloor() {
        e1.at(3, Direction.UP);
        e1.at(3, Direction.NONE);

        assertEquals(2, printedLines().length);
        assertEquals("[Floor 3] E1: 3 -", printedLines()[1]);
    }

    @Test
    void doesNotRepeatWhenNothingChanged() {
        e1.at(3, Direction.NONE);
        e1.notifyObservers();
        e1.notifyObservers();

        assertEquals(1, printedLines().length);
    }

    @Test
    void showsEveryKnownElevatorSortedById() {
        e2.at(7, Direction.DOWN);
        e1.at(3, Direction.NONE);

        assertEquals("[Floor 3] E1: 3 - | E2: 7 v", display.render());
        assertEquals("[Floor 3] E1: 3 - | E2: 7 v", printedLines()[0]);
    }

    @Test
    void disabledDisplayPrintsNothingButKeepsTracking() {
        display.setEnabled(false);
        e1.at(3, Direction.UP);

        assertEquals(0, printedLines().length);
        assertEquals("[Floor 3] E1: 3 ^", display.render());
    }

    @Test
    void negativeFloorIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new FloorDisplay(-1));
    }

    @Test
    void renderBeforeAnyUpdateShowsOnlyTheFloor() {
        assertTrue(new FloorDisplay(0).render().startsWith("[Floor 0]"));
    }
}
