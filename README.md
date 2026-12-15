# Campus Event Tracker

A CSC443 Software Engineering team project at Augsburg University. The application provides a central place to browse, search, create, and delete campus events using a browser interface backed by Spring Boot and a relational database.

**Team:** Iymen Mohamed, Samson Gyasi, Abshir Edow.

## Features

- Browse campus events and filter by title, category, location, or date.
- Create events through a browser form using available campus locations.
- Delete events through the browser with a confirmation step.
- Validate event details and time ranges on the server.
- Run the application and MySQL together using Docker Compose.
- Login UI prototype (not functional authentication or authorization).

The final event-management features and updated login navigation are included in the submitted version. The December 15, 2026 browser walkthrough verified event creation, search, deletion, and login navigation in an isolated H2 database. This is a local academic project, not a production deployment.

## Architecture

```text
Browser (HTML / CSS / JavaScript)
          |  HTTP / JSON
Spring Boot REST controllers
          |  JdbcTemplate
MySQL 8.4 (Docker) / H2 (native default)
```

The Docker build packages the frontend into the Spring Boot application's static resources. The browser and API share one origin. The database stores events and locations, with events referencing a location.

**Stack:** Java 21, Spring Boot 4.1.1, Spring Web MVC, Spring JDBC, MySQL, H2, HTML, CSS, JavaScript, Maven Wrapper, Docker Compose, JUnit and MockMvc.

## Run locally (recommended: Docker Compose)

Prerequisites: Git, Docker Desktop or Docker Engine with Compose, and a browser. This method does not require a separate Java, Maven, or MySQL installation.

```bash
git clone https://github.com/iymen-stack/campus-event-tracker.git
cd campus-event-tracker
```

Create a local configuration file:

Windows PowerShell:

```powershell
Copy-Item .env.example .env
notepad .env
```

macOS/Linux:

```bash
cp .env.example .env
```

Edit `.env` and replace `DB_PASSWORD` and `DB_ROOT_PASSWORD` with different development-only passwords. Never commit `.env`. Set `APP_PORT` to an unused port if 8080 is already occupied.

With Docker running:

```bash
docker compose config --quiet
docker compose up --build -d
docker compose ps
```

Open [http://localhost:8080/](http://localhost:8080/) to use the site, or [http://localhost:8080/api/events](http://localhost:8080/api/events) to inspect the event data. Use the configured `APP_PORT` if you changed it.

Compose starts a private MySQL instance and waits for its health check before starting the app. The seed script initializes a new database volume once. Existing volumes keep their data and credentials; changing `.env` or the seed does not automatically migrate them.

To inspect logs or stop the app:

```bash
docker compose logs --tail=100 app
docker compose logs --tail=100 db
docker compose down
```

`docker compose down` preserves the database volume. Avoid `docker compose down -v` unless you intentionally want to delete local data. Legacy SQL exports and the initialization seed are not safe migrations for an existing database.

## REST API

| Method | Endpoint | Behavior |
| --- | --- | --- |
| GET | `/api/events` | List events with location names. |
| GET | `/api/locations` | List available location IDs and names. |
| POST | `/api/events` | Create a validated event; returns 201 on success, 400 for invalid input or an unknown location. |
| DELETE | `/api/events/{id}` | Delete an event; returns 204 on success, 404 if not found, 400 for an invalid ID. |

Example JSON for `POST /api/events` (`Content-Type: application/json`):

```json
{
  "title": "Coding Night",
  "category": "Student Activities",
  "locationId": 8,
  "startTime": "2026-12-18T17:00:00",
  "endTime": "2026-12-18T19:00:00"
}
```

Use an existing ID from `/api/locations`. The title must be nonblank and at most 150 characters, category is optional and limited to 50 characters, and the end time must follow the start time. The GET response uses snake_case fields (such as `event_id`, `location_name`, `start_time`), while POST accepts camelCase request fields.

## Tests

From the `backend/` directory with JDK 21 or a compatible JDK:

```powershell
.\mvnw.cmd test
```

On macOS/Linux use `./mvnw test`.

The test suite includes controller tests for event creation, validation, unknown locations, deletion, and location listing, plus application-context, H2 seed, and event lifecycle integration tests. The lifecycle tests exercise creation, retrieval, deletion, and invalid requests through MockMvc with a real in-memory H2 database. On December 15, 2026, all 16 automated tests passed (zero failures, errors, or skipped tests). The seed integration test asserts that the events API returns 100 events from the bundled H2 dataset. The December 15 browser walkthrough began with 100 events and 20 locations, created a temporary event, found it by name, deleted it, and confirmed the event count returned to 100. It also verified navigation to the updated login interface. H2 results do not independently verify the final MySQL deployment.

## Repository layout

```text
backend/        Spring Boot API, SQL resources, Maven wrapper, tests
frontend/       Event interface and login prototypes
docker/db/      Initial MySQL seed
docs/           Additional development notes
scripts/        Optional native Java/MySQL startup helpers
Dockerfile      Two-stage Java build
compose.yaml    Application and database services
.env.example    Local configuration template
```

Native Spring Boot configuration defaults to an in-memory H2 database. The optional native startup scripts instead target a configured local MySQL instance. Prefer Docker Compose for running the complete frontend and database together; opening `frontend/index.html` as a local file does not provide the API origin.

## Project status and limitations

This is a university team project, not a production service. Login screens are UI prototypes; neither real credential verification nor access control is implemented. Create and delete endpoints are not protected by authentication. Do not deploy this application publicly or enter real credentials into the prototype.

The Windows Docker setup previously returned HTTP 200 for the homepage and events API (November 16, 2026). The December 15 browser walkthrough used the final testing branch before it was merged into main, with an isolated H2 database. A fresh final MySQL deployment and macOS installation have not been independently verified.

For additional Docker internals and troubleshooting, see [Docker development notes](docs/docker-local-development.md). Those notes retain historical verification and branch information; the setup instructions above reflect the current main branch.
