# QMM — Banking System Interface

QMM is a JavaFX desktop banking-system interface connected to a MySQL-compatible database. The application source and NetBeans project are located under:

## Portfolio highlights

- Desktop application development with JavaFX and event-driven UI.
- Relational database integration using JDBC and MySQL-compatible SQL.
- The source includes user registration, login, deposit, withdrawal, transfers, transaction history, feedback and administration screens.
- [Database schema](qmmdb.sql) and [application source](QMM%2BDB/QMM%2BDB/QMM/QMM/src/qmm/) are available for review.

## Screenshots

Actual JavaFX application screens from the proposed security-hardening branch, rendered during the passing [GitHub Actions run](https://github.com/mohamed-faez-barakat/bank-screens-QMM/actions/runs/52125130578) using an isolated database and fictional data.

### Login

![QMM login](screenshots/qmm-login.png)

### Dashboard

![QMM dashboard](screenshots/qmm-dashboard.png)

## Development and testing checklist

Use a disposable local database and fictional users only. Verify registration/login, invalid authentication, transaction balances, withdrawal limits, transfer consistency and feedback submission. Never use production credentials or real bank account information.

`QMM+DB/QMM+DB/QMM/QMM/`

## Technology

- Java 17
- JavaFX
- Apache NetBeans (Ant-based project)
- MySQL / MariaDB
- MySQL Connector/J

## Database

A schema-only SQL setup file is provided at `qmmdb.sql`. It creates the `qmmdb` database and the tables used by the application:

- `users`
- `transactions`
- `feedback`

The SQL file intentionally contains no personal records, account balances, or sample passwords.

### Import the database

Using the MySQL command line:

```bash
mysql -u root -p < qmmdb.sql
```

You can also import `qmmdb.sql` through phpMyAdmin.

## Open in NetBeans

1. Install JDK 17 and a compatible JavaFX SDK.
2. Install MySQL or MariaDB and import `qmmdb.sql`.
3. Open the folder `QMM+DB/QMM+DB/QMM/QMM/` as an existing NetBeans project.
4. Add MySQL Connector/J to the project's `lib/` folder and ensure it is available on the project classpath.
5. Configure a non-root database account and set environment variables `QMM_DB_URL` (e.g. `jdbc:mysql://localhost:3306/qmmdb`), `QMM_DB_USER`, and `QMM_DB_PASSWORD`. The app refuses missing credentials or root. Existing demo accounts retain their IDs, balances and records: the first successful exact-password login upgrades the old credential to a salted PBKDF2 hash in place. Legacy passwords that resemble the reserved hash prefix require a trusted reset. Before upgrading an existing database, back it up and test a copy with a dedicated non-root database account; no automatic migration of live data is performed by GitHub Actions.
6. Build and run the project from NetBeans.

## Important security note

This repository is intended as a portfolio/demo project. Do not use it with real banking or personal data. The application is not production-ready; authentication, database access and transaction integrity require a dedicated security review before any real-world use.

## Repository layout

- `QMM+DB/QMM+DB/QMM/QMM/src/` — Java source, images, and styles
- `QMM+DB/QMM+DB/QMM/QMM/nbproject/` — NetBeans project metadata
- `qmmdb.sql` — schema-only database setup

### Password and amount regression test

From the repository root, compile the `PasswordSecurity.java` and `security-tests/PasswordSecurityTest.java` files with `javac -d build ...`, then run `java -cp build qmm.PasswordSecurityTest`. The test does not require a live database. GitHub Actions also tests actual JavaFX login and dashboard, MariaDB transaction atomicity, concurrent withdrawals, and legacy password upgrades against a disposable database. Production deployment and comprehensive role authorization remain unverified.
