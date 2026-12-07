# Workshop Booking

Two people see the last seat in a workshop and try to book it at the same time. How can the application accept exactly one registration? We will build up to that question one lesson at a time.

This is the `course` branch of Kontenjan. The Java classes, HTTP routes, database identifiers, tests, commit messages and course journal are in English.

## Run the starting project

Open `pom.xml` in IntelliJ IDEA. The project targets Java 21 and can also be built with JDK 25. The Maven wrapper is included.

```sh
./mvnw test
./mvnw spring-boot:run
```

The generated `contextLoads` test starts the Spring application context. The second command starts the web application on port 8080.

## Lesson 1 · List workshops

Add a public `GET /api/workshops` endpoint. Begin with one sample workshop and return a JSON array. A workshop with one seat left might look like this.

```json
[
  {"id": 1, "title": "PostgreSQL Query Plans", "capacity": 12, "remainingSeats": 1}
]
```

Try changing the remaining seat count to zero. The workshop should still appear in the list with a successful HTTP response.

## Course journal

- **Starting point.** Generated a Spring Boot 4.2.0 project with Spring Initializr, Spring Web MVC and its test starter.

After each lesson, add one sentence describing what changed and one command or test that demonstrates it.

## Course reference

The lesson sequence draws on Dan Vega’s *Spring Boot 4 Crash Course*. Workshop Booking is our own practice project. [Original course](https://www.youtube.com/watch?v=ABEEqNEGc7w) · [VegaCon](https://github.com/danvega/vegacon)
