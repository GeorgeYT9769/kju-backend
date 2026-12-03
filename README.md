# Kju API

A Spring Boot REST API for branches, services, desks, and a simple ticket queue. The API uses JSON and is available at `http://localhost:8080` by default.

## Run locally

Requirements: Java 25, Docker, and Docker Compose.

Before starting the API, set a private `API_PASSWORD` environment variable. In PowerShell, use `$env:API_PASSWORD = "replace-with-a-long-random-password"`; in bash or zsh, use `export API_PASSWORD="replace-with-a-long-random-password"`. The API will not start if this variable is missing.

Start MySQL and the API:

```shell
docker compose up -d mysql
./mvnw spring-boot:run
```

On Windows, run `mvnw.cmd spring-boot:run` instead. The Compose service exposes MySQL on port `3307`; `init.sql` creates the schema when MySQL initializes a new database. Run tests with `./mvnw test` (Windows: `mvnw.cmd test`).

## API

For the complete endpoint catalog, JSON structures, response codes, and frontend integration notes, see [AI_README.md](AI_README.md).

### Authentication

Every API request must include the `X-API-Password` header with the same value as the server's `API_PASSWORD` environment variable. Requests without the correct password receive `401 Unauthorized`. Use HTTPS whenever the API is reachable over a network, and do not commit the password.

PowerShell example:

```powershell
curl.exe -H "X-API-Password: $env:API_PASSWORD" http://localhost:8080/branches
```

Do not put a shared password in a public frontend bundle; browser users can inspect it. Use this shared password only for trusted clients, or put a server-side proxy/user authentication in front of a public frontend.

### Branches

| Method | Path | Description |
| --- | --- | --- |
| `GET` | `/branches` | List branches |
| `GET` | `/branches/{name}` | Find a branch by name |
| `GET` | `/branches/code/{code}` | Find a branch by code |
| `POST` | `/branches` | Create a branch with `{"name":"Central","code":"CTR"}`; optional `isActive` defaults to `true` |

### Services

| Method | Path | Description |
| --- | --- | --- |
| `GET` | `/services/{id}` | Find a service by ID |
| `GET` | `/services/name/{name}` | Find a service by name |
| `GET` | `/services/prefix/{prefix}` | Find a service by one-character prefix |
| `GET` | `/services` | List active service types |
| `POST` | `/services` | Create an active service type with `{"name":"Packages","prefix":"P"}` |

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
| `POST` | `/tickets` | Create a ticket with `{"branchCode":"CTR","servicePrefix":"P"}`; date and AM/PM session are assigned by the server |
| `GET` | `/tickets/active` | List all tickets not marked done across branches |
| `GET` | `/branches/{branchCode}/tickets/active` | List waiting and called tickets for a branch (board view) |
| `GET` | `/branches/{branchCode}/tickets/waiting` | List uncalled tickets for workers |
| `GET` | `/branches/{branchCode}/tickets/{ticketNumber}` | Get a ticket using its public number |
| `GET` | `/branches/{branchCode}/desks/{deskNumber}/tickets` | List not-done tickets assigned to a desk |
| `POST` | `/branches/{branchCode}/tickets/{ticketNumber}/call` | Call a waiting ticket at a desk; body: `{"deskNumber":1}` |
| `PATCH` | `/branches/{branchCode}/tickets/{ticketNumber}/done` | Mark a called ticket done; body: `{"done":true}` |

Example ticket creation:

```json
{
  "branchCode": "CTR",
  "servicePrefix": "P"
}
```

Ticket numbers are generated atomically and increase uniquely within each branch. Responses include a display label such as `P001`, branch and service names, the public `ticketNumber`, `deskNumber` (null until called), `calledAt`, and `done`; internal ticket and desk IDs are not returned. Waiting and called tickets remain on the branch active board until `done` is true. A desk must belong to the same branch and be assigned to that service through the desk-service API before it can call that ticket. The server stores the queue date and AM/PM session for each ticket using the `Europe/Bratislava` timezone. Set `done` to `false` to reopen a completed ticket.

For an existing database, back it up and run `ticket_queue_migration.sql` once before restarting the updated API. The migration assigns unique public numbers to existing tickets within each branch; ensure service prefixes are unique before applying it.

Invalid requests return `400`, missing records return `404`, and database constraint violations return `409`.