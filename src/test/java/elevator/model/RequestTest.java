package elevator.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RequestTest {

    @Test
    void externalRequestKeepsFloorAndDirection() {
        Request r = Request.external(5, Direction.UP);
        assertEquals(5, r.getFloor());
        assertEquals(Direction.UP, r.getDirection());
        assertEquals(RequestType.EXTERNAL, r.getType());
    }

    @Test
    void internalRequestHasNoDirection() {
        Request r = Request.internal(3);
        assertEquals(Direction.NONE, r.getDirection());
        assertEquals(RequestType.INTERNAL, r.getType());
    }

    @Test
    void externalRequestWithoutDirectionIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> Request.external(2, Direction.NONE));
    }

    @Test
    void negativeFloorIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> Request.internal(-1));
    }

    @Test
    void equalRequestsAreEqual() {
        assertEquals(Request.external(4, Direction.DOWN), Request.external(4, Direction.DOWN));
    }
}
