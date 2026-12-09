# Elevator Control Simulation

A command-line simulation of a building with several elevators. Floor calls are
dispatched to the elevators by a swappable algorithm, floor and car displays
update as the elevators move, and the simulation measures how long people wait.

## The problem

In a building with several elevators, badly dispatched calls mean long waits,
cars travelling empty and wasted energy, especially at busy times such as the
morning rush or a break between lessons. The best dispatching rule depends on
how the building is being used at that moment.

This project lets a building manager switch the dispatch strategy at runtime
and compare the strategies on realistic scenarios (morning rush, break time,
an elevator breaking down) by their waiting times and floors travelled.

## Design patterns

| Pattern | Problem it solves | Main classes |
| --- | --- | --- |
| **State** | An elevator behaves completely differently when idle, moving, with its door open or in maintenance | `Elevator` (Context), `ElevatorState`, `IdleState`, `MovingUpState`, `MovingDownState`, `DoorOpenState`, `MaintenanceState` |
| **Mediator** | Floor panels and elevators must coordinate without knowing each other | `ElevatorMediator`, `ElevatorController` (ConcreteMediator), `FloorPanel` and `Elevator` (Colleagues) |
| **Strategy** | The dispatch algorithm must be swappable at runtime | `DispatchStrategy`, `NearestElevatorStrategy`, `DirectionAwareStrategy`, `WorkloadAwareStrategy`; `ElevatorController` is the Context |
| **Observer** | Several displays must update whenever an elevator changes | `ElevatorSubject`, `Elevator` (ConcreteSubject), `ElevatorObserver`, `FloorDisplay`, `ElevatorPanelDisplay` |

## Requirements

- JDK 17 or newer
- Maven 3.8 or newer

## Build and test

```bash
mvn test        # compile and run the unit tests
mvn package     # build target/elevator.jar
```

## Run

```bash
java -jar target/elevator.jar
java -jar target/elevator.jar --floors 15 --elevators 4 --strategy workload
```

Defaults: 10 floors (0-9), 3 elevators, strategy `nearest`.

## Commands

| Command | Example | What it does |
| --- | --- | --- |
| `call <floor> up\|down` | `call 5 up` | Press a floor panel button |
| `select <elevator> <floor>` | `select 1 8` | Press a floor button inside an elevator |
| `strategy nearest\|direction\|workload` | `strategy workload` | Change the dispatch algorithm |
| `step [n]` | `step 3` | Advance the simulation n ticks (default 1) |
| `status` | `status` | Draw the building and list every elevator |
| `stats` | `stats` | Average and longest wait, requests completed, floors travelled |
| `maintenance <elevator> on\|off` | `maintenance 2 on` | Take an elevator out of service; its calls go to the others |
| `display on\|off` | `display off` | Turn the floor and car displays on or off |
| `help`, `exit` | `help` | Show the commands / quit |

One tick is one floor of travel, assumed to take about 3 seconds.

## Scenarios

The `scenarios` folder holds three realistic situations for a 10-floor,
3-elevator building:

| File | Situation |
| --- | --- |
| `morning-rush.txt` | Most calls come from the lobby going up |
| `break-time.txt` | Calls from every floor in both directions at once |
| `breakdown.txt` | Elevator 2 breaks down while it has calls to serve |

Run one with a given strategy:

```bash
java -jar target/elevator.jar --strategy workload < scenarios/morning-rush.txt
```

Or run a scenario with all three strategies and see only the statistics:

```bash
sh scenarios/compare.sh morning-rush          # Git Bash, Linux, macOS
scenarios\compare.bat morning-rush            # Windows cmd
```

## Project structure

```
src/main/java/elevator/
  model/      Request, Direction, RequestType
  core/       Elevator
  state/      ElevatorState and the five concrete states
  mediator/   ElevatorMediator, ElevatorController, FloorPanel
  strategy/   DispatchStrategy, the three strategies, StrategyFactory
  observer/   ElevatorSubject, ElevatorObserver, FloorDisplay, ElevatorPanelDisplay
  cli/        Main, SimulationCLI, CommandParser, Command
scenarios/    scenario files and compare scripts
```
