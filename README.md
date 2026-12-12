# Smart Task Manager

A full-stack task management app with AI-powered suggestions, a Kanban board, and an analytics dashboard.

![Java](https://img.shields.io/badge/Java-17-orange?logo=openjdk)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2-6DB33F?logo=springboot&logoColor=white)
![Angular](https://img.shields.io/badge/Angular-21-DD0031?logo=angular&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-8-4479A1?logo=mysql&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?logo=docker&logoColor=white)

---

## Features

- **Authentication**: register and log in with JWT access and refresh tokens
- **Task management**: create, edit, delete, and filter tasks, and change their status
- **Kanban board**: drag-and-drop tasks between status columns
- **Overdue tracking**: a dedicated view for tasks past their due date
- **Analytics dashboard**: task statistics and charts built with Chart.js
- **AI assistant**: task suggestions from the Kimi (Moonshot AI) API
- **API docs**: interactive Swagger UI

## Tech stack

| Layer    | Technologies |
|----------|--------------|
| Frontend | Angular 21, Angular Material, Angular SSR, ng2-charts / Chart.js, RxJS |
| Backend  | Spring Boot 3.2, Spring Security, Spring Data JPA, JJWT, Lombok, springdoc-openapi |
| Database | MySQL 8 |
| AI       | Kimi (Moonshot AI) `moonshot-v1-8k` |
| DevOps   | Docker, Docker Compose |

## Project structure

```
smart-task-manager/
├── backend/                 # Spring Boot REST API
│   └── src/main/java/com/smarttask/
│       ├── ai/              # AI suggestions (Kimi)
│       ├── analytics/       # Dashboard statistics
│       ├── auth/            # JWT authentication
│       └── task/            # Task CRUD
├── frontend/                # Angular application
│   └── src/app/
│       ├── ai/              # AI panel
│       ├── analytics/       # Dashboard
│       ├── auth/            # Login and register pages
│       ├── core/            # Guards, interceptors, services
│       ├── shared/          # Layout and models
│       └── tasks/           # Task list, Kanban, task modal
├── docker-compose.yml
└── .env.example
```

---

## Getting started

### Prerequisites

| Tool    | Version |
|---------|---------|
| Java    | 17+     |
| Maven   | 3.9+    |
| Node.js | 20+     |
| MySQL   | 8.0+    |

### 1. Clone the repository

```bash
git clone https://github.com/midobatlmios/smart-task-manager.git
cd smart-task-manager
```

### 2. Create the database

```sql
CREATE DATABASE smart_task_manager CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

Hibernate creates the tables automatically on the first run (`ddl-auto=update`).

### 3. Configure the backend

Edit `backend/src/main/resources/application.properties` if your MySQL credentials differ:

```properties
spring.datasource.username=root
spring.datasource.password=
```

Set the JWT signing key (required) and, to enable the AI features, your Kimi API key as environment variables. The JWT key must be Base64, at least 32 bytes (`openssl rand -base64 64` makes one):

```bash
# Linux / macOS
export APP_JWT_SECRET=your_base64_secret
export APP_KIMI_API_KEY=your_kimi_api_key

# Windows PowerShell
$env:APP_JWT_SECRET="your_base64_secret"
$env:APP_KIMI_API_KEY="your_kimi_api_key"
```

### 4. Run the backend

```bash
cd backend
mvn spring-boot:run
```

The API runs at **http://localhost:8087**.

### 5. Run the frontend

```bash
cd frontend
npm install
npm start
```

The app runs at **http://localhost:4200**. Requests to `/api` are forwarded to the backend through `proxy.conf.json`.

---

## Running with Docker

```bash
cp .env.example .env        # then set APP_JWT_SECRET and APP_KIMI_API_KEY
docker compose up --build
```

| Service  | URL |
|----------|-----|
| Frontend | http://localhost:4000 |
| Backend  | http://localhost:9090 |
| MySQL    | localhost:3306 (`root` / `root`) |

---

## API reference

When the backend is running, Swagger UI is available at **http://localhost:8087/swagger-ui.html**.

| Method | Endpoint                  | Description |
|--------|---------------------------|-------------|
| POST   | `/api/auth/register`      | Register a new user |
| POST   | `/api/auth/login`         | Log in and receive a JWT |
| GET    | `/api/tasks`              | List tasks (paginated or filtered) |
| GET    | `/api/tasks/all`          | List all tasks |
| GET    | `/api/tasks/overdue`      | List overdue tasks |
| GET    | `/api/tasks/stats`        | Get task statistics |
| GET    | `/api/tasks/{id}`         | Get one task |
| POST   | `/api/tasks`              | Create a task |
| PUT    | `/api/tasks/{id}`         | Update a task |
| PATCH  | `/api/tasks/{id}/status`  | Change a task's status |
| DELETE | `/api/tasks/{id}`         | Delete a task |
| GET    | `/api/analytics/summary`  | Get the dashboard summary |
| POST   | `/api/ai/suggest`         | Get AI task suggestions |

All endpoints except `/api/auth/**` require the header `Authorization: Bearer <token>`.

## Running the tests

```bash
cd backend && mvn test
cd frontend && npm test
```

## Security notes

- Never commit your `.env` file or real API keys.
- The JWT signing key is never stored in the code: it comes from the `APP_JWT_SECRET` environment variable. Generate one with `openssl rand -base64 64`.

## Author

**midobatlmios**: [GitHub](https://github.com/midobatlmios)
