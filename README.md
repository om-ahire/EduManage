# 🎓 EduManage – Institute Management System

**EduManage** is a full-stack Institute Management System designed to simplify and digitize day-to-day academic and administrative operations. It provides a centralized platform for managing students, trainers, courses, batches, attendance, assignments, and academic performance.

Built with **Spring Boot, React, TypeScript, and PostgreSQL**, EduManage follows a role-based architecture that provides dedicated dashboards and functionalities for administrators, trainers, and students.

---

## ✨ Key Features

- **Secure Authentication:** JWT-based authentication with Spring Security.
- **Role-Based Access Control:** Separate access and dashboards for Admin, Trainer, and Student.
- **User Management:** Manage administrators, trainers, and students.
- **Course Management:** Create, update, and manage courses and batches.
- **Student Enrollment:** Allocate students to batches with capacity validation.
- **Attendance Management:** Record attendance and generate detailed reports.
- **Task Management:** Assign assignments, projects, and examinations.
- **Submission & Grading:** Submit tasks, evaluate student performance, and provide feedback.
- **Dashboard Analytics:** View important institutional statistics and academic metrics.
- **API Documentation:** Integrated Swagger UI for exploring and testing REST APIs.

---

## 👥 User Roles & Modules

### 1. Admin Module
- View institution-wide dashboard statistics.
- Create, update, view, and delete users.
- Manage courses and batches.
- Allocate students to batches.
- Monitor attendance reports.
- Oversee tasks and student submissions.

### 2. Trainer Module
- View assigned batches and student information.
- Access trainer dashboard and grading queue.
- Mark attendance for individual sessions.
- Generate weekly, monthly, session-based, and custom attendance reports.
- Create assignments, projects, and examinations.
- Evaluate submissions with scores and feedback.

### 3. Student Module
- Access personalized student dashboard.
- View enrolled courses and batch schedules.
- View trainer details and batch rosters.
- Track personal attendance history.
- View attendance reports.
- Submit and update assignments.
- Check grades and trainer feedback.

---

## 🛠️ Technology Stack

| Layer | Technologies |
|---|---|
| Frontend | React, TypeScript |
| Backend | Java, Spring Boot 3.5 |
| ORM | Hibernate ORM 6 |
| Security | Spring Security 6, JWT |
| Database | PostgreSQL, H2 |
| API | REST APIs |
| API Documentation | OpenAPI, Swagger UI |
| Build Tool | Maven |
| Package Manager | npm |
| Development Tools | Git, GitHub, VS Code / IntelliJ IDEA |

---

## 🏗️ Project Structure

```text
EduManage/
│
├── backend/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/
│   │   │   └── resources/
│   │   └── test/
│   ├── pom.xml
│   └── mvnw
│
├── frontend/
│   ├── src/
│   ├── public/
│   ├── package.json
│   └── ...
│
├── .gitignore
└── README.md
```

---

## 🚀 Getting Started

Follow these instructions to run EduManage locally.

### Prerequisites

Make sure you have installed:

- Java JDK 17 or compatible version configured for the project.
- Node.js and npm.
- Git.
- PostgreSQL (only if using PostgreSQL mode).

### 1. Clone the Repository

```bash
git clone https://github.com/om-ahire/EduManage.git
cd EduManage
```

### 2. Start the Backend

Open a terminal and execute:

```bash
cd backend
```

For Windows:

```bash
.\mvnw.cmd spring-boot:run
```

For Linux / macOS:

```bash
./mvnw spring-boot:run
```

Backend API will be available at:

`http://localhost:8080`

### 3. Access Swagger API Documentation

Open:

`http://localhost:8080/swagger-ui.html`

Use Swagger UI to explore and test the available REST API endpoints.

### 4. Start the Frontend

Open another terminal:

```bash
cd frontend
npm install
npm run dev
```

Frontend will be available at:

`http://localhost:5173`

---

## 🗄️ Database Configuration

EduManage supports two database configurations:

### H2 Database (Development)

The project supports an in-memory H2 database for quick local development.

H2 Console:

`http://localhost:8080/h2-console`

Connection details:

| Property | Value |
|---|---|
| JDBC URL | `jdbc:h2:mem:edumanage` |
| Username | `sa` |
| Password | Empty |

### PostgreSQL

The application also supports PostgreSQL for persistent database storage.

Configure the database connection using the appropriate Spring Boot application properties or environment variables.

Do not commit production database credentials to GitHub.

---

## 🔐 Demo Credentials

The application includes seeded accounts for testing the different user roles.

| Role | Email | Password |
|---|---|---|
| Admin | admin@edumanage.com | Admin@123 |
| Trainer | trainer1@edumanage.com | Trainer@123 |
| Trainer | trainer2@edumanage.com | Trainer@123 |
| Student | student1@edumanage.com | Student@123 |

**Note:** These are development/demo credentials. Do not use them in a production environment.

---

## 🧪 Running Backend Tests

Navigate to the backend directory:

```bash
cd backend
```

Run the test suite:

**Windows:**
```bash
.\mvnw.cmd test
```

**Linux / macOS:**
```bash
./mvnw test
```

---

## 🔗 API Endpoints Overview

| Module | Endpoint | Description |
|---|---|---|
| Authentication | `POST /api/auth/login` | User login |
| Authentication | `GET /api/auth/me` | Get logged-in user profile |
| Admin | `/api/admin/**` | Administrative operations |
| Trainer | `/api/trainer/**` | Trainer operations |
| Student | `/api/student/**` | Student operations |

All protected endpoints require appropriate JWT authentication and role-based authorization.

---

## 🔒 Security

- Stateless JWT-based authentication.
- Spring Security integration.
- Role-based authorization.
- Protected REST API endpoints.
- Password-based user authentication.

---

## 🎯 Project Objective

The primary objective of EduManage is to provide an efficient, centralized, and user-friendly solution for educational institutions to manage academic activities.

By bringing administrative operations, academic tracking, attendance management, and student evaluation into one platform, EduManage aims to reduce manual work and improve institutional efficiency.

---

## 👨‍💻 Developer

**Om Ahire**

- GitHub: [@om-ahire](https://github.com/om-ahire)
- LinkedIn: [Om Ahire](https://www.linkedin.com/in/omahire/)

---

## 📄 License

This project is developed for educational and portfolio purposes.

---

⭐ **If you find this project interesting, consider giving the repository a star!**
