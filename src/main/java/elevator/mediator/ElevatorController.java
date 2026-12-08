package elevator.mediator;

import elevator.core.Elevator;
import elevator.model.Direction;
import elevator.model.Request;
import elevator.model.RequestType;
import elevator.strategy.DispatchStrategy;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiFunction;

/**
 * The building's central controller.
 * <ul>
 *   <li>Mediator pattern: ConcreteMediator. {@link FloorPanel}s and
 *       {@link Elevator}s only talk to this class, never to each other.</li>
 *   <li>Strategy pattern: Context. The {@link DispatchStrategy} that picks an
 *       elevator for each floor call can be swapped at runtime.</li>
 * </ul>
 * A call that no elevator can take (e.g. all are in maintenance) is kept as
 * pending and retried after every tick and every completed request.
 * <p>
 * Time is counted in ticks ({@link #step()}); waiting times are measured from
 * a floor call until an elevator reports it as served.
 */
public class ElevatorController implements ElevatorMediator {

    private final List<Elevator> elevators = new ArrayList<>();
    private final List<FloorPanel> panels = new ArrayList<>();
    private DispatchStrategy strategy;

    /** Floor calls no elevator could take yet, oldest first. */
    private final List<Request> pending = new ArrayList<>();
    /** Every floor call not served yet, with the tick it was made at. */
    private final Map<Request, Integer> callTicks = new HashMap<>();

    private int tick;
    private int completedRequests;
    private int servedCalls;
    private long totalWaitTicks;
    private int longestWaitTicks;

    /**
     * Creates a building with floors {@code 0 .. floorCount - 1} and elevators
     * {@code 1 .. elevatorCount}, all waiting at floor 0.
     */
    public ElevatorController(int floorCount, int elevatorCount, DispatchStrategy strategy) {
        this(floorCount, elevatorCount, strategy, Elevator::new);
    }

    /**
     * Same as above, but the elevators are built by {@code elevatorFactory}
     * (id, mediator). Tests use this to plug in test elevators.
     */
    public ElevatorController(int floorCount, int elevatorCount, DispatchStrategy strategy,
                              BiFunction<Integer, ElevatorMediator, Elevator> elevatorFactory) {
        if (floorCount < 2) {
            throw new IllegalArgumentException("A building needs at least 2 floors");
        }
        if (elevatorCount < 1) {
            throw new IllegalArgumentException("A building needs at least 1 elevator");
        }
        this.strategy = Objects.requireNonNull(strategy, "strategy");
        for (int floor = 0; floor < floorCount; floor++) {
            panels.add(new FloorPanel(floor, floorCount - 1, this));
        }
        for (int id = 1; id <= elevatorCount; id++) {
            elevators.add(elevatorFactory.apply(id, this));
        }
    }

    // ------------------------------------------------------------ mediator

    @Override
    public void requestElevator(int floor, Direction direction) {
        Request request = Request.external(floor, direction);
        if (callTicks.containsKey(request)) {
            return; // the same call is already waiting for an elevator
        }
        callTicks.put(request, tick);
        if (!dispatch(request)) {
            pending.add(request);
        }
    }

    @Override
    public void requestCompleted(Elevator elevator, Request request) {
        completedRequests++;
        if (request.getType() == RequestType.EXTERNAL) {
            panels.get(request.getFloor()).turnOffLight(request.getDirection());
            Integer madeAt = callTicks.remove(request);
            if (madeAt != null) {
                int wait = tick - madeAt;
                servedCalls++;
                totalWaitTicks += wait;
                longestWaitTicks = Math.max(longestWaitTicks, wait);
            }
        }
        retryPending();
    }

    // ------------------------------------------------------------ commands used by the CLI

    /**
     * A passenger presses a floor panel button. The panel then calls
     * {@link #requestElevator} on this controller.
     *
     * @return {@code false} if the button was already lit
     */
    public boolean callElevator(int floor, Direction direction) {
        return getFloorPanel(floor).press(direction);
    }

    /** A passenger presses a floor button inside an elevator. */
    public void selectFloor(int elevatorId, int floor) {
        checkFloor(floor);
        getElevator(elevatorId).selectFloor(floor);
    }

    /** Advances the simulation one tick: every elevator moves, then pending calls are retried. */
    public void step() {
        tick++;
        for (Elevator elevator : elevators) {
            elevator.step();
        }
        retryPending();
    }

    public void setMaintenance(int elevatorId, boolean on) {
        Elevator elevator = getElevator(elevatorId);
        if (on) {
            elevator.enterMaintenance();
        } else {
            elevator.exitMaintenance();
            retryPending();
        }
    }

    /** Swaps the dispatch algorithm. Calls that are already assigned are not moved. */
    public void setStrategy(DispatchStrategy strategy) {
        this.strategy = Objects.requireNonNull(strategy, "strategy");
    }

    // ------------------------------------------------------------ getters

    public DispatchStrategy getStrategy() {
        return strategy;
    }

    /** Read-only list, ordered by id. */
    public List<Elevator> getElevators() {
        return List.copyOf(elevators);
    }

    /** @throws IllegalArgumentException if there is no elevator with this id */
    public Elevator getElevator(int id) {
        if (id < 1 || id > elevators.size()) {
            throw new IllegalArgumentException("Elevator " + id + " does not exist.");
        }
        return elevators.get(id - 1);
    }

    /** @throws IllegalArgumentException if the floor does not exist */
    public FloorPanel getFloorPanel(int floor) {
        checkFloor(floor);
        return panels.get(floor);
    }

    public int getFloorCount() {
        return panels.size();
    }

    /** Floor calls that are waiting because no elevator could take them. */
    public List<Request> getPendingRequests() {
        return List.copyOf(pending);
    }

    public int getTick() {
        return tick;
    }

    // ------------------------------------------------------------ statistics

    /** Internal and external requests served so far. */
    public int getCompletedRequests() {
        return completedRequests;
    }

    /** Average ticks a floor call waited until served, or 0 if none was served yet. */
    public double getAverageWaitTicks() {
        return servedCalls == 0 ? 0 : (double) totalWaitTicks / servedCalls;
    }

    public int getLongestWaitTicks() {
        return longestWaitTicks;
    }

    // ------------------------------------------------------------ helpers

    /** Asks the strategy for an elevator. Returns {@code false} if none was available. */
    private boolean dispatch(Request request) {
        Elevator chosen = strategy.selectElevator(getElevators(), request);
        if (chosen == null) {
            return false;
        }
        chosen.addRequest(request);
        return true;
    }

    private void retryPending() {
        // Take the requests out before dispatching: an elevator may serve a call at
        // once and report back, which runs this method again. It must not see (and
        // dispatch a second time) a request that is being handed out right now.
        List<Request> waiting = List.copyOf(pending);
        pending.clear();
        for (Request request : waiting) {
            if (!dispatch(request)) {
                pending.add(request);
            }
        }
    }

    private void checkFloor(int floor) {
        if (floor < 0 || floor >= panels.size()) {
            throw new IllegalArgumentException(
                    "Floor " + floor + " does not exist. Floors are 0 to " + (panels.size() - 1) + ".");
        }
    }
}
