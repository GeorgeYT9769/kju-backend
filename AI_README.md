# Kju API — Frontend Integration Guide

This document is the API contract for an AI agent or frontend developer building a client for Kju. Treat the running API as authoritative if behavior differs from this guide. The API is a Spring Boot JSON REST service backed by MySQL.

## Connection and conventions

- Default API base URL: `http://localhost:8080`.
- All routes below are relative to the base URL. There are no documented query parameters, pagination, or version prefix.
- Send JSON with `Content-Type: application/json`; request JSON responses with `Accept: application/json`.
- Property names use `camelCase`. IDs and numeric counters are JSON numbers; booleans are JSON booleans; nullable fields are returned as `null`.
- Dates use `YYYY-MM-DD`. Date-time values are ISO-8601 local date-time strings (no timezone offset in the returned value).
- Encode dynamic path segments (especially names and codes) as URL path segments.
- Successful object/list requests return `200 OK`. Successful desk creation and POST/PATCH operations that return an object also return `200 OK`. Successful assignment `PUT`/`DELETE` and desk `DELETE` return `204 No Content` with an empty body.

## Authentication

Every API request must include the `X-API-Password` header. The server reads the expected value from its `API_PASSWORD` environment variable and does not start if it is missing. A missing or incorrect password returns `401 Unauthorized` with the standard error structure, for example `{ "status": 401, "message": "Missing or invalid API password" }`.

Keep the password out of source control and use HTTPS outside local development. Do not embed this shared password in a public frontend bundle: browser users can inspect it. Use it only with trusted clients, or put a server-side proxy/user authentication in front of a public frontend.

Example request:

```http
GET /branches HTTP/1.1
Host: localhost:8080
Accept: application/json
X-API-Password: <your API_PASSWORD value>
```

## JSON models

### Branch

```json
{
  "id": 1,
  "name": "Central",
  "code": "CTR",
  "isActive": true,
  "createdAt": "2026-12-03"
}
```

`createdAt` is a date. Branch codes are unique. Branch name is limited to 100 characters and code to 20 characters when creating a branch. Branch list and lookup responses include inactive branches too.

### Service

```json
{
  "id": 1,
  "name": "Packages",
  "prefix": "P",
  "isActive": true
}
```

`prefix` is a single letter; creation accepts a letter and stores its uppercase form. The name is limited to 50 characters. Creating a service makes it active. `GET /services` returns active services only; direct service lookups and desk-service listings are not restricted to active services.

### Desk

```json
{
  "id": 1,
  "branchId": 1,
  "deskNumber": 1,
  "status": "IDLE"
}
```

`status` is one of `CLOSED`, `IDLE`, `BUSY`, or `PAUSED`. New desks default to `CLOSED`. A desk number is a positive integer up to 65535 and is unique within its branch.

### Ticket

```json
{
  "branchCode": "CTR",
  "branchName": "Central",
  "serviceName": "Packages",
  "servicePrefix": "P",
  "ticketNumber": 1,
  "displayNumber": "P001",
  "deskNumber": null,
  "queueDate": "2026-12-03",
  "sessionPeriod": "PM",
  "called": false,
  "done": false,
  "createdAt": "2026-12-03T15:29:00",
  "calledAt": null
}
```

Ticket responses deliberately do not expose internal ticket or desk IDs. `ticketNumber` is a public positive number, unique and increasing within a branch; `displayNumber` combines the service prefix and number padded to at least three digits. `deskNumber` and `calledAt` are null until called. `called` is derived from whether `calledAt` exists. `sessionPeriod` is `AM` or `PM` and, with `queueDate`, is assigned by the server using `Europe/Bratislava` time when the ticket is created.

### Error

```json
{
  "status": 404,
  "message": "Ticket 1 in branch CTR not found"
}
```

The API maps invalid requests and malformed JSON to `400 Bad Request`, missing records to `404 Not Found`, and database constraint violations handled by the API to `409 Conflict`. Error responses use `{ "status": number, "message": string }`. Unexpected server/database failures can still result in `500 Internal Server Error`.

## Endpoint catalog

