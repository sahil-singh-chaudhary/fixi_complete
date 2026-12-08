# FIXI Setup Guide

## Prerequisites

- Java 21+
- Maven 3.8+
- MySQL 8.x
- Modern browser (Chrome/Firefox/Edge) for MediaRecorder / geolocation demos

## 1. Database

```bash
sudo service mysql start   # or mysqld_safe / systemctl start mysql

sudo mysql -e "
CREATE DATABASE IF NOT EXISTS fixi CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER IF NOT EXISTS 'fixi'@'localhost' IDENTIFIED BY 'fixi_pass';
GRANT ALL PRIVILEGES ON fixi.* TO 'fixi'@'localhost';
FLUSH PRIVILEGES;
"
```

Optional: apply the reference DDL in `DATABASE_SCHEMA.sql`. Hibernate `ddl-auto=update` also creates tables on first boot.

Credentials are configured in `backend/src/main/resources/application.yml`:

```yaml
spring.datasource.url: jdbc:mysql://localhost:3306/fixi?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&zeroDateTimeBehavior=CONVERT_TO_NULL
spring.datasource.username: fixi
spring.datasource.password: fixi_pass
```

Timestamps use UTC Instant ↔ MySQL `TIMESTAMP(6)` with `DEFAULT CURRENT_TIMESTAMP(6)` (never zero dates).

## 2. Backend

```bash
cd backend
mvn -DskipTests package
```

Maven copies `../frontend` into `target/classes/static`, so the jar is **self-contained**. You can start it from any working directory:

```bash
# from backend/
java -jar target/fixi-backend-1.0.0.jar

# or from elsewhere
java -jar /absolute/path/to/backend/target/fixi-backend-1.0.0.jar
```

Or:

```bash
cd backend && mvn -DskipTests spring-boot:run
```

**IntelliJ:** set the Run Configuration working directory to the `backend` module (so Maven/`spring-boot:run` find `../frontend` during build). After `mvn package`, running the jar no longer depends on CWD for pages.

Open:

- App: **http://localhost:8080/**
- Health: **http://localhost:8080/api/health**
- Example page: **http://localhost:8080/pages/customer/login.html**

Uploads default to **`~/.fixi/uploads`** (absolute). Override with `fixi.upload.dir` or env-style properties if needed.

Optional live frontend override (without rebuilding the jar) — use an **absolute** path:

```yaml
fixi:
  frontend:
    dir: C:/Users/YourName/path/to/fixi/frontend   # Windows
    # dir: /home/you/fixi/frontend                 # Linux/macOS
```

Also: env `FIXI_FRONTEND_DIR`, or `FIXI_HOME` (uses `$FIXI_HOME/frontend`). See `backend/src/main/resources/application-local.yml.example`.

## 3. Seed data

On first start with an empty `users` table, `DataSeeder` inserts demo accounts, categories, providers, products, and sample enquiries/reviews. See `SAMPLE_DATA.sql` for the account list.

To re-seed:

```bash
sudo mysql -e "DROP DATABASE fixi; CREATE DATABASE fixi CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
# restart Spring Boot
```

## 4. Frontend

No separate Node build. Edit files under `frontend/`, then `mvn -DskipTests package` (or `spring-boot:run` from `backend/`) so changes are copied into `classpath:/static/`. Blank/404 pages after an old jar usually mean the jar was built before the frontend copy plugin — rebuild.

You can also point a static server at `frontend/` during UI-only work if CORS origins in `application.yml` allow it (localhost:5500 is included).

## 5. Browser permissions

- **Geolocation:** only when the user clicks “Use my location”.
- **Microphone:** only when Record is pressed on an enquiry.
- **Camera/files:** only when the user chooses photos.

## Troubleshooting

