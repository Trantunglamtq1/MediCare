# MediCare Docker packaging

The Compose stack runs the Java 25 backend and the built web client:

```powershell
docker compose build
docker compose up -d
```

- Web: `http://localhost:3000`
- Backend health: `http://localhost:8080/actuator/health`
- SQLite volume: `medicare-data`, mounted at `/var/lib/medicare`.

The web container proxies `/api/*` to the backend, so browser requests remain
same-origin. The web image is built with `VITE_DEMO_MODE=false`.

For first-admin bootstrap, set these variables in a local `.env` file or the
shell; do not commit the file:

```text
MEDICARE_BOOTSTRAP_ENABLED=true
MEDICARE_ADMIN_EMAIL=admin@example.com
MEDICARE_ADMIN_PASSWORD=replace-with-a-long-secret
MEDICARE_ADMIN_NAME=MediCare Admin
```

Android is a native client and is not a Docker runtime. Its containerized build
is deferred until the repository has an Android SDK and Gradle wrapper policy.

The repository does not ship a shared default password. Test accounts must be
created in the local database: bootstrap the first admin, register a patient, and
provision a doctor through the admin API after valid specialty and clinic records
exist. Login is handled by the web and Android clients through `/api/v1/auth/login`
and the session token is sent as a Bearer header. The disabled users in
`database/seeds/demo.sql` and the accounts named in Java HTTP tests are synthetic
fixtures, not Docker login accounts.
