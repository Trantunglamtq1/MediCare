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
