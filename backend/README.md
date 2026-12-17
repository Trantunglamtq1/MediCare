# MediCare backend

Requires JDK 25 (the current Java LTS). Maven Wrapper downloads Maven 3.9.9 on first use. No local Spec Kit files
or business documents are needed to build and run.

From `backend/`:

```powershell
# JAVA_HOME must point to your JDK 25 installation.
.\mvnw.cmd -B -ntp clean verify
$env:MEDICARE_DB_PATH='E:\Medicare\database\data\backend-local.sqlite'
java -jar target/medicare-backend-0.1.0-SNAPSHOT.jar
```

On Linux/macOS use `./mvnw -B -ntp clean verify` and set the same environment variables
with your shell. Default database path is `../database/data/medicare.sqlite`, relative
to the process working directory. Prefer an explicit absolute `MEDICARE_DB_PATH`.
`PORT` defaults to 8080; `MEDICARE_BIND_ADDRESS` defaults to `127.0.0.1`.

`GET /actuator/health` returns `200 {"status":"UP"}` or `503 {"status":"DOWN"}`.
Only health is exposed through Actuator; details are hidden. F01 provides the identity endpoints below.
It never loads the demo seed; new databases contain the baseline role catalog only unless
admin bootstrap is explicitly enabled.

## Schema ownership and existing databases

SQL in `../database/migrations/` is packaged without filtering and owned by Flyway.
Hibernate uses `validate`; it never creates or updates application tables. Identity mappings validate account, role, profile, session and audit columns. F00 verifies dialect,
epoch conversion and validation failures using test-only mappings against real SQLite.

Before adopting a legacy database, stop the backend and every writer, including Python
tools and SQL editors. Test adoption on a copy first. Startup accepts only verified
legacy versions 1/2/3 with known filenames/checksums (LF/CRLF accepted), matching schema,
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

## Identity API (F01)

- `POST /api/v1/auth/register`: JSON `email`, `fullName`, `password`; returns 201 account
  identity. Creates only a patient and its own profile; unknown fields (including role) are rejected.
- `POST /api/v1/auth/login`: JSON `email`, `password`; returns `token`, `tokenType`,
  `expiresAt` and `identity`. Use `Authorization: Bearer <token>` on protected requests.
- `GET /api/v1/auth/me`: returns current `id`, `email`, `fullName`, `roles`, `expiresAt`.
- `POST /api/v1/auth/logout`: revokes the presented session; returns 204.

Email is trimmed/lowercased and limited to 254 ASCII characters. Registration requires a
trimmed name of 1..120 characters and an untrimmed password of 12..128 characters. Login
accepts 1..128 password characters for existing credentials. Passwords use salted
PBKDF2-HMAC-SHA256 (600000 iterations); opaque 256-bit bearer credentials are stored only
as SHA-256 digests. Invalid/disabled credentials return the same 401. Sessions reread
current account status and roles; disabling an account immediately denies its sessions.
Only admin, doctor and patient roles are supported by this API increment.

`MEDICARE_SESSION_TTL_SECONDS` defaults to 28800 (8 hours), allowed range 60..86400.
Login reserves up to five attempts per normalized email and 1000 total in a fixed
15-minute window, including successful attempts. Counters persist across restart; 429
includes `Retry-After`. This limiter supports one backend instance. Expired counter rows
are pruned on later attempts. Revoked/expired session rows remain as history.

For the first administrator, opt in with `MEDICARE_BOOTSTRAP_ENABLED=true` and supply
`MEDICARE_ADMIN_EMAIL` and `MEDICARE_ADMIN_PASSWORD` through the deployment secret/config
facility. Optional `MEDICARE_ADMIN_NAME` defaults to Administrator. Disable bootstrap
and remove its credentials after provisioning. Incomplete enabled config fails startup.
Bootstrap does not promote an existing patient/doctor, reset passwords or create another
administrator when any admin already exists. Doctor provisioning belongs to F03.

Protected `/api/v1/admin/**`, `/doctor/**`, `/patient/**` require the matching role;
other `/api/**` routes require authentication. No future business endpoints are introduced
by these rules. Other unmatched routes are denied. No Basic/form/cookie authentication.
Use TLS at the deployment boundary; token-bearing responses use `Cache-Control: no-store`.
Errors return `{code,message}` with 400/401/403/409/429 or a sanitized server error.
Registration, login, logout and admin bootstrap append credential-free audit events atomically.

## Admin specialties (F02)

Admin bearer credentials are required on all four routes:

- `GET /api/v1/admin/specialties?page=0&size=20`: `{items:[{id,code,name}],page,size,total}`;
  ascending ID, page 0..1000000, size 1..100. An out-of-range page returns an empty list.
- `POST /api/v1/admin/specialties`: `{code,name}`, returns 201 and Location.
- `PATCH /api/v1/admin/specialties/{id}`: `{code?,name?}`, returns updated item.
  Omitted fields remain unchanged; null, unknown fields and empty patches are rejected.
