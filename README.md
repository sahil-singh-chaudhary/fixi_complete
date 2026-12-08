# FIXI – Find. Connect. Fix.

Human-centered local service discovery and repair marketplace for a university Human Factors course.

**Stack:** HTML5 / CSS3 / Vanilla JS · Spring Boot 3 (Web, Data JPA, Security, Validation) · Maven · MySQL · REST · MediaRecorder / File / Geolocation / Web Audio.

## What it does

- **Customers** browse verified nearby providers, filter/sort, compare (up to 3), call or enquire, optionally attach Voice-to-Explain audio or Snap & Explain photos, track status, leave reviews after completion, and buy materials via **FIXI Mart** (demo checkout clearly labeled).
- **Providers** register (pending verification), manage availability, respond to enquiries, send estimates, and suggest Mart materials.
- **Admins** view stats, verify providers, manage users/categories/products/orders/reviews/reports.

Human Factors: recognition over recall, low cognitive load, system status, feedback, error prevention, user control, consistency, accessibility panel, EN/HI i18n, sound toggle (never autoplays on load), trust transparency, progressive disclosure for mic/camera.

## Quick start

```bash
# 1) MySQL
sudo mysql -e "CREATE DATABASE IF NOT EXISTS fixi CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER IF NOT EXISTS 'fixi'@'localhost' IDENTIFIED BY 'fixi_pass';
GRANT ALL PRIVILEGES ON fixi.* TO 'fixi'@'localhost'; FLUSH PRIVILEGES;"

# 2) Build (Maven copies frontend/ into the jar as classpath:/static/)
cd backend
mvn -DskipTests package

# 3) Run the jar from any working directory
java -jar target/fixi-backend-1.0.0.jar
# or: mvn -DskipTests spring-boot:run
```

Open **http://localhost:8080/** (landing), e.g. `/pages/customer/login.html`, `/pages/customer/track.html`, `/css/design-system.css`.

Uploads default to `~/.fixi/uploads` (absolute).

### Windows / IntelliJ — pages 404 (`track.html` missing)

`frontend/` is **not** under `backend/src/main/resources`. IntelliJ often runs without Maven’s `copy-frontend` step, so the classpath has no pages.

**Pick one:**

**(A) Package then run the jar (recommended)**
```bash
cd backend
mvn -DskipTests clean package
java -jar target/fixi-backend-1.0.0.jar
```

**(B) Point at the source frontend with an absolute path**

In `backend/src/main/resources/application.yml` (or copy `application-local.yml.example` → `application-local.yml` and run with `--spring.profiles.active=local`):

```yaml
fixi:
  frontend:
    dir: C:/Users/YourName/path/to/fixi/frontend
```

IntelliJ Run configuration tips:
- Working directory: project root **or** `backend` (auto-detect walks parents; absolute `fixi.frontend.dir` is safest).
- Or set env `FIXI_FRONTEND_DIR=C:\Users\YourName\path\to\fixi\frontend`
- Or set `FIXI_HOME` to the unzipped project root (app uses `%FIXI_HOME%\frontend`).

### Demo logins

Passwords are **case-sensitive**. Emails are matched case-insensitively. Seeded only when the `users` table is empty (see DataSeeder).

| Role | Email | Password |
|------|-------|----------|
| Admin | `admin@fixi.local` | `Admin@123` |
| Customer | `customer@fixi.local` | `Customer@123` |
| Provider (verified) | `rajesh.plumber@fixi.local` | `Provider@123` |
| Provider (verified) | `meena.electric@fixi.local` | `Provider@123` |
| Provider (verified) | `arjun.ac@fixi.local` | `Provider@123` |
| Provider (verified) | `priya.wood@fixi.local` | `Provider@123` |
| Provider (pending) | `pending.fix@fixi.local` | `Provider@123` |

## Project layout

```
backend/     Spring Boot Maven app (packages frontend into jar at build)
frontend/    Source UI; copied into classpath:/static/ during mvn package
docs/        Schema, sample notes, API, setup, testing
uploads/     Optional legacy folder (runtime default is ~/.fixi/uploads)
```

## Documentation

- [SETUP_GUIDE.md](docs/SETUP_GUIDE.md)
- [HUMAN_FACTORS.md](docs/HUMAN_FACTORS.md) — teacher-facing HF improvements & evaluation checklist
- [ENQUIRY_STATUS.md](docs/ENQUIRY_STATUS.md) — enquiry Accept/Estimate transition rules
- [DATABASE_SCHEMA.sql](docs/DATABASE_SCHEMA.sql)
- [SAMPLE_DATA.sql](docs/SAMPLE_DATA.sql)
- [API_DOCUMENTATION.md](docs/API_DOCUMENTATION.md)
- [TESTING_GUIDE.md](docs/TESTING_GUIDE.md)

## Design notes

- Primary deep navy, accent teal, soft neutral background; Fraunces + DM Sans.
- No fabricated ratings, verification, or distances — ratings come from completed-job reviews; distance only after geolocation consent (city/PIN fallback).
- Mic/camera only on explicit user action; never required to browse, discover, or call.
- Mart checkout is **DEMO_CHECKOUT** only.
