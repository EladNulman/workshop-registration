# Workshop Registration System - EX2: Maven Evolution

The workshop registration system of EX1, as a Maven multi-module project.

## Requirements

- JDK 25
- Maven 3.9 or newer

## Project structure

```
root                  aggregator + top parent (this folder)
|-- core              aggregator + parent of the implementation modules
|   |-- model-impl    implementation of the model interfaces
|   `-- logic-impl    implementation of WorkshopSystem
|-- app               the command line application; builds the uber jar workshop-cli.jar
`-- libs              the jars we received from the course
```

## One-time setup: install the course jars into the local repository

The API jars are not on Maven Central, so Maven cannot download them.
They have to be copied into the local repository (the `.m2` folder) once on every computer,
with the `install:install-file` goal.

Run these commands in the root folder of the project (the folder of this file):

```
mvn install:install-file "-Dfile=libs/model-2.0.jar" "-DgroupId=patmal.workshops" "-DartifactId=model" "-Dversion=2.0" "-Dpackaging=jar" "-DgeneratePom=true"

mvn install:install-file "-Dfile=libs/logic-2.0.jar" "-DgroupId=patmal.workshops" "-DartifactId=logic" "-Dversion=2.0" "-Dpackaging=jar" "-DgeneratePom=true"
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

This compiles all the modules in the right order, runs the unit tests and builds the uber jar
`app/target/workshop-cli.jar`: one jar with the application, our modules and all their dependencies.

## Run

```
java -jar app/target/workshop-cli.jar
```

The application fills a system with demo data and writes `instructors.json`, `students.json` and `teams.json`
into the current folder. The demo students are imported from a CSV file. Without arguments it is the
`students.csv` that is packed inside the jar; another file can be given as a program argument:

```
java -jar app/target/workshop-cli.jar app/src/main/resources/students.csv
```

The log lines on the console are configured in `app/src/main/resources/log4j2.xml`.
