# Task Manager API

A full-featured backend for a **task tracking and collaboration** application, built with **Spring Boot 3**, **PostgreSQL**, and **JWT authentication**. Teams can create projects, assign tasks, comment, upload attachments, and receive real-time notifications over WebSockets.

---

## Features

- **User Auth** — Register, login, refresh tokens, logout (JWT-based, stateless)
- **Task Management** — Full CRUD, filtering by status/priority, sorting, keyword search, tagging
- **Team Collaboration** — Create teams, invite-code-based joining, member management
- **Comments** — Add, edit, delete per-task comments
- **Attachments** — Upload/delete files attached to tasks (local disk storage)
- **Real-time Notifications** — WebSocket (STOMP/SockJS) push when tasks are assigned, commented, or team events occur
- **API Docs** — Swagger UI auto-generated at `/swagger-ui.html`
- **Docker Ready** — Single `docker compose up` for full local stack

---

## Tech Stack

| Layer | Technology |
|-------|-----------|
| Framework | Spring Boot 3.2 |
| Language | Java 17 |
| Database | PostgreSQL 15 |
| ORM | Spring Data JPA / Hibernate |
| Auth | Spring Security + JWT (JJWT) |
| Real-time | Spring WebSocket + STOMP |
| Build | Maven |
| Docs | SpringDoc OpenAPI (Swagger UI) |
| Testing | JUnit 5, MockMvc |
| Containerisation | Docker + Docker Compose |

---

## Getting Started

### Prerequisites

- Java 17+
- Maven 3.9+
- PostgreSQL 15 **or** Docker

### Option A — Docker Compose (recommended)

```bash
git clone <your-repo-url>
cd taskmanager
docker compose up --build
```

The API will be available at `http://localhost:8080`.

### Option B — Run Locally

1. **Create the database**

```sql
CREATE DATABASE taskmanager;
```

2. **Configure environment** (or edit `application.properties`):

```bash
export DB_URL=jdbc:postgresql://localhost:5432/taskmanager
export DB_USERNAME=postgres
export DB_PASSWORD=password
export JWT_SECRET=YourSuperSecretKeyThatIsAtLeast256BitsLong!!
```

3. **Build and run**

```bash
mvn clean package -DskipTests
java -jar target/taskmanager-0.0.1-SNAPSHOT.jar
```

---

## API Documentation

Swagger UI is available at:

```
http://localhost:8080/swagger-ui.html
```

OpenAPI JSON spec:

```
http://localhost:8080/api-docs
```

All endpoints (except `/api/auth/**`) require a `Bearer <token>` header.

---

## API Endpoints

### Authentication — `/api/auth`

| Method | Path | Description |
|--------|------|-------------|
| POST | `/api/auth/register` | Register new user |
| POST | `/api/auth/login` | Login, receive tokens |
| POST | `/api/auth/refresh` | Refresh access token |
| POST | `/api/auth/logout` | Logout (client-side) |

### Users — `/api/users`

| Method | Path | Description |
|--------|------|-------------|
| GET | `/api/users/me` | Get own profile |
| PUT | `/api/users/me` | Update own profile |
| GET | `/api/users/{id}` | Get user by ID |

### Tasks — `/api/tasks`

| Method | Path | Description |
|--------|------|-------------|
| POST | `/api/tasks` | Create task |
| GET | `/api/tasks/{id}` | Get task by ID |
| PUT | `/api/tasks/{id}` | Update task |
| DELETE | `/api/tasks/{id}` | Delete task |
| PATCH | `/api/tasks/{id}/complete` | Mark as completed |
| GET | `/api/tasks/my` | My assigned tasks (paginated, filterable by `status`) |
| GET | `/api/tasks/team/{teamId}` | Tasks for a team |
| GET | `/api/tasks/search?keyword=` | Full-text search |

Query params for `/api/tasks/my`: `status`, `page`, `size`, `sortBy`, `sortDir`

### Teams — `/api/teams`

