# Custom CMS Portfolio

A personal portfolio and content-management system built with Spring Boot. It combines a public developer portfolio with an authenticated admin dashboard for managing articles, projects, profile content, images, and resume files.

## 🎥 Project Demo

[![Watch the Demo](https://img.youtube.com/vi/0WvK4UNiSeY/maxresdefault.jpg)](https://youtu.be/0WvK4UNiSeY)

Click the thumbnail above to watch the complete project demonstration.

## Features

- Public portfolio homepage
- Writings and project pages
- Authenticated admin dashboard
- Rich-text article editor
- Formatted text, links, lists, and images
- Project and experience management
- Profile picture and resume management
- PostgreSQL persistence
- Dockerized deployment
- Health-check endpoint for uptime monitoring

## Technology Stack

- **Backend:** Java, Spring Boot, Spring MVC
- **View Layer:** Thymeleaf, HTML, CSS, JavaScript
- **Persistence:** Spring Data JPA, Hibernate, PostgreSQL
- **Security:** Spring Security
- **Deployment:** Docker, Render, Neon PostgreSQL
- **Monitoring:** UptimeRobot

## Application Flow

```text
┌──────────────┐       ┌──────────────────┐
│   Visitor    │       │  Administrator   │
└──────┬───────┘       └────────┬─────────┘
       │                        │
       v                        v
┌──────────────┐       ┌──────────────────┐
│Public Website│       │   Admin Login    │
│Home          │       └────────┬─────────┘
│Writings      │                │
│Projects      │                v
└──────┬───────┘       ┌──────────────────┐
       │                │ Admin Dashboard │
       │                │ Articles        │
       │                │ Projects        │
       │                │ Profile / Media │
       │                └────────┬─────────┘
       └──────────────┬─────────┘
                      v
            ┌────────────────────┐
            │ Spring Boot App    │
            └─────────┬──────────┘
                      v
            ┌────────────────────┐
            │ PostgreSQL Database│
            └─────────┬──────────┘
                      v
            ┌────────────────────┐
            │ /health → UptimeRobot │
            └────────────────────┘
```

## Architecture

```text
Controller
    ↓
Service
    ↓
Repository
    ↓
PostgreSQL Database
```

## Running Locally

### Prerequisites

- Java 17 or later
- Maven
- PostgreSQL
- Docker (optional)

### Environment Variables

```env
SPRING_PROFILES_ACTIVE=dev
JDBC_DATABASE_URL=jdbc:postgresql://localhost:5432/portfolio
DB_USERNAME=postgres
DB_PASSWORD=your_database_password
ADMIN_USERNAME=your_admin_username
ADMIN_PASSWORD=your_admin_password
```

Never commit `.env` files or production credentials.

### Start the Application

```bash
./mvnw spring-boot:run
```

Open `http://localhost:8080`.

## Docker

```bash
docker build -t custom-cms-portfolio .
docker run --env-file .env -p 8080:8080 custom-cms-portfolio
```

## Deployment

The production setup uses:

- **Render** for hosting the Dockerized Spring Boot application
- **Neon PostgreSQL** for the production database
- **UptimeRobot** for monitoring the `/health` endpoint

Production variables:

```env
SPRING_PROFILES_ACTIVE=prod
JDBC_DATABASE_URL=your_neon_jdbc_url
DB_USERNAME=your_database_username
DB_PASSWORD=your_database_password
ADMIN_USERNAME=your_admin_username
ADMIN_PASSWORD=your_admin_password
```

## Health Check

```text
GET /health
```

## Security

- Production secrets are stored as environment variables.
- Credentials are excluded from version control.
- Admin routes require authentication.
- Never commit passwords, API keys, or private deployment configuration.

## Project Purpose

This project is both a personal portfolio and a practical study of content-management systems. It provides control over the public presentation, content model, editing workflow, and deployment process.

## License

This project is open source. Add your preferred license before publishing a license file.
