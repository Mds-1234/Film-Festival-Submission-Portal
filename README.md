# Film Festival Submission Portal

A Spring Boot REST API for managing filmmaker profiles and their draft film submissions. This project is developed as part of Spring Boot Lab 02.

## Tech Stack

- Java 17
- Spring Boot 4.1.2
- Spring Data JPA
- Spring Web MVC
- Spring Validation
- H2 Database
- Maven
- JUnit 5 and MockMvc

## Project Structure

Base package: `edu.sst.filmfestivalsubmissionportal`

```text
src/
├── main/
│   ├── java/edu/sst/filmfestivalsubmissionportal/
│   │   ├── controller/
│   │   │   ├── FilmmakerProfileController.java
│   │   │   └── FilmEntryController.java
│   │   ├── dto/
│   │   │   ├── FilmmakerProfileCreateRequest.java
│   │   │   ├── FilmmakerProfileReplaceRequest.java
│   │   │   ├── FilmmakerProfilePatchRequest.java
│   │   │   ├── FilmmakerProfileResponse.java
│   │   │   ├── FilmEntryCreateRequest.java
│   │   │   ├── FilmEntryReplaceRequest.java
│   │   │   ├── FilmEntryPatchRequest.java
│   │   │   └── FilmEntryResponse.java
│   │   ├── entity/
│   │   │   ├── FilmmakerProfile.java
│   │   │   └── FilmEntry.java
│   │   ├── repository/
│   │   │   ├── FilmmakerProfileRepository.java
│   │   │   └── FilmEntryRepository.java
│   │   ├── service/
│   │   │   ├── FilmmakerProfileService.java
│   │   │   └── FilmEntryService.java
│   │   └── FilmFestivalSubmissionPortalApplication.java
│   └── resources/
│       └── application.properties
└── test/
    └── java/
        └── edu/sst/filmfestivalsubmissionportal/
            └── FilmFestivalSubmissionPortalApplicationTests.java
```

## Database Configuration

The application uses a file-based H2 relational database.

Configuration in `src/main/resources/application.properties`:

```properties
spring.application.name=Film Festival Submission Portal
spring.datasource.url=jdbc:h2:file:./data/film-festival-db
spring.datasource.driver-class-name=org.h2.Driver
spring.datasource.username=sa
spring.datasource.password=
spring.jpa.hibernate.ddl-auto=update
spring.jpa.open-in-view=false
```

The database is stored in the `data/` directory. Data persists across application restarts.

Automated tests use a separate in-memory H2 database to avoid modifying application data.

## Setup and Running

### Prerequisites

- Java 17 or higher
- Git (optional)
- Maven Wrapper (included in the project)

### Run the application

Clone the repository:

```bash
git clone https://github.com/Mds-1234/Film-Festival-Submission-Portal
cd "Film Festival Submission Portal"
```

On Windows (PowerShell):

```powershell
.\mvnw.cmd spring-boot:run
```

On Linux/macOS:

```bash
./mvnw spring-boot:run
```

The application runs at:

`http://localhost:8080`

### Run tests

Windows:

```powershell
.\mvnw.cmd clean test
```

Linux/macOS:

```bash
./mvnw clean test
```

## API Endpoints

### 1. Filmmaker Profiles

Base URL: `/api/profiles`

| HTTP Method | Endpoint | Description |
|---|---|---|
| POST | `/api/profiles` | Create a filmmaker profile |
| GET | `/api/profiles` | Retrieve all profiles |
| GET | `/api/profiles/{id}` | Retrieve a profile by ID |
| PUT | `/api/profiles/{id}` | Replace a profile |
| PATCH | `/api/profiles/{id}` | Partially update a profile |
| GET | `/api/profiles/search?tag={tag}` | Search profiles by tag |

### 2. Film Entries

Base URL: `/api/listings`

| HTTP Method | Endpoint | Description |
|---|---|---|
| POST | `/api/listings` | Create a film entry |
| GET | `/api/listings` | Retrieve all film entries |
| GET | `/api/listings/{id}` | Retrieve an entry by ID |
| PUT | `/api/listings/{id}` | Replace a film entry |
| PATCH | `/api/listings/{id}` | Partially update an entry |
| GET | `/api/listings/search?tag={tag}` | Search entries by tag |
| GET | `/api/listings/by-owner/{ownerId}` | Retrieve entries by filmmaker ID |

## API Examples

### 1. Create a Filmmaker Profile