The endpoint list below is complete for the controllers in this project. Unless noted otherwise, response models are those described above and list responses are JSON arrays.

### Branches

| Method | Path | Request body | Success response | Behavior |
| --- | --- | --- | --- | --- |
| `GET` | `/branches` | — | `200`, `Branch[]` | Lists all branches, including inactive ones. |
| `GET` | `/branches/{name}` | — | `200`, `Branch` | Looks up a branch by exact name. URL-encode the name as a path segment. |
| `GET` | `/branches/code/{code}` | — | `200`, `Branch` | Looks up a branch by code. |
| `POST` | `/branches` | `CreateBranch` | `200`, `Branch` | Creates a branch. `isActive` defaults to `true`. |

`CreateBranch`:

```json
{
  "name": "Central",
  "code": "CTR",
  "isActive": true
}
```

`name` and `code` are required and non-blank. Values are trimmed; `name` must be at most 100 characters and `code` at most 20. `isActive` is optional and defaults to `true`.

### Services

| Method | Path | Request body | Success response | Behavior |
| --- | --- | --- | --- | --- |
| `GET` | `/services` | — | `200`, `Service[]` | Lists active services, ordered by name. |
| `GET` | `/services/{id}` | — | `200`, `Service` | Looks up a service by numeric ID. |
| `GET` | `/services/name/{name}` | — | `200`, `Service` | Looks up a service by exact name. URL-encode the name as a path segment. |
| `GET` | `/services/prefix/{prefix}` | — | `200`, `Service` | Looks up a service by its one-character prefix. |
| `POST` | `/services` | `CreateService` | `200`, `Service` | Creates an active service. |

`CreateService`:

```json
{
  "name": "Packages",
  "prefix": "P"
}
```

`name` must be non-blank and at most 50 characters. `prefix` must be a single letter; the server stores it uppercase. The database requires service prefixes to be unique.

### Desks

| Method | Path | Request body | Success response | Behavior |
| --- | --- | --- | --- | --- |
| `GET` | `/desks/{id}` | — | `200`, `Desk` | Looks up a desk by numeric ID. |
| `GET` | `/branches/{branchId}/desks` | — | `200`, `Desk[]` | Lists desks for a branch, ordered by desk number. |
| `GET` | `/branches/{branchId}/desks/{deskNumber}` | — | `200`, `Desk` | Looks up a desk by branch ID and desk number. |
| `POST` | `/desks` | `CreateDesk` | `200`, `Desk` | Creates a desk; its initial status is `CLOSED`. |
| `PATCH` | `/desks/{id}/status` | `UpdateDeskStatus` | `200`, `Desk` | Replaces the desk status. |
| `DELETE` | `/desks/{id}` | — | `204`, empty | Deletes a desk. Its desk-service assignments are removed by the database. Tickets are retained, but their desk assignment becomes null. |

`CreateDesk`:

```json
{
  "branchId": 1,
  "deskNumber": 1
}
```

Both values must be positive; `deskNumber` must not exceed 65535. `UpdateDeskStatus`:

```json
{
  "status": "IDLE"
}
```

Allowed statuses: `CLOSED`, `IDLE`, `BUSY`, `PAUSED`.

### Desk-service assignments

| Method | Path | Request body | Success response | Behavior |
| --- | --- | --- | --- | --- |
| `GET` | `/desks/{deskId}/services` | — | `200`, `Service[]` | Lists services assigned to the desk, ordered by service name. |
| `GET` | `/services/{serviceId}/desks` | — | `200`, `Desk[]` | Lists desks assigned to the service, ordered by branch ID then desk number. |
| `PUT` | `/desks/{deskId}/services/{serviceId}` | — | `204`, empty | Assigns the service to the desk. No request body is used. |
| `DELETE` | `/desks/{deskId}/services/{serviceId}` | — | `204`, empty | Removes the assignment; returns `404` if this assignment does not exist. |

Assignments are required for a desk to call a ticket for that service. The endpoint does not change the desk status. Assigning an already-assigned service may violate the database's unique key and return `409`.

### Tickets

