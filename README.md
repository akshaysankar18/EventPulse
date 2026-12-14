# EventPulse — Full-Stack Event Management & Registration Platform

EventPulse is a full-stack event management, registration, ticketing, and check-in platform built for organizations, college technical clubs, and developer communities.

It combines public event discovery, transactional individual and team registration, seat-accurate capacity enforcement, strict FIFO automatic waitlist promotion, cryptographic QR digital tickets, camera/manual organizer check-in, event schedules, announcements, in-app notifications, and real-time analytics.

---

## Key Features

### Public Website (Visitor)
- **Landing Page**: Hero showcase with live upcoming events, featured events, category discovery grid, and platform highlights.
- **Explore Events**: Full-text search by name/venue, filtering by category, online/offline/hybrid mode, date range, open seats only, chronological sorting, and pagination.
- **Event Details**: Cover banner, venue, organizer details, seat capacity progress bar, registration deadline, speakers, tracks/workshops, schedule timetable, sponsors, published announcements, FAQs, and live waitlist status.

### Authentication & Role-Based Access Control
- **JWT Authentication** with stateless Spring Security filter chain.
- **BCrypt** password hashing (strength 12).
- **Strict Role Enforcement**:
  - Public registration (`POST /api/auth/register`) always assigns `PARTICIPANT`.
  - Organizer accounts are provisioned via secure development seeding or administrative setup.
  - All `/api/organizer/**` endpoints enforce `ROLE_ORGANIZER` and event ownership at the backend layer.

### Transactional Registration & Automatic Waitlist Engine
- **Individual Registration** (1 seat) and **Team Registration** (validates event-specific `minTeamSize` and `maxTeamSize`, consumes `N` seats, and issues an individual QR ticket for **every** team member).
- **Concurrency Safety**: Acquires a pessimistic database write lock (`SELECT ... FOR UPDATE` via `@Lock(LockModeType.PESSIMISTIC_WRITE)`) on the `Event` row across registration, cancellation, and check-in transactions so concurrent requests never overbook capacity.
- **Strict FIFO Waitlist Promotion Policy**:
  - When an event reaches capacity (or has an active waitlist), eligible users/teams join the FIFO waitlist.
  - On cancellation, released seats trigger automatic promotion from the head of the waitlist (`createdAt ASC, id ASC`).
  - **Team Integrity Rule**: If the head of the queue is a team requiring more seats than currently available, promotion stops rather than silently bypassing the team. Tickets and in-app notifications are generated automatically upon promotion.

### Digital QR Ticketing & Check-In
- **Opaque Ticket Codes**: Cryptographically random identifiers (`EP-...`) containing zero personal information.
- **Backend QR Generation**: High-resolution PNG QR codes generated via **ZXing** (`GET /api/tickets/{ticketCode}/qr`) plus inline Base64 data URIs.
- **Organizer Check-In Console**: Live camera QR scanning (`html5-qrcode`) plus manual ticket-code input fallback, duplicate check-in rejection, event ownership validation, and live attendance counters.

### Organizer Console & Analytics
- Full event lifecycle management (`DRAFT` → `PUBLISHED` → `REGISTRATION_CLOSED` → `COMPLETED` / `CANCELLED`).
- Schedule session builder (validated against event start/end bounds).
- Announcements manager with automatic participant notifications upon publishing.
- Participant directory with search, status/type filters, team ticket inspection, and **CSV export**.
- Database-driven analytics dashboard powered by **Recharts**.

---

## Technology Stack

| Layer | Technologies |
| --- | --- |
| **Frontend** | React 18, TypeScript, Vite, Tailwind CSS, React Router, Lucide React, Axios, Recharts, React Hook Form, Zod, `html5-qrcode` |
| **Backend** | Java 17+ (Java 21 compatible), Spring Boot 3.2, Spring Web, Spring Security, Spring Data JPA, Spring Validation, JJWT, ZXing, Springdoc OpenAPI |
| **Database** | PostgreSQL 16 (Docker Compose) + H2 PostgreSQL-mode for automated tests & optional standalone `dev` profile |

---

## Architecture Overview

