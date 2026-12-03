# MediCare backend

Requires JDK 21. Maven Wrapper downloads Maven 3.9.9 on first use. No local Spec Kit files
or business documents are needed to build and run.

From `backend/`:

```powershell
# JAVA_HOME must point to your JDK 21 installation.
.\mvnw.cmd -B -ntp clean verify
$env:MEDICARE_DB_PATH='E:\Medicare\database\data\backend-local.sqlite'
java -jar target/medicare-backend-0.1.0-SNAPSHOT.jar
```

On Linux/macOS use `./mvnw -B -ntp clean verify` and set the same environment variables
with your shell. Default database path is `../database/data/medicare.sqlite`, relative
to the process working directory. Prefer an explicit absolute `MEDICARE_DB_PATH`.
`PORT` defaults to 8080; `MEDICARE_BIND_ADDRESS` defaults to `127.0.0.1`.

`GET /actuator/health` returns `200 {"status":"UP"}` or `503 {"status":"DOWN"}`.
Only health is exposed; details are hidden. This foundation has no authentication or
appointment endpoints yet. It never loads the demo seed. New databases contain the
baseline role catalog only.

## Schema ownership and existing databases

SQL in `../database/migrations/` is packaged without filtering and owned by Flyway.
Hibernate uses `validate`; it never creates or updates application tables. Business
entity mappings will be introduced alongside their features; F00 verifies dialect,
epoch conversion and validation failures using test-only mappings against real SQLite.

Before adopting a legacy database, stop the backend and every writer, including Python
tools and SQL editors. Test adoption on a copy first. Startup accepts only verified
legacy versions 1/2 with known filenames/checksums (LF/CRLF accepted), matching schema,
valid foreign keys and database integrity. It creates and checks a standalone SQLite
backup in a sibling `backups/` directory before recording the Flyway baseline. It refuses
unknown/drifted databases or failed history; there is no automatic reset/repair.
The startup file lock coordinates backend startups, not external writers.

After adoption, `database/manage.py init` and `demo` refuse to migrate that file.
`check` remains read-only. Existing legacy history is retained. Every startup checks
schema against the canonical version as well as Flyway's migration validation.
Do not edit applied migrations; add the next numbered SQL file.

To restore a backup, stop all writers, retain the failed database for diagnosis, then
copy the chosen verified backup to a separate path and point `MEDICARE_DB_PATH` there.
Verify startup/health before using it. Backups and database files are local and ignored.

Connections use foreign keys, recursive triggers, DELETE journal, FULL synchronous mode
and a 5-second busy timeout. The pool has one connection. This is a single-instance
SQLite foundation; no concurrency/throughput guarantees have been benchmarked.

## Checks

`clean verify` runs use-case, JDBC health, HTTP startup/restart, architecture (including a
deliberate violation), migration/adoption/rollback and Hibernate mapping tests, then
produces the executable JAR. From the repository root also run:

```powershell
python -m unittest discover -s database/tests -v
```

GitHub Actions runs both suites on pushes and pull requests. Local requirements,
checklists and architecture notes are under ignored `docs/`.
