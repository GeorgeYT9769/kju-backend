# Kju API

A Spring Boot REST API for branches, services, desks, and a simple ticket queue. The API uses JSON and is available at `http://localhost:8080` by default.

## Run locally

Requirements: Java 25, Docker, and Docker Compose.

Start MySQL and the API:

```shell
docker compose up -d mysql
./mvnw spring-boot:run
```

On Windows, run `mvnw.cmd spring-boot:run` instead. The Compose service exposes MySQL on port `3307`; `init.sql` creates the schema when MySQL initializes a new database. Run tests with `./mvnw test` (Windows: `mvnw.cmd test`).

## API

### Branches

| Method | Path | Description |
| --- | --- | --- |
| `GET` | `/branches` | List branches |
| `GET` | `/branches/{name}` | Find a branch by name |
| `GET` | `/branches/code/{code}` | Find a branch by code |

### Services

| Method | Path | Description |
| --- | --- | --- |
| `GET` | `/services/{id}` | Find a service by ID |
| `GET` | `/services/name/{name}` | Find a service by name |
| `GET` | `/services/prefix/{prefix}` | Find a service by one-character prefix |

### Desks and desk services

| Method | Path | Description |
| --- | --- | --- |
| `GET` | `/desks/{id}` | Get a desk by ID |
| `GET` | `/branches/{branchId}/desks` | List desks in a branch |
| `GET` | `/branches/{branchId}/desks/{deskNumber}` | Find a desk by its branch and displayed number |
| `POST` | `/desks` | Create a desk with `{"branchId":1,"deskNumber":1}` |
| `PATCH` | `/desks/{id}/status` | Set status to `CLOSED`, `IDLE`, `BUSY`, or `PAUSED` (body: `{"status":"IDLE"}`) |
| `DELETE` | `/desks/{id}` | Delete a desk |
| `GET` | `/desks/{deskId}/services` | List services assigned to a desk |
| `GET` | `/services/{serviceId}/desks` | List desks assigned to a service |
| `PUT` | `/desks/{deskId}/services/{serviceId}` | Assign a service to a desk |
| `DELETE` | `/desks/{deskId}/services/{serviceId}` | Remove a service assignment |

### Tickets

| Method | Path | Description |
| --- | --- | --- |
| `POST` | `/tickets` | Create a ticket; requires `branchId`, `serviceId`, `queueDate` (`YYYY-MM-DD`), and `sessionPeriod` (`AM` or `PM`) |
| `GET` | `/tickets/active` | List all tickets not marked done |
| `GET` | `/tickets/{id}` | Get a ticket by ID |
| `GET` | `/tickets/branch/{branchId}/date/{queueDate}/session/{sessionPeriod}` | List not-done tickets for a branch and session |
| `GET` | `/tickets/desk/{deskId}` | List not-done tickets assigned to a desk |
| `POST` | `/tickets/{id}/accept` | Assign an unassigned ticket to a desk; body: `{"deskId":1}` |
| `PATCH` | `/tickets/{id}/done` | Set the done flag; body: `{"done":true}` |

Example ticket creation:

```json
{
  "branchId": 1,
  "serviceId": 2,
  "queueDate": "2026-12-01",
  "sessionPeriod": "AM"
}
```

Ticket responses include `ticketNumber`, `deskId`, and `deskNumber` (null until assigned), as well as `done` and the queue identifiers. Ticket numbers are scoped to a branch, service, date, and session. Marking a ticket `done: true` removes it from active listings; set it to `false` to reopen it.

Invalid requests return `400`, missing records return `404`, and database constraint violations return `409`.