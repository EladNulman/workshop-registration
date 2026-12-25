# Workshop Registration System - EX4, Part I: Spring Boot Evolution

The workshop registration system of EX3 as a server: it keeps running, and other programs talk to it over HTTP
with a REST API (Spring Boot 3.5). The data is kept in memory, so it is lost when the server stops;
the database comes in Part II.

## Requirements

- JDK 25
- Maven 3.9 or newer

## Project structure

```
root                  aggregator + top parent (this folder)
|-- core              aggregator + parent of the implementation modules
|   |-- model-impl    implementation of the model interfaces (plain objects, not beans)
|   `-- logic-impl    the facade, the managers and the repository - the rules, with no HTTP in them
|-- app               the Spring Boot server; builds the executable jar workshop-server.jar
|-- client            a small Java program that talks to the server over HTTP; builds workshop-client.jar
|-- libs              the jars we received from the course
|-- postman           a Postman collection that walks through the whole API
`-- openapi.yaml      the REST contract we received from the course
```

## One-time setup: install the course jars into the local repository

The two API jars are not on Maven Central, so they are copied into the local repository (the `.m2` folder) once on
every computer. Run in the root folder of the project:

```
mvn install:install-file "-Dfile=libs/model-3.0.jar" "-DgroupId=patmal.workshops" "-DartifactId=model" "-Dversion=3.0" "-Dpackaging=jar" "-DgeneratePom=true"

mvn install:install-file "-Dfile=libs/logic-3.0.jar" "-DgroupId=patmal.workshops" "-DartifactId=logic" "-Dversion=3.0" "-Dpackaging=jar" "-DgeneratePom=true"
```

`-DgeneratePom=true` is needed: the pom inside the jars points to a parent that does not exist on our computers.
The tester does not have to be installed.

## Build

```
mvn clean install
```

This runs the unit tests and builds `app/target/workshop-server.jar`. One of the tests (`CourseTesterTest`) starts the
server on a free port and runs the course tester against it, so a build that succeeds also passed the tester.

## Run

```
java -jar app/target/workshop-server.jar
```

The server listens on port 8080. With the server running, in another terminal:

```
java -jar libs/workshop-tester-4.0.jar http://localhost:8080     the tester; must end with RESULT: ALL OK
java -jar client/target/workshop-client.jar                      the Java client: performs a scenario and prints it
```

For Postman, import `postman/workshop-server.postman_collection.json` and use "Run collection", or send the requests
one by one, in order. The last request (the CSV import) needs a file: choose `postman/students.csv` in its Body tab.

## How a request is handled

```
HTTP request
   |
controller      app, package ...app.web    only HTTP: DTO in, call the system, DTO out
   |
facade, managers    logic-impl             the rules, and the cascades of the deletes
   |
repository      logic-impl                 the only one that holds data (in memory)
```

- **DTOs** (`...app.dto`): the model objects point at each other in circles, so they are never written to an answer.
  `DtoMapper` converts them to DTOs, in which objects refer to each other by id.
- **Validation**: the annotations on the request DTOs check the form of a request. The logic checks the same limits
  again (`Limits`, `Validation`), because the lines of an imported CSV file do not pass through a DTO.
- **Errors**: the logic throws an exception that tells the kind of the failure, and `ApiExceptionHandler` is the one
  place that turns it into an answer (`application/problem+json`). All four are subclasses of
  `IllegalArgumentException`, as the Java API requires.

  | Exception                 | Status | For example                                         |
  |---------------------------|--------|-----------------------------------------------------|
  | `InvalidRequestException` | 400    | an invalid e-mail, the same id twice in a list      |
  | `NotFoundException`       | 404    | an unknown id, in the path or in the body           |
  | `ConflictException`       | 409    | an id that is taken, a student already in a team    |
  | `RuleViolationException`  | 422    | a team of 4, a workshop without an instructor       |

  When a request to create a team is wrong in more than one way, the checks run in this order: 400, 404, 409, 422.
- **Concurrency**: the server handles requests on several threads. Every method of the facade is `synchronized`, and
  a controller that needs several steps (find, change, convert to a DTO) does them in `synchronized (system)` - the
  same lock. So the operations run one at a time, and an answer never mixes two states of the data.
- **Paging**: the parameters `page`, `size` and `sort` are ignored in Part I, and every list is one page.

## Changed since EX3

- The instructor of a workshop cannot be replaced any more (409). Until EX3 the workshop moved to the new instructor.
- Ids, names and descriptions are now limited, as the contract says.
- `application.properties` moved from `logic-impl` to `app`. The bridge (`WorkshopSystemFactory`) still works: without
  the file, the defaults in the `@Value` expressions are used.
- The command line program is replaced by the server.

## Configuration

The settings are in `app/src/main/resources/application.properties`: the port, the limits of EX3
(`team.min-students`, `team.max-students`, `instructor.max-students`), strict JSON, and Actuator.

The command line beats the file. With this, a team of 3 students is answered with 422:

```
java -jar app/target/workshop-server.jar --team.max-students=2
```

The `dev` profile adds `application-dev.properties` on top of the file: debug log lines for every request, and a report
every 10 seconds instead of 30.

```
java -jar app/target/workshop-server.jar --spring.profiles.active=dev
```

The difference is seen in the log: send any request, and lines of level `DEBUG` appear only with the profile.

## Actuator

Only `health`, `info` and `metrics` are exposed:

- `/actuator/health` - `{"status":"UP"}`
- `/actuator/info` - the name and the version. Maven writes the version of the project into
  `application.properties` during the build (`@project.version@`).
- `/actuator/metrics/http.server.requests` - `COUNT` is the number of requests that were handled.

## Bonus tasks

- **Scheduled report**: `ReportJob` writes the numbers of the system to the log every 30 seconds.
- **CSV import**: `POST /api/students/import`.
- **Generated documentation**: with the server running, http://localhost:8080/swagger-ui.html is the interactive page
  and http://localhost:8080/v3/api-docs is the description itself, generated by springdoc from the code.

  Differences between the generated description and the contract (`openapi.yaml`):
  1. The generated one knows only the successful answers, and lists even the creating requests as 200. The contract
     lists 201 with the `Location` header, and the errors 400, 404, 409 and 422. The status of a created object is
     chosen inside the method, and the errors are created in `ApiExceptionHandler`, so the signatures of the
     controllers do not show them.
  2. In the answers of the generated one no field is required or nullable, while the contract says that
     `teamId` of a student is always there and may be `null`. A Java type does not say if a value can be null.
  3. The generated one does not have the parameters `page`, `size` and `sort`, because in Part I the controllers do not
     read them.
