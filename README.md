# Elevator Control Simulation

A command-line simulation of a building with several elevators. Floor calls are
dispatched to elevators by a swappable algorithm, and floor displays update as
the elevators move.

Design patterns: **State**, **Mediator**, **Strategy**, **Observer**.

> Status: project skeleton. Shared types and interfaces are in place; each team
> member fills in their own part on a feature branch.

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
```

(Available once `elevator.cli.Main` is added.)

## Project structure

```
src/main/java/elevator/
  model/      Request, Direction, RequestType       (shared)
  core/       Elevator                              (Person 1)
  state/      ElevatorState + concrete states       (Person 1)
  mediator/   ElevatorMediator, ElevatorController,
              FloorPanel                            (Person 2)
  strategy/   DispatchStrategy + 3 strategies       (Person 2)
  observer/   ElevatorSubject, ElevatorObserver,
              FloorDisplay, ElevatorPanelDisplay    (Person 3)
  cli/        SimulationCLI, Main                   (Person 3)
```

## Workflow

- Work on your own branch: `feature/state`, `feature/mediator-strategy`, `feature/observer-cli`.
- `main` only changes through Pull Requests approved by at least one other member.
- Changing a shared interface needs the agreement of all three members.
