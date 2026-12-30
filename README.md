# JobTrack Pro

A full-stack job application tracker built with React and Spring Boot.

## The problem it solves

When you apply to many companies, the details end up scattered across emails, notes and
spreadsheets. It gets hard to remember where you applied, which resume version you sent,
and who you need to follow up with.

JobTrack Pro keeps this in one place. After signing in you can:

- Save each application with its company, role, location, status, applied date, job link, notes and resume version
- Search applications by company, role, location or status
- Record interview rounds for each application, with dates, outcomes and follow-up dates
- Add reminders and see which ones are overdue
- See how many applications are Applied, Interview, Offer or Rejected

Each user can only see and change their own data. Reminders are shown in the app; it does
not send emails or notifications.

## Architecture

```mermaid
flowchart LR
    UI["React app<br/>(Vite, port 5173)"] -->|"JSON + Bearer token"| F["JwtFilter<br/>who is calling?"]
    subgraph API["Spring Boot API (port 8080)"]
        F --> C["Controllers"]
        C --> S["Services<br/>does this record belong to them?"]
        S --> R["JPA repositories"]
    end
    R --> DB[("PostgreSQL")]
```

A `User` has many `Job`s and `Reminder`s. A `Job` has many `InterviewRound`s.

**How a request is secured**

1. Login returns a signed JWT. The React app sends it as `Authorization: Bearer <token>`.
2. `JwtFilter` verifies the signature and expiry, and sets the current user.
3. The service checks that the record belongs to that user before reading, changing or deleting it.

The user is always taken from the token, never from an id sent in the request.

## Tech stack

| Part | Technology |
|---|---|
| Frontend | React 18, React Router 7, Axios, Tailwind CSS 3, Vite 8 |
| Backend | Java 17, Spring Boot 4, Spring Security, Spring Data JPA |
| Auth | JWT (jjwt), BCrypt password hashing |
| Database | PostgreSQL (H2 in-memory for tests) |
| Tests | JUnit 5, MockMvc |

## Setup

You need Java 17, Node.js 20.19+ (or 22.12+) and PostgreSQL.

**1. Create a database**

```bash
createdb jobtrackpro
```

**2. Start the backend**

```bash
cd jobtrackpro-backend
cp .env.example .env      # then fill in your values
./mvnw spring-boot:run
```

Run it from the `jobtrackpro-backend` folder, because `.env` is read from the current folder.
Tables are created automatically on first start.

**3. Start the frontend** in a second terminal

```bash
cd jobtrackpro-frontend
cp .env.example .env
npm install
npm run dev
```

Open http://localhost:5173 and create an account.

### Environment variables

Real environment variables take priority over `.env`. Both `.env` files are git-ignored.

| Variable | Where | Required | Description |
|---|---|---|---|
| `DB_URL` | backend | yes | For example `jdbc:postgresql://localhost:5432/jobtrackpro` |
| `DB_USERNAME` | backend | yes | Database user |
| `DB_PASSWORD` | backend | yes | Database password |
| `JWT_SECRET` | backend | yes | Signs login tokens. At least 32 characters: `openssl rand -hex 32` |
| `JWT_EXPIRATION_MS` | backend | no | Login lifetime in milliseconds. Default 24 hours |
| `VITE_API_URL` | frontend | yes | Backend address, for example `http://localhost:8080` |

## API

All endpoints except `/auth/**` need the `Authorization: Bearer <token>` header.

| Method | Path | What it does |
|---|---|---|
| POST | `/auth/register` | Create an account and return a token |
| POST | `/auth/login` | Log in and return a token |
| GET | `/jobs` | List your applications, newest applied date first |
| POST | `/jobs` | Add an application (`company` and `role` are required) |
| PUT | `/jobs/{jobId}` | Update an application (`company` and `role` are required) |
| DELETE | `/jobs/{jobId}` | Delete an application and its interview rounds |
| GET | `/jobs/status?status=Interview` | List your applications with one status |
| GET | `/jobs/stats` | Count your applications by status |
| GET | `/interviews?jobId={id}` | List the rounds of one of your applications |
| POST | `/interviews?jobId={id}` | Add a round to one of your applications |
| DELETE | `/interviews/{roundId}` | Delete a round |
| GET | `/reminders` | List your reminders |
| POST | `/reminders` | Add a reminder |
| DELETE | `/reminders/{reminderId}` | Delete a reminder |
| GET | `/dashboard/total` | Your total number of applications |
| GET | `/dashboard/interviews` | Your applications with status Interview |
| GET | `/dashboard/offers` | Your applications with status Offer |
| GET | `/dashboard/success-rate` | Offers as a percentage of all your applications |

### Errors

Errors return JSON such as `{"message": "Job not found"}`. Validation errors return one
message per field, such as `{"company": "Company can not be empty"}`.

| Status | Meaning |
|---|---|
| 400 | Invalid input |
| 401 | Not logged in, expired token, or wrong email or password |
| 403 | The record belongs to another user |
| 404 | The record does not exist |
| 409 | The email is already registered |

## Tests

```bash
cd jobtrackpro-backend
./mvnw test
```

The tests use an in-memory database, so they need no setup. They create two users and check
over HTTP that user B cannot read, change or delete user A's data.

GitHub Actions runs these tests, plus the frontend lint and build, on every pull request
and every push to `main`.
