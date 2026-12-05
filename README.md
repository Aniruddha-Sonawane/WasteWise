# WasteWise – Smart Food Waste Redistribution Platform

Java 17 · Servlets · JSP · MySQL 8 · JDBC (DAO pattern) · Apache Tomcat 10 · HTML5/CSS3 — exactly the stack in the synopsis.

Donors list surplus food with an expiry time → verified NGOs nearby accept it and schedule a pickup → both sides complete a food-safety checklist → the impact dashboard updates.

## 1. Run it on your laptop

### Option A – Docker (easiest, nothing else to install)
```bash
docker compose up -d --build
# open http://localhost:8080
```
### Option B – Eclipse / NetBeans / command line
1. Install JDK 17+, Maven 3.9+, MySQL 8 and Tomcat 10.1.
2. Create the schema user (tables are created automatically on first start):
   ```sql
   CREATE DATABASE wastewise CHARACTER SET utf8mb4;
   CREATE USER 'wastewise'@'localhost' IDENTIFIED BY 'wastewise';
   GRANT ALL ON wastewise.* TO 'wastewise'@'localhost';
   ```
3. Set environment variables (or accept defaults for a local root user with an empty password):
   `DB_URL`, `DB_USER`, `DB_PASSWORD`, `ADMIN_EMAIL`, `ADMIN_PASSWORD`
   (see the table below).
4. `mvn package` → copy `target/ROOT.war` into Tomcat's `webapps/` (delete the default `ROOT` folder) → start Tomcat → open http://localhost:8080.
   In Eclipse: *File → Import → Existing Maven Project*, then *Run on Server (Tomcat 10.1)*.

**Default admin login:** `admin@wastewise.local` / `Admin@123` — **change it** with `ADMIN_EMAIL` / `ADMIN_PASSWORD` before the first start of a public deployment. (The admin is only created once, when no admin exists.)

### Configuration (environment variables)
| Variable | Default | Meaning |
|---|---|---|
| `DB_URL` | `jdbc:mysql://localhost:3306/wastewise?useSSL=false&allowPublicKeyRetrieval=true&createDatabaseIfNotExist=true` | JDBC URL |
| `DB_USER` / `DB_PASSWORD` | `root` / *(empty)* | database credentials |
| `ADMIN_EMAIL` / `ADMIN_PASSWORD` | `admin@wastewise.local` / `Admin@123` | seeded admin account |
| `DB_POOL_MAX` | `25` | max DB connections |
| `PORT` | `8080` | HTTP port (Docker image only) |
| `TZ` / `-Duser.timezone` | `Asia/Kolkata` | **must be the users' timezone** — expiry times are compared in server-local time |

## 2. Try the whole flow (5 minutes)
1. Log in as admin. 2. In a private window register a **donor** (`/register?type=donor`) and an **NGO** (`/register?type=ngo`).
3. As admin, open *Overview → NGO verification queue → Verify*.
4. Donor: *List surplus food* (best-before a few hours ahead). 5. NGO: *Find food nearby → pick a time → Accept*.
6. Donor: *Confirm pickup* → *Safety checklist* (tick all). 7. NGO: tick the two quality checks → *Mark completed*.
8. Watch the impact numbers change on both dashboards and on the home page.

## 3. Hosting (go live)

The app is a standard WAR, so it runs anywhere Docker or Tomcat runs. Three realistic routes:

**A. One small VPS (recommended – simplest, full control).** Any 1 GB+ Linux VM (AWS Lightsail / EC2, DigitalOcean, Oracle Cloud "Always Free", etc.; check current pricing):
```bash
git clone <your-repo> && cd wastewise
cp .env.example .env   # edit the passwords
docker compose up -d --build
```
Add HTTPS with Caddy (auto-certificates) — install Caddy and use a `Caddyfile`:
```
your-domain.in {
    reverse_proxy localhost:8080
}
```
Point your domain's A record at the VPS, and open ports 80/443 only (not 8080/3306).

**B. Platform-as-a-service + managed MySQL.** Platforms such as Render or Railway can deploy this repo directly from its `Dockerfile` (they inject `PORT`, which the image honours). Create a MySQL database (the platform's own, or an external MySQL-compatible one), then set `DB_URL`, `DB_USER`, `DB_PASSWORD`, `ADMIN_EMAIL`, `ADMIN_PASSWORD` as environment variables. If the database requires TLS, remove `useSSL=false` from `DB_URL`. Free tiers sleep when idle and change often — check current terms.

**C. College / existing Tomcat server.** Build with `mvn package`, drop `ROOT.war` into `webapps/`, set the env vars in `bin/setenv.sh`.

**Before going public:** change the admin password and DB passwords; serve over HTTPS; keep the DB port private; back up the `dbdata` volume (`mysqldump`); make sure the server timezone is `Asia/Kolkata`. Health check URL for monitoring: `/healthz`.

## 4. Tests
`tests/e2e.py` drives a running instance through the full lifecycle (61 checks: registration validation, NGO verification, listing, discovery, simultaneous accept race, expiry, checklist gate, completion, impact figures, CSRF, role access, XSS escaping, block/remove).
```bash
TZ=Asia/Kolkata python3 tests/e2e.py http://localhost:8080
```
(Run it with the same timezone as the server. The expiry-job check uses the local `mysql` client, so it needs DB access; skip that block on a remote DB.)

## 5. Project layout
```
src/main/java/com/wastewise
  util/   Config, DB (pooled JDBC), PasswordUtil (salted SHA-256), Web (escaping/validation)
  model/  User, Listing, Stats
  dao/    UserDAO, ListingDAO, StatsDAO           <- all SQL lives here (PreparedStatement only)
  web/    AuthFilter (login, roles, CSRF), AppInit (schema, admin seed, expiry job),
          Home/Login/Register/Donor/Ngo/Admin servlets  <- controllers
src/main/webapp/WEB-INF/views/*.jsp                <- views
src/main/resources/schema.sql                      <- database (3NF), auto-applied at start-up
```
See `PLAN.md` for the requirement-to-code mapping, design decisions, schedule and future work.
