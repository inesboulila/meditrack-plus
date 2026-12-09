# MediTrack+ – Personal Health Management

Android app + REST API for managing medical appointments, medication schedules (with reminder
notifications) and personal health records (height, weight, blood glucose) with trend charts that can be
shared during medical consultations.

| Layer    | Tech                                                                 |
|----------|----------------------------------------------------------------------|
| Mobile   | Kotlin, XML layouts + ViewBinding, Retrofit, AlarmManager, MPAndroidChart |
| Backend  | Spring Boot 3 (Kotlin), Spring Security + JWT, Spring Data JPA, Flyway |
| Database | PostgreSQL 16                                                        |

```
meditrack-plus/
├── android-app/        Android Studio project
├── backend/            Spring Boot REST API
└── docker-compose.yml  PostgreSQL + API
```

> The app never talks to PostgreSQL directly. It calls the REST API, which owns the database.

## Run the backend
```bash
docker compose up --build        # API on http://localhost:8080, Postgres on :5432
```
Schema is created automatically by Flyway (`backend/src/main/resources/db/migration`).
Set a real secret for anything beyond local dev: `JWT_SECRET=<32+ random chars> docker compose up`.

Without Docker: start Postgres, then `cd backend && gradle bootRun` (env vars `DB_URL`, `DB_USER`, `DB_PASSWORD`, `JWT_SECRET`).

## Run the Android app
1. Open `android-app/` in Android Studio (Koala or newer, JDK 17) and let Gradle sync.
2. Run on an emulator – it reaches your PC's API at `http://10.0.2.2:8080/`.
   On a physical phone, change `API_BASE_URL` in `android-app/app/build.gradle.kts` to `http://<your-PC-LAN-IP>:8080/`.
3. Register an account, then add medications, appointments and measurements.

## API
All routes except `/api/auth/**` require `Authorization: Bearer <jwt>`.

| Method | Route | Purpose |
|--------|-------|---------|
| POST | `/api/auth/register` `/api/auth/login` | Returns `{token, fullName}` |
| GET/POST/PUT/DELETE | `/api/appointments[/{id}]` | Appointments |
| GET/POST/PUT/DELETE | `/api/medications[/{id}]` | Medication schedules |
| GET/POST/DELETE | `/api/records[/{id}]?type=WEIGHT\|HEIGHT\|GLUCOSE` | Health measurements |

Every query is scoped to the authenticated user.

## Features
- **Medication reminders** – a daily exact alarm per medication (honours start/end dates), re-armed after
  each notification, after reboot, and whenever the medication list syncs.
- **Health tracking** – weight (kg), height (cm), glucose (mg/dL) with a line chart over time.
- **Share with doctor** – exports the selected history as plain text via the Android share sheet.

## Known limitations / next steps
- Dates and times are typed as text (`yyyy-MM-dd`, `HH:mm`); swap in Material date/time pickers.
- Android→API traffic is cleartext HTTP for local dev. Use HTTPS and remove `usesCleartextTraffic` for production.
- Add a launcher icon, edit support for items in the Android UI (the API already has `PUT`), and tests.
- Generate the Gradle wrapper jar once with `gradle wrapper` if you want `./gradlew` for the backend.