| Method | Path | Description |
|--------|------|-------------|
| POST | `/api/teams` | Create team |
| GET | `/api/teams/{id}` | Get team details |
| PUT | `/api/teams/{id}` | Update team (owner) |
| GET | `/api/teams/my` | Teams I belong to |
| POST | `/api/teams/join` | Join via invite code |
| DELETE | `/api/teams/{id}/leave` | Leave team |
| DELETE | `/api/teams/{id}/members/{userId}` | Remove member (owner) |
| POST | `/api/teams/{id}/invite-code/regenerate` | New invite code (owner) |

### Comments — `/api`

| Method | Path | Description |
|--------|------|-------------|
| POST | `/api/tasks/{taskId}/comments` | Add comment |
| GET | `/api/tasks/{taskId}/comments` | List comments (paginated) |
| PUT | `/api/comments/{id}` | Edit comment |
| DELETE | `/api/comments/{id}` | Delete comment |

### Attachments — `/api`

| Method | Path | Description |
|--------|------|-------------|
| POST | `/api/tasks/{taskId}/attachments` | Upload file (multipart) |
| GET | `/api/tasks/{taskId}/attachments` | List attachments |
| DELETE | `/api/attachments/{id}` | Delete attachment |

### Notifications — `/api/notifications`

| Method | Path | Description |
|--------|------|-------------|
| GET | `/api/notifications` | My notifications (paginated) |
| GET | `/api/notifications/unread-count` | Unread count |
| PATCH | `/api/notifications/read-all` | Mark all as read |
| PATCH | `/api/notifications/{id}/read` | Mark one as read |

---

## Real-time Notifications (WebSocket)

Connect with SockJS + STOMP:

```javascript
const socket = new SockJS('http://localhost:8080/ws');
const client = Stomp.over(socket);

client.connect({ Authorization: 'Bearer <token>' }, () => {
  client.subscribe('/user/queue/notifications', (message) => {
    console.log(JSON.parse(message.body));
  });
});
```

Notification events: `TASK_ASSIGNED`, `TASK_UPDATED`, `TASK_COMMENTED`, `TEAM_INVITED`, `TASK_DUE_SOON`

---

## Data Model

```
User ──< Task (assignee/creator)
User ──< Team (owner)
User >──< Team (members)
Team ──< Task
Task ──< Comment
Task ──< Attachment
User ──< Notification
```

**Task statuses:** `OPEN` → `IN_PROGRESS` → `COMPLETED` → `ARCHIVED`

**Task priorities:** `LOW`, `MEDIUM`, `HIGH`, `URGENT`

---

## Configuration

All sensitive config is externalised via environment variables:

| Variable | Default | Description |
|----------|---------|-------------|
| `DB_URL` | `jdbc:postgresql://localhost:5432/taskmanager` | Database URL |
| `DB_USERNAME` | `postgres` | DB user |
| `DB_PASSWORD` | `password` | DB password |
| `JWT_SECRET` | (insecure default) | **Change in production** |
| `JWT_EXPIRATION_MS` | `86400000` (24h) | Access token TTL |
| `JWT_REFRESH_EXPIRATION_MS` | `604800000` (7d) | Refresh token TTL |
| `UPLOAD_DIR` | `./uploads` | File storage path |
| `CORS_ORIGINS` | `http://localhost:3000` | Allowed origins |

---

## Running Tests

```bash
mvn test
```

Tests use an in-memory H2 database. No external services required.

---

## Project Structure

```
src/
├── main/java/com/taskmanager/
│   ├── config/          # Security, WebSocket, OpenAPI config
│   ├── controller/      # REST controllers
│   ├── dto/
│   │   ├── request/     # Incoming request DTOs
│   │   └── response/    # Outgoing response DTOs
│   ├── entity/          # JPA entities
│   ├── exception/       # Custom exceptions + global handler
│   ├── repository/      # Spring Data JPA repositories
│   ├── security/        # JWT utils, filters, UserDetails
│   └── service/impl/    # Business logic services
└── test/                # Integration tests (MockMvc)
```

---

## License

MIT