`POST /api/profiles`

Request:

```json
{
  "name": "Mira Sen",
  "email": "mira@example.test",
  "bio": "Independent documentary filmmaker",
  "tags": ["documentary"]
}
```

Response: `201 Created`

```json
{
  "id": 1,
  "name": "Mira Sen",
  "email": "mira@example.test",
  "bio": "Independent documentary filmmaker",
  "tags": ["documentary"]
}
```

### 2. Create a Film Entry

`POST /api/listings`

Request:

```json
{
  "title": "Night Market",
  "synopsis": "Short documentary about an evening market",
  "tags": ["short-film"],
  "ownerId": 1
}
```

Response: `201 Created`

```json
{
  "id": 1,
  "title": "Night Market",
  "synopsis": "Short documentary about an evening market",
  "tags": ["short-film"],
  "ownerId": 1
}
```

### 3. Search by Tag

Search filmmaker profiles:

```http
GET /api/profiles/search?tag=DoCuMeNtArY
```

Search film entries:

```http
GET /api/listings/search?tag=SHORT-FILM
```

Both searches are case-insensitive and match complete tags.

### 4. Retrieve Films by Owner

```http
GET /api/listings/by-owner/1
```

Returns all film entries belonging to the specified filmmaker.

## DTO Design Decisions

Separate DTOs are implemented for create, replace, patch, and response operations for both resources.

- CreateRequest: Accepts the fields required to create a resource.
- ReplaceRequest: Accepts the complete editable state of a resource.
- PatchRequest: Accepts fields for partial updates.
- Response: Defines the data returned by the API.

Entities are not directly exposed through controllers. Services handle entity-to-DTO and DTO-to-entity mapping.

Generated IDs are managed by JPA and are preserved during updates.

### Entity Relationship

A filmmaker profile can have multiple film entries.

Each film entry belongs to exactly one existing filmmaker profile through a `@ManyToOne` relationship.

The relationship is maintained using the `owner_id` foreign key.

### Tag Handling

- Tags are stored using JPA element collections.
- Tag searches are case-insensitive.
- Complete tag matching is used instead of partial matching.
- Duplicate tags are removed without regard to case.
- Blank tags are rejected.

### Email Handling

- Contact emails must be unique.
- Email comparisons are case-insensitive.
- Emails are trimmed and normalized to lowercase.
- Duplicate email submissions return `409 Conflict`.

## PUT and PATCH Behaviour

### PUT

PUT replaces the complete editable state of a resource.

Required fields must be supplied. Optional fields can be set to `null` to clear their values.

Passing `null` or an empty array for tags clears the existing tags.

### PATCH

PATCH updates only the supplied non-null fields.

- Omitted fields remain unchanged.
- Explicit `null` values are ignored.
- Empty strings can clear optional text fields such as bio and synopsis.
- Empty tag arrays clear existing tags.
- Generated IDs remain unchanged.

## HTTP Status Codes

| Status Code | Description |
|---|---|
| 200 OK | Successful retrieval or update |
| 201 Created | Resource successfully created |
| 400 Bad Request | Invalid request data |
| 404 Not Found | Requested resource or owner does not exist |
| 409 Conflict | Duplicate filmmaker contact email |

Search and list operations return an empty array when no matching records exist.

## Testing

Automated integration tests use JUnit 5 and Spring MockMvc.

The test suite covers:

1. Filmmaker profile and film entry creation.
2. Retrieving records and searching by tags.
3. Case-insensitive tag matching.
4. Retrieving film entries by owner.
5. PUT replacement and PATCH partial updates.
6. Explicit null handling.
7. Duplicate email validation.
8. Invalid input handling.
9. Missing records and owners.
10. Empty search results.

Run the test suite using:

```bash
.\mvnw.cmd clean test
```

## Postman Collection

A Postman collection is included in the `postman/` directory.

Import the following file into Postman:

`postman/Film-Festival-Submission-Portal.postman_collection.json`

The collection contains requests for both modules, including CRUD operations, tag searches, owner lookups, validation scenarios, and error responses.

## Project Scope

This project implements the two persisted modules:

- FilmmakerProfile
- FilmEntry

Features such as authentication, pagination, submission deadlines, screening links, poster uploads, jury assignments, and publication are outside the scope of Lab 02.

## Submission

The project is submitted as part of Spring Boot Lab 02.

The source code, README, and Postman collection are maintained in the GitHub repository.
