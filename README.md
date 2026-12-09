# Nimesh Portfolio

A server-rendered portfolio with a private content editor, built from the existing personal blog. Java 21, Spring Boot, Thymeleaf, Spring Security, Spring Data JPA, and PostgreSQL remain the core stack.

```text
Browser → Render: Spring Boot + Thymeleaf in Docker → Neon: PostgreSQL
```

There is no separate frontend build or Netlify deployment.

## What is included

- One scrolling public page with Home, Writings, Projects, Currently Building, and Contact sections. The Resume link stays visible and downloads the PDF uploaded in admin. Local articles retain their own URLs.
- Collapsible desktop sidebar, compact mobile menu, and saved light/dark preference.
- `/admin`: section-based editing for Home, Writings, Projects, Currently Building, Connect, Resume, and site labels. Each section provides its text and content entries in one place.
- Add, edit, delete, reorder, or hide projects, blog posts, responsibilities, current work, and social links.
- Blog posts can contain sanitized HTML hosted on this site, or link to an external publisher such as Medium. The visual editor supports formatted paste, local image uploads, Medium image import, and an optional cover image.
- Resume PDF, optional home portrait, and article images are stored in PostgreSQL rather than the container filesystem. The Home editor has a crop and zoom control for the portrait and retains the original upload for later adjustments. Maximum 5 MB per file.
- Contact form with validation, CSRF protection, a honeypot, and a one-message-per-minute session limit. Messages appear in the admin inbox. Replies use your email application; automatic email delivery is not configured.
- Form login, protected admin routes, CSRF-protected writes, password hashing, and a content security policy.

## Starter content

The supplied references provide the initial project descriptions, responsibilities, and education entry. Review them in admin before publishing. Unverified work experience and GPA were not invented. Four published Medium posts have expanded on-site adaptations and original technical illustrations on local article pages; their source URLs are saved in admin. These adaptations are not copies of the complete Medium articles. The remaining sample blog headline is a hidden draft. Upload your real resume and review any remaining contact details in admin.

Starter content is inserted once on first start and marked complete in the database. It does not overwrite later edits or restore deleted content on restart.

## Run locally

### With PostgreSQL and Docker

Create a local `.env` using `.env.example` as a guide. An existing copied `.env` is not changed automatically. Set:

```dotenv
DB_NAME=portfolio
DB_USERNAME=portfolio
DB_PASSWORD=your-database-password
ADMIN_USERNAME=admin
ADMIN_PASSWORD=your-admin-password-at-least-8-characters
```

Start and stop the application:

```sh
docker compose up --build -d
docker compose down
```

Open `http://localhost:8080` and sign in at `/admin`. Compose uses its own `portfolio-data` volume. Stopping with `down` keeps the volume; do not add `-v` unless you intend to delete its database.

### Without PostgreSQL (isolated development data)

Java 21 is required. Set an admin password in your shell, then:

```sh
export ADMIN_USERNAME=admin
read -rsp 'Local admin password (8+ characters): ' ADMIN_PASSWORD
export ADMIN_PASSWORD
./mvnw -Pdev spring-boot:run -Dspring-boot.run.profiles=dev
```

The `dev` Maven profile adds H2, and the Spring `dev` profile stores an isolated database in `.local/portfolio`. Both profiles are required. Production builds do not include H2. Press Ctrl+C to stop the app. Do not deploy the dev profile.

### Tests and production package

```sh
./mvnw test
./mvnw clean package
```

Tests use an isolated in-memory database. They cover rendering, login and CSRF, content lifecycle, public draft isolation, editable text, ordering, unsafe URLs and HTML, contact validation/throttling, and PDF storage.

## Deploy to Render with Neon

1. Create a Neon PostgreSQL database and obtain the host, database name, username, and password from its connection dialog.
2. In a dedicated portfolio Git repository, include this source and `render.yaml`. The copied repository still points to the original personal-blog remote; choose the portfolio remote before pushing.
3. Create a Render Blueprint from that repository, or a Docker Web Service with the root `Dockerfile`.
4. Set the environment variables below in Render. Do not commit credentials.

| Variable | Value |
| --- | --- |
| `JDBC_DATABASE_URL` | `jdbc:postgresql://YOUR-NEON-HOST/neondb?sslmode=require` |
| `DB_USERNAME` | Your Neon database role |
| `DB_PASSWORD` | Your Neon database password |
| `ADMIN_USERNAME` | Your chosen admin username |
| `ADMIN_PASSWORD` | A strong password, at least 8 characters |
| `SPRING_PROFILES_ACTIVE` | `prod` |

Use a **JDBC URL** with `jdbc:postgresql://`, not the raw `postgresql://user:password@...` URL. Keep credentials in the separate variables. Retain Neon's SSL requirement. The app reads Render's `PORT` variable, binds to `0.0.0.0`, and exposes `/health`, which checks database connectivity. The production profile sets secure session cookies, so use HTTPS.

The Docker image runs as a non-root user. No persistent disk is required: content, contact messages, and uploaded assets live in Neon. The app currently retains the original project's Hibernate `ddl-auto=update` approach. Back up the database before future schema changes; use versioned migrations when the schema starts evolving in production.

Official references: [Docker on Render](https://render.com/docs/docker), [Render health checks](https://render.com/docs/health-checks), [Neon connection options](https://neon.com/docs/connect/connect-from-any-app).

## Where to edit

```text
src/main/java/com/nimesh/portfolio/
├── config/                # Security and initial content
├── controller/            # Public pages and admin actions
├── dto/                   # Shared view data
├── entity/                # Content, messages, and assets
├── repository/            # Database access
└── service/               # CMS operations and HTML sanitizer
src/main/resources/
├── templates/             # Public pages and admin screens
├── templates/fragments/   # Shared shells and icons
├── static/css/            # Responsive light/dark styling
├── static/js/             # Theme, navigation, editor controls
└── application*.properties
```

The layout is defined in Thymeleaf/CSS. The content is editable in admin. Public navigation links to sections of `/`; the earlier section URLs remain available for existing bookmarks. Site text keys are defined in `config/TextDefaults.java` and grouped in the text editor. Uploaded files can be replaced or removed from `/admin/files`.