```
┌───────────────────────────┐       HTTPS / REST + JWT       ┌────────────────────────────────┐
│   React + Vite Frontend   │ ─────────────────────────────► │   Spring Boot REST Controllers │
│  (Public, Participant,    │                                │  (Auth, Events, Regs, Tickets, │
│   Organizer Dashboards)   │ ◄───────────────────────────── │   Organizer, Check-In)         │
└───────────────────────────┘        JSON / PNG / CSV        └───────────────┬────────────────┘
                                                                             │
                                                                             ▼
                                                             ┌────────────────────────────────┐
                                                             │   Service Layer (@Transactional│
                                                             │   + Pessimistic Event Locking) │
                                                             └───────────────┬────────────────┘
                                                                             │
                                                                             ▼
                                                             ┌────────────────────────────────┐
                                                             │   Spring Data JPA Repositories │
                                                             └───────────────┬────────────────┘
                                                                             │
                                                                             ▼
                                                             ┌────────────────────────────────┐
                                                             │        PostgreSQL 16           │
                                                             └────────────────────────────────┘
```

---

## Database Schema Overview

- `users`: User accounts (`id`, `full_name`, `email`, `password_hash`, `role`, `organization`, `phone`, `bio`, timestamps).
- `events`: Events (`id`, `name`, `slug`, `description`, `category`, `banner_url`, `start_date_time`, `end_date_time`, `venue`, `event_mode`, `max_participants`, `registration_deadline`, `allow_individual`, `allow_team`, `min_team_size`, `max_team_size`, `status`, `featured`, `organizer_id`) plus collection tables `event_speakers`, `event_sponsors`, `event_tracks`, and `event_faqs`.
- `registrations`: Individual and team registrations (`id`, `event_id`, `user_id`, `registration_type`, `team_name`, `status`, `created_at`, `updated_at`).
- `registration_attendees`: Per-seat attendees and unique opaque QR ticket codes (`id`, `registration_id`, `full_name`, `email`, `ticket_code`, `checked_in_at`, `checked_in_by_id`).
- `event_sessions`: Timetable entries (`id`, `event_id`, `title`, `description`, `speaker_name`, `start_time`, `end_time`, `venue`, `track_category`).
- `announcements`: Event announcements (`id`, `event_id`, `title`, `message`, `published`, `published_at`).
- `notifications`: In-app notifications (`id`, `user_id`, `event_id`, `title`, `message`, `type`, `is_read`, `created_at`).

---

## Setup & Installation

### 1. Configure Environment Variables
Copy the example environment file and adjust values as needed:
```bash
cp .env.example .env
```

### 2. Start PostgreSQL (Recommended via Docker Compose)
```bash
docker compose up -d
```
PostgreSQL 16 will listen on `localhost:5432` with database `eventpulse`.

### 3. Run the Backend
```bash
cd backend
mvn spring-boot:run
```
> **Standalone Local Dev Fallback (without Docker/PostgreSQL)**:
> If Docker or PostgreSQL is unavailable locally, run with the `dev` profile which uses a persistent file-backed H2 database in PostgreSQL compatibility mode:
> ```bash
> # PowerShell
> $env:SPRING_PROFILES_ACTIVE="dev"; mvn spring-boot:run
> ```

Backend starts on `http://localhost:8080`.
- **Swagger UI**: `http://localhost:8080/swagger-ui.html`
- **OpenAPI JSON**: `http://localhost:8080/v3/api-docs`

### 4. Run the Frontend
```bash
cd frontend
npm install
npm run dev
```
Frontend starts on `http://localhost:5173` and proxies `/api` requests to `http://localhost:8080`.

---

## Demo Accounts (Local Development Seed)

When `APP_SEED_ENABLED=true` (enabled by default in development), `DataSeeder` creates:

| Role | Email | Password |
| --- | --- | --- |
| **Organizer** | `organizer@eventpulse.io` | `Organizer@123` |
| **Participant** | `participant@eventpulse.io` | `Participant@123` |

---

## Running Automated Tests

The backend integration test suite covers authentication, RBAC, individual & team registration validation, duplicate prevention, deadline & closed-event checks, strict FIFO waitlist promotion, multi-threaded concurrent capacity enforcement, and QR check-in validation:

```bash
cd backend
mvn test
```

---

## Screenshots

> Add screenshots of the Landing Page, Event Details, Participant QR Tickets, Organizer Analytics, and Live QR Check-In Console here for portfolio presentation.

---

## Known MVP Scope & Future Enhancements
- **Email Delivery**: Notifications are delivered in-app (`notifications` table & notification bell) rather than sending external SMTP emails when no mail provider is configured.
- **Future Enhancements**: Paid ticketing via Stripe, calendar `.ics` exports, external SMTP/webhook notifications, and multi-organizer co-host permissions.
