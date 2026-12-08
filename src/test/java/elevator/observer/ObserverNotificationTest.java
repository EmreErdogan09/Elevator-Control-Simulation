package elevator.observer;

import elevator.core.Elevator;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Checks the Subject side of the pattern on the real Elevator class. */
class ObserverNotificationTest {

    /** Counts how many times it was notified. */
    private static final class CountingObserver implements ElevatorObserver {
        final List<Integer> seenIds = new ArrayList<>();

        @Override
        public void update(Elevator elevator) {
            seenIds.add(elevator.getId());
        }
    }

    private final Elevator elevator = new Elevator(1, TestElevator.NO_OP_MEDIATOR);

    @Test
    void everyObserverIsNotifiedExactlyOnce() {
        CountingObserver a = new CountingObserver();
        CountingObserver b = new CountingObserver();
        elevator.addObserver(a);
        elevator.addObserver(b);

        elevator.notifyObservers();

        assertEquals(List.of(1), a.seenIds);
        assertEquals(List.of(1), b.seenIds);
    }

    @Test
    void removedObserverIsNotNotified() {
        CountingObserver a = new CountingObserver();
        elevator.addObserver(a);
        elevator.removeObserver(a);

        elevator.notifyObservers();

        assertEquals(0, a.seenIds.size());
    }

    @Test
    void observerCanRemoveItselfDuringNotification() {
        CountingObserver after = new CountingObserver();
        ElevatorObserver leaving = new ElevatorObserver() {
            @Override
            public void update(Elevator e) {
                e.removeObserver(this);
            }
        };
        elevator.addObserver(leaving);
        elevator.addObserver(after);

        elevator.notifyObservers();
        elevator.notifyObservers();

        assertEquals(2, after.seenIds.size());
    }

    @Test
    void nullObserverIsRejected() {
        assertThrows(NullPointerException.class, () -> elevator.addObserver(null));
    }
}