- `DELETE /api/v1/admin/specialties/{id}`: 204; referenced items return 409.

Codes accept ASCII letters/digits/underscore/hyphen, start with a letter, max 32 characters;
trimmed and stored uppercase. Names are trimmed, 1..120 characters, no control characters.
Canonical duplicate codes (including legacy case/space variants) return 409. IDs must be
positive; missing items return 404; invalid input 400; missing credentials 401; wrong role 403.
Mutation and credential-free specialty audit commit atomically; audit failure rolls back.
Existing schema/FKs are reused without rewriting legacy rows. Concurrent mutations serialize
on the supported single backend SQLite connection; field patches use last committed values.
No doctor management or patient catalog endpoints are included in F02.

## Admin doctors (F03)

Admin-only `/api/v1/admin/doctors`: GET collection with `page`, `size`, `q`, `status`,
`specialtyId`; GET `/{id}`; POST collection; PATCH `/{id}`; PATCH `/{id}/status`.
Pages default 0/20, maximum size 100; stable doctor ID order. Query max 100 characters,
substring search on name/email/license (SQLite ASCII case folding). Status active/disabled.

Creation requires `email`, `fullName`, `password`, `licenseNumber`, `specialtyIds`, `clinicIds`;
optional `phone`, `biography`. F01 email/password limits apply. License is trimmed uppercase
ASCII letters/digits with `._/-`, starts alphanumeric, max64; canonical duplicates rejected.
Name 1..120, phone <=30, biography <=1000; text controls rejected. Each selection has 1..50
unique positive IDs, existing specialties and active clinics required. Clinic catalog is
operator-provisioned in this increment; no clinic management endpoint is included.

PATCH permits fullName/phone/biography/licenseNumber/specialtyIds/clinicIds only; omitted
fields unchanged; null allowed only phone/biography. Roles/email/password/status cannot be
changed by profile patch. Unknown fields and scalar/type coercion are rejected. Doctor role
is assigned internally; responses contain administrative fields without hashes/tokens/clinical data.
Clinic replacement deactivates missing assignments, retains their IDs/schedules and reactivates
existing selections. Creation/edit/status and doctor audit are atomic.

Status body `{status:"active"}` or `{status:"disabled"}` synchronizes user/doctor and disables
all current sessions on lock. Unlock never restores old tokens. No historical records are
removed. Migration004 blocks new booked/confirmed/checked-in appointment inserts for inactive
doctor/account/assignment/clinic, while historical completed/cancelled imports and existing
appointment processing remain possible. Future booking API must enforce the same availability
before persistence. Verified legacy adoption now recognizes versions 1..4 with backup.

## Admin patient accounts (F04)

Admin-only `/api/v1/admin/patients`: GET collection with `page`, `size`, `q`, `status`;
GET `/{accountId}`; PATCH `/{accountId}/status` with `{status:"active"}` or
`{status:"disabled"}`. The route ID is the user account ID. Only accounts whose sole
role is patient are included. An account without a linked profile is still listed;
an unlinked legacy profile is not an account. Pages default to 0/20, maximum size 100,
stable account ID order; `q` is a trimmed, case-insensitive ASCII substring search on
account name/email and optional profile code.

Responses contain only `id`, `email`, `fullName`, `phone`, `status`, `patientId`,
`patientCode`. Profile IDs/codes are null if no own profile exists. No clinical, contact
emergency, address, birth date, credential or role details are returned. Missing or
out-of-scope account IDs return 404; invalid input 400; no bearer 401; wrong role 403.
Disabling revokes current sessions and prevents login; reenabling needs a fresh login.
Every valid status request, including repeated status, appends a patient account audit in
the same transaction. Migration005 rejects new active bookings for linked disabled patient
accounts, preserving existing clinical history and unlinked legacy patient behavior.
Verified legacy adoption recognizes versions 1..5 with backup.

## Patient own profile (F05)

Authenticated patient-only `GET /api/v1/me/profile` returns `accountId`, `patientId`,
`patientCode`, `email`, `fullName`, `birthDate`, `sex`, `phone` and `address` for the
bearer account's linked profile. `PATCH` at the same path accepts a nonempty subset of
`fullName`, `birthDate`, `sex`, `phone`, `address`; omitted values remain unchanged and
null clears optional birth date, phone and address. Account/profile IDs, code, email,
roles and status are never writable through this route. A missing own profile returns 404.

Name is trimmed to 1..120 characters; optional phone/address are trimmed to 30/500
characters; control characters are rejected. Birth date is a real `YYYY-MM-DD` date
no later than today; sex is `male`, `female`, `other` or `unknown`. Invalid or unknown
fields return 400. The account name/phone and profile fields update atomically with a
`patient_profile` audit event. No family-member, clinical or cross-patient access is
provided.
