# Film Festival Submission Portal

Spring Boot Lab 02 REST API for managing filmmaker profiles and draft film entries backed by a persistent relational database.

## Tech Stack

- Java 17+ (verified on JDK 25)
- Spring Boot 4.1.2 (`webmvc`, `data-jpa`, `validation`)
- H2 file-based relational database (`./data/film-festival-db`)
- Maven Wrapper (`mvnw` / `mvnw.cmd`)
- JUnit 5 & Spring MockMvc integration tests

## Project Structure

Base package: `edu.sst.filmfestivalsubmissionportal`

- `FilmFestivalSubmissionPortalApplication` — Spring Boot entry point
- `entity` — `FilmmakerProfile`, `FilmEntry`
- `repository` — `FilmmakerProfileRepository`, `FilmEntryRepository`
- `dto` — `FilmmakerProfileCreateRequest`, `FilmmakerProfileReplaceRequest`, `FilmmakerProfilePatchRequest`, `FilmmakerProfileResponse`, `FilmEntryCreateRequest`, `FilmEntryReplaceRequest`, `FilmEntryPatchRequest`, `FilmEntryResponse`
- `service` — `FilmmakerProfileService`, `FilmEntryService`
- `controller` — `FilmmakerProfileController`, `FilmEntryController`

## Setup and Running

### Run the application

On Windows (PowerShell):

```powershell
.\mvnw.cmd spring-boot:run
```

On macOS/Linux:

```bash
./mvnw spring-boot:run
```

The server listens on `http://localhost:8080`.

### Run automated tests

On Windows (PowerShell):

```powershell
.\mvnw.cmd clean test
```

On macOS/Linux:

```bash
./mvnw clean test
```

## Database Configuration

The application connects to a persistent, file-based H2 relational database configured in `src/main/resources/application.properties`:

```properties
spring.application.name=Film Festival Submission Portal
spring.datasource.url=jdbc:h2:file:./data/film-festival-db
spring.datasource.driver-class-name=org.h2.Driver
spring.datasource.username=sa
spring.datasource.password=
spring.jpa.hibernate.ddl-auto=update
spring.jpa.open-in-view=false
```

Records are written to `./data/film-festival-db.mv.db` and survive application restarts. The `data/` directory is ignored by Git so local database files are not committed.

Automated tests use an isolated in-memory H2 database configured in `src/test/resources/application.properties` (`create-drop`) so tests never modify local application data.

## API Endpoints

### Filmmaker Profiles (`/api/profiles`)

| Method | Path | Controller Method | Success Status | Description |
| --- | --- | --- | --- | --- |
| `POST` | `/api/profiles` | `create` | `201 Created` | Create a filmmaker profile |
| `GET` | `/api/profiles` | `findAll` | `200 OK` | List all filmmaker profiles |
| `GET` | `/api/profiles/{id}` | `findById` | `200 OK` | Get a filmmaker profile by ID |
| `PUT` | `/api/profiles/{id}` | `replace` | `200 OK` | Replace full editable state |
| `PATCH` | `/api/profiles/{id}` | `patch` | `200 OK` | Partially update supplied fields |
| `GET` | `/api/profiles/search?tag=...` | `searchByTag` | `200 OK` | Case-insensitive distinct tag search |

### Film Entries (`/api/listings`)

| Method | Path | Controller Method | Success Status | Description |
| --- | --- | --- | --- | --- |
| `POST` | `/api/listings` | `create` | `201 Created` | Create a film entry linked to an existing owner |
| `GET` | `/api/listings` | `findAll` | `200 OK` | List all film entries |
| `GET` | `/api/listings/{id}` | `findById` | `200 OK` | Get a film entry by ID |
| `PUT` | `/api/listings/{id}` | `replace` | `200 OK` | Replace full editable state |
| `PATCH` | `/api/listings/{id}` | `patch` | `200 OK` | Partially update supplied fields |
| `GET` | `/api/listings/search?tag=...` | `searchByTag` | `200 OK` | Case-insensitive distinct tag search |
| `GET` | `/api/listings/by-owner/{ownerId}` | `findByOwnerId` | `200 OK` | List entries owned by an existing filmmaker |

### Status Code Policy

- `201 Created`: resource created
- `200 OK`: reads, lists, searches (returns `[]` when empty), and updates
- `400 Bad Request`: invalid input (blank required fields, invalid email format, blank tag entries, missing/blank `tag` search query parameter)
- `404 Not Found`: missing profile, missing listing, or unknown owner on create/update/owner lookup
- `409 Conflict`: duplicate contact email (case-insensitive) on create, replace, or patch

## DTO Design Decisions

- Separate Java `record` DTOs are used for create, replace, patch, and response payloads on both resources.
- JPA entities never leave the persistence and service layers.
- Relationships are represented in `FilmEntry` via a required `@ManyToOne` `owner` foreign key (`owner_id`) and exposed in `FilmEntry` DTOs as `ownerId`.
- Generated IDs are never accepted from request DTOs and are preserved across updates.
- Emails are trimmed and normalized to lowercase; uniqueness is enforced both by `findByEmailIgnoreCase` in the service and by a unique database constraint.
- Tags are stored in `@ElementCollection` join tables (`filmmaker_profile_tags`, `film_entry_tags`), trimmed, validated to reject blank entries, and deduplicated case-insensitively. Custom JPQL queries use `SELECT DISTINCT` with `LOWER(t) = LOWER(:tag)` and bound `:tag` parameters.

