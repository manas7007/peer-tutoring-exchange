# Peer Tutoring Exchange (Spring Boot Lab 02)

A REST API for a directory of tutors and the tutoring offers they list. It has two persisted modules, `TutorProfile` and `TutoringOffer`. One tutor can own many offers, and every offer belongs to an existing tutor.

Built with Java 17, Spring Boot 4.1.2 (Web MVC, Data JPA, Validation) and PostgreSQL. Tests use H2.

## Structure

Base package: `edu.sst.peertutoringexchange`

| Package | Contents |
|---|---|
| `controller` | `TutorProfileController`, `TutoringOfferController` |
| `service` | `TutorProfileService`, `TutoringOfferService`, and `Tags` (shared tag rules) |
| `repository` | `TutorProfileRepository`, `TutoringOfferRepository` |
| `entity` | `TutorProfile`, `TutoringOffer` |
| `dto` | `CreateRequest`, `ReplaceRequest`, `PatchRequest` and `Response` for each entity |

## Database setup

You need JDK 17 or newer and a running PostgreSQL server. Maven is not needed; use the included `./mvnw`.

```bash
psql -d postgres -c "CREATE ROLE peer_tutoring LOGIN PASSWORD 'choose-a-password';"
psql -d postgres -c "CREATE DATABASE peer_tutoring_exchange OWNER peer_tutoring;"
```

Hibernate creates the tables on first start (`ddl-auto=update`) and keeps the data between restarts.

| Variable | Default |
|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/peer_tutoring_exchange` |
| `DB_USERNAME` | `peer_tutoring` |
| `DB_PASSWORD` | empty; set it in your shell |
| `SERVER_PORT` | `8080` |

## Run and test

```bash
export DB_PASSWORD='choose-a-password'
./mvnw spring-boot:run
```

```bash
./mvnw verify    # automated tests; no database server needed
```

## Endpoints

| Method | Path | Success | Errors |
|---|---|---|---|
| POST | `/api/profiles` | 201 | 400, 409 |
| GET | `/api/profiles` | 200 | |
| GET | `/api/profiles/{id}` | 200 | 400, 404 |
| PUT | `/api/profiles/{id}` | 200 | 400, 404, 409 |
| PATCH | `/api/profiles/{id}` | 200 | 400, 404, 409 |
| GET | `/api/profiles/search?tag=java` | 200 | 400 |
| POST | `/api/listings` | 201 | 400, 404 (unknown owner) |
| GET | `/api/listings` | 200 | |
| GET | `/api/listings/{id}` | 200 | 400, 404 |
| PUT | `/api/listings/{id}` | 200 | 400, 404 |
| PATCH | `/api/listings/{id}` | 200 | 400, 404 |
| GET | `/api/listings/search?tag=collections` | 200 | 400 |
| GET | `/api/listings/by-owner/{ownerId}` | 200 | 400, 404 (unknown owner) |

Lists and searches with no matches return `[]`. Lists are ordered by ID.

### Examples

These assume the first tutor gets ID 1.

```bash
curl -X POST localhost:8080/api/profiles -H 'Content-Type: application/json' \
  -d '{"name":"Asha Rao","email":"asha@example.test","bio":"Teaches Java to beginners","subjectTags":["java"]}'
# 201 {"id":1,"name":"Asha Rao","email":"asha@example.test","bio":"Teaches Java to beginners","subjectTags":["java"]}

curl -X POST localhost:8080/api/listings -H 'Content-Type: application/json' \
  -d '{"title":"Java collections practice","description":"Beginner exercises on lists and maps","topicTags":["collections"],"ownerId":1}'
# 201 {"id":1,"title":"Java collections practice",...,"topicTags":["collections"],"ownerId":1}

curl 'localhost:8080/api/profiles/search?tag=JAVA'
curl 'localhost:8080/api/listings/search?tag=Collections'
curl localhost:8080/api/listings/by-owner/1

curl -X PATCH localhost:8080/api/profiles/1 -H 'Content-Type: application/json' -d '{"bio":"Java and SQL"}'
```

## DTO decisions

- **Fields.** Profiles have `name`, `email`, `bio` and `subjectTags`. Offers have `title`, `description` (topic and learner level), `topicTags` and `ownerId` (the tutor's ID). Responses add `id`. An `id` sent in a request is ignored.
- **Create and replace** need every field. A tag list may be empty but must be present. PUT can move an offer to another existing tutor.
- **Patch** changes only the supplied fields. **An explicit `null` is treated like an omitted field and changes nothing.** A blank text value gives 400. `[]` clears a tag list, and a non-empty list replaces the old one.
- **Email** is stored in lower case and is unique regardless of case. A unique constraint in the database also covers simultaneous requests.
- **Tags** are trimmed, and repeats that differ only by case are dropped. Search ignores case and matches the whole tag: `java` finds `Java`, not `JavaScript`.
- **Limits.** Name 100 characters, email 255, bio 1000, title 150, description 2000, each tag 50.
- **Errors** use `ResponseStatusException` and Spring Boot's standard error response, because a global error handler is outside this lab.

## Verification results

`./mvnw verify` on 22 December 2026 (macOS, JDK 17): **33 tests run, 0 failures.** The tests use the real controllers, services and repositories with H2 in PostgreSQL mode.

| Check | Result |
|---|---|
| Create, list, retrieve, replace, patch and search, both modules | Pass |
| Sample walkthrough from the lab (Asha Rao, Java collections practice) | Pass |
| Responses contain only DTO fields | Pass |
| Patching one field keeps the rest; explicit `null` changes nothing | Pass |
| Mixed-case tag search, whole-tag matching, no results | Pass |
| 400 invalid input, 404 missing record or owner, 409 duplicate email | Pass |
| Listing by owner: with offers, without offers, unknown owner | Pass |
| Records survive stopping and restarting the application (file-based H2) | Pass |

The application was also run against a live PostgreSQL 16.15 server on the same day:

| Check | Result |
|---|---|
| Postman collection, run with Newman | Pass: 27 requests, 41 assertions, 0 failures |
| Application stopped and restarted, then all records read again | Pass: identical responses |

## Postman

Import [`postman/PeerTutoringExchange.postman_collection.json`](postman/PeerTutoringExchange.postman_collection.json) and run the whole collection in order against the running app. Each request checks its status code, and IDs are passed along automatically. It uses a new email on each run, so it can be repeated.

It can also be run from the command line with Node.js installed:

```bash
npx newman run postman/PeerTutoringExchange.postman_collection.json
```
