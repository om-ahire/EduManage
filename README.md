# EduManage — Institute Management System

EduManage is a full-stack institute management platform built with **Spring Boot 3.5**, **Hibernate ORM 6**, **PostgreSQL / H2**, **JWT Security**, **OpenAPI / Swagger**, and **React + TypeScript**.

## Modules Implemented

1. **Authentication & Security (`JWT` + `Spring Security 6`)**
   - Stateless Bearer JWT login (`POST /api/auth/login`) and profile lookup (`GET /api/auth/me`)
   - Role-based access control for `ADMIN`, `TRAINER`, and `STUDENT`
2. **Admin Module (`/api/admin/**`)**
   - Institution overview dashboard metrics
   - Full CRUD for Trainers, Students, and Admins (`GET/POST/PUT/DELETE /api/admin/users`)
   - Course & Batch management (`GET/POST/PUT/DELETE /api/admin/courses`, `/api/admin/batches`)
   - Student-to-batch allocation with capacity validation and enrollment status management
   - Institution-wide attendance reports and tasks/submissions oversight
3. **Trainer Module (`/api/trainer/**`)**
   - Trainer dashboard with assigned batches, student count, and pending grading queue
   - Session-based attendance marking (`POST /api/trainer/attendance/mark`)
   - Weekly, Monthly, Session, and Custom-range attendance reports
   - Task assignment (`ASSIGNMENT`, `PROJECT`, `EXAM`) and submission grading with score & feedback
4. **Student Module (`/api/student/**`)**
   - Student dashboard with attendance rate, enrolled batches, and task counts
   - View enrolled batch schedules, trainer details, and roster
   - View personal attendance history & reports
   - Submit/update tasks and view graded scores & trainer feedback

## Seeded Demo Credentials

| Role | Email | Password |
| :--- | :--- | :--- |
| **Admin** | `admin@edumanage.com` | `Admin@123` |
| **Trainer** | `trainer1@edumanage.com` | `Trainer@123` |
| **Trainer** | `trainer2@edumanage.com` | `Trainer@123` |
| **Student** | `student1@edumanage.com` | `Student@123` |

## Running Locally (Instant H2 Mode)

### 1. Start the Backend (Port `8080`)
```powershell
cd D:\EduManager\backend
.\mvnw.cmd spring-boot:run
```
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- H2 Console: `http://localhost:8080/h2-console` (JDBC URL: `jdbc:h2:mem:edumanage`, user: `sa`, empty password)

### 2. Start the Frontend (Port `5173`)
```powershell
cd D:\EduManager\frontend
npm install
npm run dev
```
Open `http://localhost:5173` in your browser.

## Running with PostgreSQL via Docker Compose

```powershell
cd D:\EduManager
docker compose up --build
```
- Frontend: `http://localhost:3000`
- Backend API: `http://localhost:8080`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- PostgreSQL: `localhost:5432` (database `edumanage`, user `edumanage`, password `edumanage123`)

## Running Backend Tests

```powershell
cd D:\EduManager\backend
.\mvnw.cmd test
```
