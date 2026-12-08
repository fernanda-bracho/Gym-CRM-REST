# Gym CRM – REST API

REST back end for a gym CRM built with **Spring Boot 4**, **Spring MVC**, **Hibernate/JPA** and an in-memory **H2** database. It manages trainees, trainers and trainings, with HTTP Basic authentication, validation, centralized error handling, request logging with a per-call transaction id, and Swagger documentation.

## Tech stack

- Java 17, Gradle
- Spring Boot 4 (Spring MVC, Spring Data JPA, Bean Validation)
- Hibernate 7 / H2
- springdoc-openapi (Swagger UI)
- JUnit 5, Mockito, MockMvc, JaCoCo

## Running

```bash
./gradlew bootRun
```

The API listens on `http://localhost:8080`. Swagger UI: `http://localhost:8080/swagger-ui/index.html`.

## Authentication

Every endpoint except the two registrations requires HTTP Basic authentication (`Authorization: Basic base64(username:password)`).
The authenticated user must match the username in the path (a trainee cannot read another profile). `GET /api/login` is the exception: as the task requires, it takes `username` and `password` as query parameters.

## Endpoints

| # | Method | Path | Description |
|---|--------|------|-------------|
| 1 | POST | `/api/trainees` | Register a trainee (returns username and password) |
| 2 | POST | `/api/trainers` | Register a trainer (returns username and password) |
| 3 | GET | `/api/login?username=&password=` | Login |
| 4 | PUT | `/api/login` | Change password |
| 5 | GET | `/api/trainees/{username}` | Trainee profile with its trainers |
| 6 | PUT | `/api/trainees/{username}` | Update trainee profile |
| 7 | DELETE | `/api/trainees/{username}` | Delete trainee (and its trainings) |
| 8 | GET | `/api/trainers/{username}` | Trainer profile with its trainees |
| 9 | PUT | `/api/trainers/{username}` | Update trainer profile (specialization is read-only) |
| 10 | GET | `/api/trainees/{username}/unassigned-trainers` | Active trainers not assigned to the trainee |
| 11 | PUT | `/api/trainees/{username}/trainers` | Replace the trainee's trainers list |
| 12 | GET | `/api/trainees/{username}/trainings` | Trainee trainings (optional `from`, `to`, `trainerName`, `trainingType`) |
| 13 | GET | `/api/trainers/{username}/trainings` | Trainer trainings (optional `from`, `to`, `traineeName`) |
| 14 | POST | `/api/trainings` | Add a training |
| 15 | PATCH | `/api/trainees/{username}/active` | Activate / deactivate a trainee (`{"active": true}`) |
| 16 | PATCH | `/api/trainers/{username}/active` | Activate / deactivate a trainer |
| 17 | GET | `/api/training-types` | List training types |

Dates use the format `yyyy-MM-dd`. Successful calls answer `200`.

## Business rules

- Usernames (`First.Last`, with a serial number if taken) and 10-character passwords are generated on registration.
- The username can never be changed.
- A person cannot be both a trainer and a trainee: registering a profile whose name already exists on the other side returns `409`.
- Trainings cannot be updated or deleted through the API. Deleting a trainee removes its trainings.
- A training can only be created by its own trainee or trainer.

## Error handling

All errors use the same body:

```json
{ "status": 400, "error": "Bad Request", "message": "Validation failed", "details": ["firstName: must not be blank"] }
```

| Status | When |
|--------|------|
| 400 | Validation errors, malformed JSON, invalid parameters |
| 401 | Missing or wrong credentials, or credentials of another user |
| 404 | Entity not found (for example an unknown trainer in a trainers list) |
| 409 | Trainer/trainee name conflict |
| 500 | Unexpected error (details are only written to the log) |

## Logging

- **Transaction level:** every call gets a `transactionId` (MDC), written in every log line and returned in the `X-Transaction-Id` response header.
- **REST call level:** one line per call with endpoint, request, status and response (INFO for 2xx, WARN for 4xx, ERROR for 5xx). Error responses include the message.
- Passwords are masked (`***`) in query strings, request bodies and responses, and the `Authorization` header is never logged.
- Output goes to the console and to `logs/gym-crm.log` (rolling).

## Tests

```bash
./gradlew clean build
```

- Unit tests with Mockito (services, mapper, credentials parser, masker).
- Controller tests with standalone MockMvc, including the error handler and the logging filter.
- Integration tests with the full application context and H2.
- JaCoCo enforces at least 80% line coverage. Report: `build/reports/jacoco/test/html/index.html`.

## Project structure

```
com.gymcrm
├── config        OpenAPI configuration, demo runner
├── dao           Generic DAO + JPA implementations (EntityManager)
├── exception     EntityNotFoundException, ProfileConflictException
├── model         User, Trainee, Trainer, Training, TrainingType
├── service       Services, authentication, account support
├── util          Username/password generators, entity validator
└── web
    ├── controller  REST controllers with Swagger annotations
    ├── dto         Request/response records
    ├── error       Global exception handler
    ├── logging     Logging filter and sensitive-data masker
    ├── mapper      Manual model <-> DTO mapper
    └── security    Basic credentials parser
```
