# Eventful (Java)

A full-stack event creation and free registration app for the Addon Shareware hiring assignment. The backend is Java 21 with Spring Boot; the UI uses Thymeleaf templates; H2 stores relational data locally.

## Run locally

Requirements: JDK 21 and Maven 3.8+.

1. Copy `.env.example` to `.env`. Change `APP_BASE_URL` and set `COOKIE_SECURE=true` when deploying behind HTTPS. SMTP is optional for local use.
2. From this directory, start the app:

   ```powershell
   mvn spring-boot:run
   ```

3. Open [http://localhost:8080](http://localhost:8080) and create an organization account.

Build a runnable jar with `mvn package`, then start it with `java -jar target/eventful-1.0.0.jar`. Set `PORT` to change the listener port. H2 data is saved in `data/`; uploads are saved in `uploads/`.

The source ZIP also includes the built JAR. After unzipping on a system with Java 21, run `run-app.bat` on Windows or `sh run-app.sh` on macOS/Linux; Maven is only needed if you want to rebuild from source.

## Stack

- **Java 21 + Spring Boot 3.4:** standard Java web application structure, validation, dependency injection, and embedded Tomcat.
- **Spring MVC + Thymeleaf:** server-rendered responsive pages and dynamic event registration forms.
- **Spring Data JPA + H2:** relational organizations, events, ticket categories, and registrations, persisted to a local H2 file database.
- **Spring Security:** CSRF protection for forms and BCrypt password hashing. Organizer ownership is checked in backend repository lookups.
- **JavaMail:** sends confirmation emails when SMTP settings are supplied; otherwise the app logs a local email preview.

## Core features

- Organization sign-up, login/logout, logo upload, password hashing, and session ID rotation on login and sign-up.
- Dashboard totals, active event count, event list, recent registrations, and create-event action.
- Event details for dates, time, category, venue, online/in-person format, organizer, and contact.
- Landing page builder: editable sections with add/remove/reorder controls, banner image upload or URL, accent color, and a private saved-draft preview.
- Dynamic form builder: short/long text, email, phone, number, dropdown, radio, checkbox, and date fields; required flags and custom choices.
- Multiple free ticket categories, quantities, registration dates, capacity display, automatic closing, publish/unpublish, and close/reopen actions.
- Public event pages, required/email/phone validation, unique registration IDs, confirmation page, and optional email delivery.
- Per-event participant list, expanded answer details, search, ticket/date filters, ticket capacity totals, CSV export, and event deletion.
- Responsive layouts, clear empty/error states, local image upload checks, and CSRF-protected state changes.

## Database overview

```text
organizations (1) ────< events (1) ────< tickets
                              │
                              └─────────< registrations >──── (0..1) tickets
```

Landing-page sections and registration form definitions are stored as JSON on an event. Registration answers are stored as JSON alongside normalized name, email, phone, ticket, registration code, and timestamp. Foreign keys connect registrations and tickets to their event.

## SMTP configuration

Set `SMTP_HOST`, `SMTP_PORT`, `SMTP_USER`, `SMTP_PASSWORD`, and `SMTP_FROM` in `.env`. Keep real credentials out of source control. If no SMTP host is configured, successful registrations are still saved and the email content is previewed in the server log.

## Not included

The optional platform admin panel, QR tickets, registration charts, drag-and-drop reordering, multiple page templates, and file-upload registration fields are not implemented. Banner and logo images use local storage by default; use persistent object storage for a hosted deployment. This is an assignment starter; add HTTPS, secure cookie settings, persistent storage, and operational monitoring for production.

## Test credentials

Create an organization at `/signup` after starting the app. The app does not ship shared credentials. The optional admin account is not applicable because the admin panel is not included.
