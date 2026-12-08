package elevator.mediator;

import elevator.core.Elevator;
import elevator.model.Direction;
import elevator.model.Request;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FloorPanelTest {

    /** Records the calls a panel sends. */
    private static final class RecordingMediator implements ElevatorMediator {
        final List<String> calls = new ArrayList<>();

        @Override
        public void requestElevator(int floor, Direction direction) {
            calls.add(floor + " " + direction);
        }

        @Override
        public void requestCompleted(Elevator elevator, Request request) {
        }
    }

    private final RecordingMediator mediator = new RecordingMediator();
    /** Floor 3 of a building with floors 0-9. */
    private final FloorPanel panel = new FloorPanel(3, 9, mediator);

    @Test
    void pressingAButtonLightsItAndCallsTheMediator() {
        assertTrue(panel.press(Direction.UP));

        assertTrue(panel.isLightOn(Direction.UP));
        assertFalse(panel.isLightOn(Direction.DOWN));
        assertEquals(List.of("3 UP"), mediator.calls);
    }

    @Test
    void pressingALitButtonAgainSendsNoSecondCall() {
        panel.press(Direction.DOWN);

        assertFalse(panel.press(Direction.DOWN));
        assertEquals(List.of("3 DOWN"), mediator.calls);
    }

    @Test
    void lightTurnedOffAllowsANewCall() {
        panel.press(Direction.UP);
        panel.turnOffLight(Direction.UP);

        assertFalse(panel.isLightOn(Direction.UP));
        assertTrue(panel.press(Direction.UP));
        assertEquals(2, mediator.calls.size());
    }

    @Test
    void bottomAndTopFloorsHaveOnlyOneButton() {
        FloorPanel bottom = new FloorPanel(0, 9, mediator);
        FloorPanel top = new FloorPanel(9, 9, mediator);

        assertFalse(bottom.hasButton(Direction.DOWN));
        assertFalse(top.hasButton(Direction.UP));
        assertThrows(IllegalArgumentException.class, () -> bottom.press(Direction.DOWN));
        assertThrows(IllegalArgumentException.class, () -> top.press(Direction.UP));
        assertThrows(IllegalArgumentException.class, () -> panel.press(Direction.NONE));
        assertTrue(mediator.calls.isEmpty());
    }

    @Test
    void floorOutsideTheBuildingIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new FloorPanel(-1, 9, mediator));
        assertThrows(IllegalArgumentException.class, () -> new FloorPanel(10, 9, mediator));
    }
}
