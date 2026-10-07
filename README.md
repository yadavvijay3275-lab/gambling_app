# The Felt Table

The Felt Table is a college project: a browser-based, casino-style game lounge built to demonstrate a full-stack web application. Players register, receive demo credits, play simple games, and review their results.

> **Educational use only.** Credits are virtual and have no cash value. The project does not support real-money gambling, deposits, withdrawals, payments, or cash prizes.

## Features

- Registration and sign-in with a server-side HTTP session.
- A starting balance of 50,000 virtual credits for each new account.
- A dashboard showing the balance and up to five recent rounds.
- Server-side bet validation, credit balance updates, and game outcomes.
- Per-account game history, with access restricted to the signed-in user.
- Responsive HTML/CSS/JavaScript pages served by Spring Boot.

### Games

- **Slot Machine:** three randomly selected symbols. Three matching symbols award 5x the bet; a pair awards 2x; otherwise the round loses.
- **Guess the Number:** choose an integer from 1 to 10. A correct guess awards 5x the bet.
- **Three Cups:** choose cup 1, 2, or 3. Matching the server-selected winning cup awards 3x the bet.

The bet is deducted before the reward is credited. Rewards shown by the game API are gross credit payouts; they are not cash or net-profit amounts.

## Technology stack

- Java 17
- Spring Boot 3.5.6, Spring MVC, Spring Data JPA, Jakarta Bean Validation
- MySQL Connector/J for the runtime database
- MySQL for local application data; H2 and Spring Boot Test dependencies are available for tests
- Maven
- HTML, CSS, and vanilla JavaScript

## Architecture

The Spring Boot application serves the static frontend from `src/main/resources/static` and exposes JSON REST endpoints under `/api`. Controllers validate and route requests to services. Services implement authentication, credit/game rules, and history access. Spring Data JPA repositories persist `User` and `GameHistory` entities in MySQL. Authentication state is held in the servlet `HttpSession` cookie; the browser does not store an auth token.

## Project structure

```text
.
├── pom.xml
├── README.md
├── PRD.md
├── application-local.properties.example
└── src
    ├── main
    │   ├── java/com/gamble
    │   │   ├── controller/       # REST endpoints
    │   │   ├── dto/              # Request validation models
    │   │   ├── exception/        # JSON API error handling
    │   │   ├── model/            # JPA entities
    │   │   ├── repository/       # Spring Data repositories
    │   │   └── service/          # Authentication, games, history
    │   └── resources
    │       ├── application*.properties
    │       └── static/           # HTML, CSS, JavaScript
    └── test/java/com/gamble      # Controller and service tests
```

## MySQL database setup

Install and start MySQL locally, then create the application database:

```sql
CREATE DATABASE felt_table CHARACTER SET utf8mb4;
```

Use a local MySQL account with access to this database. The default JDBC URL is `jdbc:mysql://localhost:3306/felt_table`; set the database username and password through environment variables or a local properties file. Hibernate is configured with `ddl-auto=update` and creates/updates the entity tables when the application starts.

## Configuration

`src/main/resources/application.properties` reads these optional environment variables:

| Variable | Default |
| --- | --- |
| `DB_URL` | `jdbc:mysql://localhost:3306/felt_table` |
| `DB_USERNAME` | `root` |
| `DB_PASSWORD` | Empty |

Set these values in your shell before starting the application, or copy `application-local.properties.example` to `application-local.properties` and configure the local connection there. The local properties file is ignored by Git. Do not put actual credentials in tracked files.

For PowerShell, for example:

```powershell
$env:DB_URL = "jdbc:mysql://localhost:3306/felt_table"
$env:DB_USERNAME = "felt_table_app"
$env:DB_PASSWORD = "<your-local-password>"
```

The checked-in configuration enables SQL logging and uses schema auto-update for local development. Review database and logging settings before any deployment; this project is not production-hardened.

## Run the project

Prerequisites: Java 17, Maven, and a reachable MySQL instance.

```shell
mvn clean test
mvn spring-boot:run
```

Open `http://localhost:8080/register.html` to create an account, or `http://localhost:8080/login.html` to sign in. Maven builds the executable application with:

```shell
mvn clean package
java -jar target/the-felt-table-0.0.1-SNAPSHOT.jar
```

## API endpoints

All request/response bodies are JSON unless noted. Authenticated endpoints use the session cookie established by registration or login.

| Method | Path | Purpose |
| --- | --- | --- |
| `POST` | `/api/auth/register` | Register with `fullName`, `email`, `username`, and `password`; creates a session and initializes 50,000 credits. |
| `POST` | `/api/auth/login` | Sign in with `username` and `password`; creates a session. |
| `POST` | `/api/auth/logout` | Invalidate the current session. |
| `GET` | `/api/auth/me` | Return the current session's user or `401`. |
| `GET` | `/api/user/balance` | Return the authenticated user's credit balance. |
| `POST` | `/api/games/slot` | Play with `{"betAmount": 100}`. |
| `POST` | `/api/games/guess-number` | Play with `{"betAmount": 100, "guess": 7}`; guess range is 1-10. |
| `POST` | `/api/games/three-cups` | Play with `{"betAmount": 100, "selectedCup": 2}`; cup range is 1-3. |
| `GET` | `/api/history` | List the authenticated user's rounds, newest first. |
| `GET` | `/api/history/{id}` | Read one of the authenticated user's rounds. |

Game requests require a positive bet and sufficient credits. The game endpoints return the outcome, reward, and updated balance; errors use appropriate 4xx responses for validation, authentication, conflicts, and missing records.

## Authentication and security considerations

Authentication uses server-side `HttpSession` state; successful registration and login place the user ID in the session. The password field is excluded from `User` JSON serialization, and history reads verify that a record belongs to the signed-in user.

Passwords are hashed with BCrypt through Spring Security's `PasswordEncoder` before storage and verified with `PasswordEncoder.matches()`. API user responses omit the password field. Accounts created by an earlier version that stored plain-text passwords are not compatible with BCrypt login; reset or recreate those local demo accounts rather than retaining plain-text password storage. Also use a least-privilege database account, keep credentials out of Git, and deploy only behind HTTPS with production-appropriate session, database, and logging settings.

## Testing

Run the automated controller and service test suite with:

```shell
mvn clean test
```

The test suite covers authentication, user, game, and history controllers/services, including password hashing and verification. Tests run with the project's test configuration; they do not require a live production database.

## Future scope

Possible future work, not currently implemented, includes broader security hardening, stronger account/session controls, accessibility and usability improvements, and additional automated integration coverage. Any future game changes must continue to use virtual credits only.