### Update Semantics: PUT vs PATCH and Explicit `null`

- **`PUT` (Replace)**: Supplies the complete editable state. Required fields (`name`, `email` for profiles; `title`, `ownerId` for listings) must be present and valid (`400` otherwise). Optional fields (`bio`, `synopsis`) set to `null` clear the stored value. Passing `null` or `[]` for `tags` clears all tags.
- **`PATCH` (Partial Update)**: Changes only non-null fields. Because request DTOs are standard Java records, omitted JSON fields and explicit `null` values both deserialize as `null` and are **ignored** (the existing persisted value is preserved). Non-null `name`, `email`, or `title` values must still be non-blank (`400` if blank), and non-null `email` values must be valid and unique (`400` / `409`). Passing `""` for `bio`/`synopsis` clears it; passing `[]` for `tags` clears all tags.

## Endpoint Examples

### 1. Create Filmmaker Profile (`POST /api/profiles`)

Request:

```json
{
  "name": "Mira Sen",
  "email": "mira@example.test",
  "bio": "Independent documentary filmmaker",
  "tags": ["documentary"]
}
```

Response (`201 Created`):

```json
{
  "id": 1,
  "name": "Mira Sen",
  "email": "mira@example.test",
  "bio": "Independent documentary filmmaker",
  "tags": ["documentary"]
}
```

### 2. Create Film Entry (`POST /api/listings`)

Request:

```json
{
  "title": "Night Market",
  "synopsis": "Short documentary about an evening market",
  "tags": ["short-film"],
  "ownerId": 1
}
```

Response (`201 Created`):

```json
{
  "id": 1,
  "title": "Night Market",
  "synopsis": "Short documentary about an evening market",
  "tags": ["short-film"],
  "ownerId": 1
}
```

### 3. Mixed-Case Tag Search

- `GET /api/profiles/search?tag=DoCuMeNtArY` -> `200 OK`, returns `[Mira Sen]`
- `GET /api/listings/search?tag=Short-Film` -> `200 OK`, returns `[Night Market]`
- `GET /api/listings/search?tag=unknown` -> `200 OK`, returns `[]`

### 4. Owner Lookup

- `GET /api/listings/by-owner/1` -> `200 OK`, returns `[Night Market]`
- `GET /api/listings/by-owner/999999` -> `404 Not Found`

### 5. Partial Update (`PATCH /api/profiles/1`)

Request:

```json
{
  "name": null,
  "bio": "Award-winning documentary filmmaker"
}
```

Response (`200 OK`):

```json
{
  "id": 1,
  "name": "Mira Sen",
  "email": "mira@example.test",
  "bio": "Award-winning documentary filmmaker",
  "tags": ["documentary"]
}
```

## Postman Collection

Import `postman/Film-Festival-Submission-Portal.postman_collection.json` into Postman. It includes requests for every endpoint, the Mira Sen / Night Market walkthrough, `PUT` replacement, `PATCH` with explicit `null` preservation, mixed-case tag searches, empty result checks, validation errors (`400`), missing records/owners (`404`), and duplicate email conflicts (`409`).

## Verification Results

### Automated Integration Tests

Executed via `mvnw.cmd -o clean test` (with Mockito agent configured for sandboxed JDK 25 execution):

- `FilmFestivalSubmissionPortalApplicationTests`: `3` tests run, `0` failures, `0` errors, `0` skipped
  - `sampleWalkthroughAndCaseInsensitiveTagSearch` — verified `Mira Sen` creation (`201`), `Night Market` creation (`201`), duplicate-case tag deduplication, mixed-case tag searches (`DoCuMeNtArY`, `Short-Film`), and owner lookup (`/api/listings/by-owner/{ownerId}`)
  - `replaceAndPatchPreserveRulesAndExplicitNullBehavior` — verified `PUT` full replacement (including clearing `bio` with `null`), `PATCH` partial updates preserving omitted and explicit-`null` fields, owner reassignment, and preserved IDs
  - `validationConflictsMissingRecordsAndEmptyResults` — verified empty `[]` responses (`200`), duplicate email conflicts (`409` on case-insensitive create and patch), invalid inputs (`400` for blank fields, invalid email, blank tags, blank search tag, missing `ownerId`), and missing record/owner lookups (`404` including `/api/listings/by-owner/999999`)

### Packaging & Restart Persistence Check

- Packaged executable JAR (`mvnw.cmd -o package -DskipTests`): `BUILD SUCCESS`
- Started the JAR against a file-based H2 database, created `Mira Sen` (`id=1`) and `Night Market` (`id=1`), waited for H2 flush, stopped the process, restarted the JAR against the same database file, and verified:
  - `GET /api/profiles` returned `Mira Sen` with DTO fields (`id`, `name`, `email`, `bio`, `tags`)
  - `GET /api/listings` returned `Night Market` with DTO fields (`id`, `title`, `synopsis`, `tags`, `ownerId`)
  - `GET /api/profiles/search?tag=DoCuMeNtArY` returned `[Mira Sen]`
  - `GET /api/listings/search?tag=SHORT-FILM` returned `[Night Market]`
  - `GET /api/listings/by-owner/1` returned `[Night Market]`
