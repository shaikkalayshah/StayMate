# StayMate · PG & Hostel Management System

StayMate connects a public property directory with three workspaces. Owners manage properties and money. Managers handle assigned properties. Residents request accommodation, follow their stay, see bills and receipts, and use daily services.

This release includes phases 1–10. It runs as one Java web application with Jakarta Servlets, JSP, JSTL, JDBC, HikariCP, MySQL, Bootstrap and Chart.js. Maven builds `StayMate.war` with Java 17 bytecode. No payment gateway is connected. Payments and refunds are records of actions handled outside the application.

**Upgrading a working Phase 8 project?** Follow [the update guide](docs/phase9-10.md). Keep the existing database, users and server settings. Phases 9 and 10 need no migration.

## Run a fresh local copy

Use JDK 17 or 21, Maven 3.9, MySQL 8.0 with TLS enabled, and Tomcat 10.1. Use the Eclipse Enterprise Java and Web Developers package if you want to edit and run inside Eclipse. The tested runtime was JDK 21, Maven 3.9.9, MySQL 8.0.46 and Tomcat 10.1.26. Set JAVA_HOME to a JDK and check `java -version` and `mvn -version`.

### 1. Create a new database

Skip this entire section on an existing Phase 8 installation. Use MySQL Workbench with a local administrator account on a fresh instance. Stop at the first error. Never run the sample installer against a working project.

```sql
CREATE DATABASE staymate_db CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
```

In Workbench open each file under `database` with Ctrl+Shift+O and execute the entire file with Ctrl+Shift+Enter in this order.

| Order | File | Expected effect |
| --- | --- | --- |
| 1 | `schema.sql` | Creates the original 26 tables |
| 2 | `sample-data.sql` | Optional fictional examples for a private demo. Requires routine privileges. Run once while empty |
| 3 | `phase2-access.sql` | Creates the local application account. Save the generated password from the first result grid privately |
| 4 | `phase3-access.sql` | Grants account and session-related access |
| 5 | `phase4-5.sql` | Adds three tables and grants for property and stay operations |
| 6 | `phase6-8.sql` | Adds four tables and grants for financial and daily operations |
| 7 | `verify-9-10.sql` | Optional read-only check. Expect 33 base tables and zero issues on a standard installation |

If the MySQL account `staymate_check@localhost` already exists, keep its credentials. Have the local administrator check the grants before continuing. Collect no root credentials in the app.

### 2. Configure Tomcat

Set these as **environment variables on the Tomcat process**. Eclipse users can open **Servers → double-click Tomcat → Open launch configuration → Environment**, add entries, then choose Apply. Restart Tomcat after changes. The application connects to `127.0.0.1` and uses `staymate_db`.

| Variable | Example or purpose |
| --- | --- |
| `STAYMATE_DB_PASSWORD` | Required. Use the generated password for the local database account |
| `STAYMATE_DB_PORT` | `3306` by default. This is the MySQL port |
| `STAYMATE_MAIL_MODE` | `local` only for a private development computer. Omit for recovery off. Use `smtp` with all four settings below for email |
| `STAYMATE_SMTP_HOST`, `STAYMATE_SMTP_USER`, `STAYMATE_SMTP_PASSWORD`, `STAYMATE_SMTP_FROM` | Optional authenticated SMTP with STARTTLS on port 587 |
| `STAYMATE_AUTO_RENT` | Leave disabled for manual invoice generation. Use `false` during demos |

Keep credentials, private files, receipts and reset codes outside the repository. Do not expose local recovery to a public network.

### 3. Choose one deployment

**Eclipse** — Import **File → Import → Maven → Existing Maven Projects**. Select the folder with `pom.xml`, finish and wait for downloads. Add a Tomcat 10.1 server with JDK 17 or 21. Set its HTTP connector to 8081 if available. Ensure StayMate targets that runtime and has `StayMate` as the web context root. In Servers choose **Add and Remove… → StayMate → Add → Finish**. Configure the environment above, publish, then start.

**Standalone Tomcat** — From the directory containing `pom.xml` run the following with Tomcat stopped and separate from any Eclipse deployment.

```sh
mvn clean verify
```

Expect 44 tests and BUILD SUCCESS on the supplied source. Copy `target/StayMate.war` into a clean Tomcat 10.1 `webapps` directory. The full release also includes a prebuilt `deployment/StayMate.war` beside the source folder. Choose one WAR. Set the environment for this process. On Windows run `bin\catalina.bat run` from Tomcat, or `bin/catalina.sh run` on Linux. Use the configured Tomcat connector, often 8080 on a new installation. Do not run two deployments against the same demo database.

### 4. Open StayMate

Open [the application on port 8081](http://localhost:8081/StayMate/) or change the port to match Tomcat. The home page redirects to **Find a stay**. **Register** creates an owner or resident. Use separate browser profiles for each role. The local demo data has no shared login password.

For a fresh private demo with the optional sample data, use **Forgot password** for one of the following accounts. With local mail enabled, read the newest matching reset file in `%USERPROFILE%\.staymate\outbox` under the account that runs Tomcat. Use the code once within 15 minutes to set a password, then log in.

| Demo role | Login |
| --- | --- |
| Owner | `meera1@example.invalid` |
| Manager | `kavita3@example.invalid` |
| Resident | `asha6@example.invalid` |

Your existing accounts retain their current passwords. No reset is required for an upgrade.

## Project guide

- [Phase 9 and 10 update, reporting rules, test results and troubleshooting](docs/phase9-10.md)
- [Application architecture, database diagrams and user flows](docs/architecture.md)
- [Test commands and acceptance checklist](docs/testing-checklist.md)
- [Changed files](docs/changed-9-10.txt)
- Earlier phase notes under `docs` describe previous releases. Use this README for a fresh installation.

## Prepare a GitHub repository

Run these commands in the source folder with `pom.xml`. Use an existing repository if one is already initialized. For a new repository start with `git init -b main`. Check the staged changes before making a commit.

```sh
git add .gitignore .github README.md pom.xml src database docs
git diff --cached --stat
git diff --cached
git status --short
```

Remove any local secrets, real exports or private uploads from the staged files. When ready, use `git commit -m "Add StayMate dashboards, owner reports and release checks"`. To publish an approved new repository, create an empty private repository in your GitHub account, add its URL with `git remote add origin YOUR_REPOSITORY_URL` and push with `git push -u origin main`. Check `git remote -v` before pushing. The optional GitHub Actions workflow builds the WAR and unit tests without database credentials. GitHub hosts the source. Running the application still requires Tomcat and MySQL.

Before a public deployment, review HTTPS, session cookie settings, backups and restore procedures, SMTP delivery, data retention, network access, dependency updates and authorization in the target environment. Keep demo data and local reset files out of a public instance. The included build was tested locally.
