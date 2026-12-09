package elevator.cli;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MainTest {

    @Test
    void usesDefaultsWithoutArguments() {
        assertEquals(new Main.Options(10, 3, "nearest"), Main.parseArgs(new String[0]));
    }

    @Test
    void readsEveryOption() {
        Main.Options options = Main.parseArgs(
                new String[] {"--floors", "15", "--elevators", "4", "--strategy", "WORKLOAD"});

        assertEquals(new Main.Options(15, 4, "workload"), options);
    }

    @Test
    void rejectsBadArguments() {
        assertThrows(IllegalArgumentException.class, () -> Main.parseArgs(new String[] {"--floors"}));
        assertThrows(IllegalArgumentException.class, () -> Main.parseArgs(new String[] {"--floors", "x"}));
        assertThrows(IllegalArgumentException.class, () -> Main.parseArgs(new String[] {"--floors", "1"}));
        assertThrows(IllegalArgumentException.class, () -> Main.parseArgs(new String[] {"--elevators", "0"}));
        assertThrows(IllegalArgumentException.class, () -> Main.parseArgs(new String[] {"--strategy", "fast"}));
        assertThrows(IllegalArgumentException.class, () -> Main.parseArgs(new String[] {"--speed", "2"}));
    }

    @Test
    void errorMessageNamesTheProblem() {
        String message = assertThrows(IllegalArgumentException.class,
                () -> Main.parseArgs(new String[] {"--elevators", "50"})).getMessage();

        assertTrue(message.contains("between 1 and 20"));
    }
}