| Issue | Fix |
|-------|-----|
| Cannot connect to MySQL | Confirm service is running; check user/password; `allowPublicKeyRetrieval=true` is set |
| 404 on `/pages/customer/track.html` | (A) `cd backend && mvn -DskipTests clean package` then run the jar, or (B) set absolute `fixi.frontend.dir` to your `frontend` folder (IntelliJ often skips Maven copy). |
| Empty catalog | Drop DB and restart so DataSeeder runs |
| JWT 401 | Log in again; token lives in `localStorage.fixi_token` |
| `Incorrect datetime value: '0000-00-00 00:00:00'` | MySQL `NO_ZERO_DATE` rejected a zero timestamp. Prefer a clean reset (below), or patch existing rows. |

### Recovery: zero / invalid datetime values

**Preferred (one-shot clean reset)** — drops schema, lets Hibernate recreate tables with safe `TIMESTAMP(6) DEFAULT CURRENT_TIMESTAMP(6)`, then `DataSeeder` runs:

```bash
sudo mysql -e "
DROP DATABASE IF EXISTS fixi;
CREATE DATABASE fixi CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
GRANT ALL PRIVILEGES ON fixi.* TO 'fixi'@'localhost';
FLUSH PRIVILEGES;
"
# from backend/: restart Spring Boot
cd backend && mvn -DskipTests package && java -jar target/fixi-backend-1.0.0.jar
```

**Alternate (keep data)** — replace zero-ish timestamps, then restart. Run as a user that can temporarily relax `sql_mode` if needed:

```sql
USE fixi;
SET SESSION sql_mode = REPLACE(REPLACE(@@SESSION.sql_mode,'NO_ZERO_DATE',''),'NO_ZERO_IN_DATE','');

UPDATE users SET created_at = CURRENT_TIMESTAMP(6) WHERE created_at < '1971-01-01' OR created_at IS NULL;
UPDATE users SET updated_at = CURRENT_TIMESTAMP(6) WHERE updated_at < '1971-01-01' OR updated_at IS NULL;
UPDATE customers SET created_at = CURRENT_TIMESTAMP(6) WHERE created_at < '1971-01-01' OR created_at IS NULL;
UPDATE providers SET created_at = CURRENT_TIMESTAMP(6) WHERE created_at < '1971-01-01' OR created_at IS NULL;
UPDATE providers SET updated_at = CURRENT_TIMESTAMP(6) WHERE updated_at < '1971-01-01' OR updated_at IS NULL;
UPDATE service_categories SET created_at = CURRENT_TIMESTAMP(6) WHERE created_at < '1971-01-01' OR created_at IS NULL;
UPDATE service_enquiries SET created_at = CURRENT_TIMESTAMP(6) WHERE created_at < '1971-01-01' OR created_at IS NULL;
UPDATE service_enquiries SET updated_at = CURRENT_TIMESTAMP(6) WHERE updated_at < '1971-01-01' OR updated_at IS NULL;
UPDATE products SET created_at = CURRENT_TIMESTAMP(6) WHERE created_at < '1971-01-01' OR created_at IS NULL;
UPDATE products SET updated_at = CURRENT_TIMESTAMP(6) WHERE updated_at < '1971-01-01' OR updated_at IS NULL;
UPDATE orders SET created_at = CURRENT_TIMESTAMP(6) WHERE created_at < '1971-01-01' OR created_at IS NULL;
UPDATE orders SET updated_at = CURRENT_TIMESTAMP(6) WHERE updated_at < '1971-01-01' OR updated_at IS NULL;
UPDATE cart_items SET added_at = CURRENT_TIMESTAMP(6) WHERE added_at < '1971-01-01' OR added_at IS NULL;
UPDATE cart_items SET updated_at = CURRENT_TIMESTAMP(6) WHERE updated_at < '1971-01-01' OR updated_at IS NULL;
```

JDBC already sets `zeroDateTimeBehavior=CONVERT_TO_NULL` so leftover zero dates read as null instead of crashing the driver; entities still require non-null create timestamps on write.

## Human Factors

See [HUMAN_FACTORS.md](HUMAN_FACTORS.md) for principles, before→after, heuristics mapping, and evaluation checklist.
