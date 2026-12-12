# Workshop Registration System - EX3: Spring Evolution

The workshop registration system of EX2, built by the Spring container (Spring Framework 6, Spring core only).
The objects of the system are no longer created with `new` and connected by hand: they are beans, and the
container creates them, connects them with dependency injection and gives them their settings.

## Requirements

- JDK 25
- Maven 3.9 or newer

## Project structure

```
root                  aggregator + top parent (this folder)
|-- core              aggregator + parent of the implementation modules
|   |-- model-impl    implementation of the model interfaces (plain objects, not beans)
|   `-- logic-impl    implementation of WorkshopSystem, the Spring configuration, the settings and the bridge
|-- app               the command line application; builds the uber jar workshop-cli.jar
`-- libs              the jars we received from the course
```

## How the system is built

The logic (`core/logic-impl`, package `patmal.workshops.student.impl.logic`) is organized in three layers:

```
WorkshopSystemImpl (facade)        only passes every call to the right manager
        |
   managers                        InstructorManager, StudentManager, WorkshopManager, TeamManager,
        |                          ExportManager (JSON), ImportManager (CSV) - they hold the rules
        |
   RepositoryManager               the only one that stores and finds the data, and hands out the ids
   (InMemoryRepositoryManager)     of the workshops and the teams; today it keeps the data in maps
```

- The facade, the managers and the repository are beans (`@Component`, `@Repository`). Each one receives what
  it needs as constructor parameters (`@Autowired`); nothing creates them with `new`.
- `WorkshopSystemConfig` is the configuration class: `@ComponentScan` of the logic package, and
  `@PropertySource` of `application.properties`.
- The settings are in `core/logic-impl/src/main/resources/application.properties`. `TeamManager` receives them
  with `@Value` and checks them in a `@PostConstruct` method: settings that make no sense (for example a minimum
  larger than the maximum) stop the container from starting.
- `patmal.workshops.student.impl.WorkshopSystemFactory` is the bridge for code that does not use Spring
  (the course tester): `WorkshopSystemFactory.create()` starts a new container and returns its `WorkshopSystem`,
  so every call gives a new, empty, independent system.
- `Main` (in `app`) starts the container itself, takes the `WorkshopSystem` bean from it, and closes the
  container at the end (try-with-resources).

## Settings

| Key                      | Value | Meaning                                                              |
|--------------------------|-------|----------------------------------------------------------------------|
| `team.min-students`      | 1     | the fewest students in a team                                        |
| `team.max-students`      | 3     | the most students in a team                                          |
| `instructor.max-students`| 5     | the most students of one instructor, over all of their workshops     |

A team can also register only to a workshop that already has an instructor - that is a fixed rule, not a setting.

## One-time setup: install the course jars into the local repository

The course jars (the two API jars and the tester) are not on Maven Central, so Maven cannot download them.
They have to be copied into the local repository (the `.m2` folder) once on every computer,
with the `install:install-file` goal.

Run these commands in the root folder of the project (the folder of this file):

```
mvn install:install-file "-Dfile=libs/model-2.0.jar" "-DgroupId=patmal.workshops" "-DartifactId=model" "-Dversion=2.0" "-Dpackaging=jar" "-DgeneratePom=true"

mvn install:install-file "-Dfile=libs/logic-2.0.jar" "-DgroupId=patmal.workshops" "-DartifactId=logic" "-Dversion=2.0" "-Dpackaging=jar" "-DgeneratePom=true"

mvn install:install-file "-Dfile=libs/workshop-tester-3.0.jar" "-DgroupId=patmal.workshops" "-DartifactId=workshop-tester" "-Dversion=3.0" "-Dpackaging=jar" "-DgeneratePom=true"
```

Notes:

- The quotes are there so that the same commands work in cmd, PowerShell and bash.
- `-DgeneratePom=true` is needed. The jars carry the pom they were built with inside them
  (`META-INF/maven/...`), and without this flag `install-file` installs that pom. It points to a parent
  (`patmal.workshops:workshops-aggregator`) that does not exist on our computers, and the build then fails
  with "Could not find artifact patmal.workshops:workshops-aggregator". With the flag, Maven writes a
  minimal pom instead: only the groupId, artifactId and version.
- A minimal pom has no dependencies, so Maven knows nothing about what the jars depend on.
  This is why a module that uses `logic` declares `model` as well.

## Build

In the root folder:

```
mvn clean install
```

This compiles all the modules in the right order, runs the unit tests, builds the uber jar
`app/target/workshop-cli.jar` (one jar with the application, our modules and all their dependencies)
and finally runs the course tester.

The tester is part of the build: it runs in the `verify` phase of the `app` module, and the build fails
unless it ends with `RESULT: ALL OK`.

## Run

```
java -jar app/target/workshop-cli.jar
```

The application starts the Spring container, fills the system with demo data and writes `instructors.json`,
`students.json` and `teams.json` into the current folder. The demo students are imported from a CSV file.
Without arguments it is the `students.csv` that is packed inside the jar; another file can be given as a
program argument:

```
java -jar app/target/workshop-cli.jar app/src/main/resources/students.csv
```

The log lines on the console are configured in `app/src/main/resources/log4j2.xml`. Besides the lines of the
system, the log shows the container at work: the beans being created and connected, the settings being read
from `application.properties`, and at the end the container closing.

## Running the tester by hand

The uber jar holds our implementation and the API classes, so the tester needs nothing else:

```
java -cp "libs/workshop-tester-3.0.jar;app/target/workshop-cli.jar" patmal.workshops.main.Main
```

On Linux / macOS use `:` instead of `;`. The result must be `RESULT: ALL OK`.
The tester gets a new system from the bridge for every flow, so the log shows a container starting for each one.

## Bonus: changing a setting from the command line

```
java "-Dteam.max-students=2" -jar app/target/workshop-cli.jar
```

The demo team Beta has 3 students, so now it is rejected ("Too many students in the team: 3, the maximum is 2"), and no
file was changed.

Why this works: `@Value` does not read `application.properties` directly. It asks the environment of the
container, and the environment is a list of property sources that are searched in order. The Java system
properties (the `-D` options of the `java` command) are one of the first sources in that list, and the file
that `@PropertySource` loads is added after them. So the same key found in both places is taken from the
system properties, and the file only serves as the default. The log shows where every setting was found:
`Found key 'team.max-students' in PropertySource 'systemProperties'`.
(The `-D` options must come before `-jar`: everything after the jar name is passed to the program as arguments.)

## Bonus: the container closes

The in-memory repository has a `@PreDestroy` method. When `Main` closes the container, the last line of the
log tells how many students, teams and workshops the system held.