| Method | Path | Request body | Success response | Behavior |
| --- | --- | --- | --- | --- |
| `POST` | `/tickets` | `CreateTicket` | `200`, `Ticket` | Creates a ticket for an active branch and active service. The server assigns the date and session. |
| `GET` | `/tickets/active` | — | `200`, `Ticket[]` | Lists all tickets where `done` is false, across branches. |
| `GET` | `/branches/{branchCode}/tickets/active` | — | `200`, `Ticket[]` | Lists all not-done tickets for this branch, both waiting and called. |
| `GET` | `/branches/{branchCode}/tickets/waiting` | — | `200`, `Ticket[]` | Lists not-done tickets that have not been called. |
| `GET` | `/branches/{branchCode}/tickets/{ticketNumber}` | — | `200`, `Ticket` | Looks up a ticket by branch code and public ticket number. |
| `GET` | `/branches/{branchCode}/desks/{deskNumber}/tickets` | — | `200`, `Ticket[]` | Lists not-done tickets assigned to that branch desk. |
| `POST` | `/branches/{branchCode}/tickets/{ticketNumber}/call` | `CallTicket` | `200`, `Ticket` | Calls a waiting ticket at the specified desk. |
| `PATCH` | `/branches/{branchCode}/tickets/{ticketNumber}/done` | `UpdateTicketDone` | `200`, `Ticket` | Sets or clears the ticket's done flag. |

`CreateTicket`:

```json
{
  "branchCode": "CTR",
  "servicePrefix": "P"
}
```

Both fields are required; `branchCode` is trimmed and `servicePrefix` must be one letter (stored uppercase). The branch and service must both be active. A ticket is created waiting (`called: false`, `done: false`, `deskNumber: null`).

`CallTicket`:

```json
{
  "deskNumber": 1
}
```

The ticket number and desk number must be positive. The desk must belong to the same branch and have an assignment for the ticket's service. A ticket cannot be called again after it has already been called or completed. The call operation records the desk and call time; it does not change the desk's status.

`UpdateTicketDone`:

```json
{
  "done": true
}
```

`done` is required. Setting it to `true` is only allowed after the ticket has been called. Setting it to `false` reopens a completed ticket; its original desk and call time remain. A reopened ticket appears again in active/desk results, but not in the waiting list because it has already been called.

Queue lists are ordered with waiting tickets first by creation time ascending, followed by called tickets by call time descending. Marking a ticket done removes it from active, waiting, and desk ticket lists. The database has no API to delete branches, services, or tickets, and there is no endpoint to edit branch/service fields.

## Typical frontend workflows

### Public ticket kiosk

1. Load active branches with `GET /branches` and active services with `GET /services`.
2. Submit `POST /tickets` with the selected branch code and service prefix.
3. Show the returned `displayNumber` and optionally `branchName` and `serviceName`.

### Branch queue board

1. Load `GET /branches/{branchCode}/tickets/active` to show all not-done tickets for the branch.
2. Use `called` and `deskNumber` to distinguish waiting and called tickets. Refresh this endpoint after ticket actions or on the desired polling interval.

### Staff desk

1. Load branch desks with `GET /branches/{branchId}/desks` and the selected desk's services with `GET /desks/{deskId}/services`.
2. Load waiting tickets with `GET /branches/{branchCode}/tickets/waiting`.
3. Call one using `POST /branches/{branchCode}/tickets/{ticketNumber}/call` and body `{ "deskNumber": number }`.
4. Complete it using `PATCH /branches/{branchCode}/tickets/{ticketNumber}/done` and body `{ "done": true }`.

No push/websocket updates are provided by the API; clients that need live queue state must poll an appropriate GET endpoint.

## Scope and implementation notes

- There are no branch or service update/delete routes, and no ticket delete route. Do not build UI actions that imply these operations exist.
- Branch listing includes inactive branches, while service listing includes active services only. Ticket creation separately enforces that the chosen branch and service are active.
- The service/desk relationship is maintained through the desk-service assignment routes; it is not embedded in either `Branch` or `Desk` responses.
- Source of truth: the REST controllers and records in `src/main/java/sk/upjs/dbs/kju/`.