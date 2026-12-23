# Peer Tutoring Exchange (Spring Boot Lab 03)

A REST API for a directory of tutors and the tutoring offers they list. It has two persisted modules, `TutorProfile` and `TutoringOffer`. One tutor can own many offers, and every offer belongs to an existing tutor.

Lab 03 adds request validation, pagination and central error handling to the Lab 02 application. All routes and method names are unchanged. The five collection routes now return a page object instead of a plain array.

Built with Java 17, Spring Boot 4.1.2 (Web MVC, Data JPA, Validation) and PostgreSQL. Tests use H2.

## Structure

Base package: `edu.sst.peertutoringexchange`

| Package | Contents |
|---|---|
| `controller` | `TutorProfileController`, `TutoringOfferController` |
| `service` | `TutorProfileService`, `TutoringOfferService`, and `Inputs` (rules shared by both) |
| `repository` | `TutorProfileRepository`, `TutoringOfferRepository` |
| `entity` | `TutorProfile`, `TutoringOffer` |
| `dto` | `CreateRequest`, `ReplaceRequest`, `PatchRequest`, `Response` and `PageResponse` for each entity, and `ErrorResponse` |
| `exception` | Four custom exceptions and `GlobalExceptionHandler` |

## Database setup

You need JDK 17 or newer and a running PostgreSQL server. Maven is not needed; use the included `./mvnw`.

```bash
psql -d postgres -c "CREATE ROLE peer_tutoring LOGIN PASSWORD 'choose-a-password';"
psql -d postgres -c "CREATE DATABASE peer_tutoring_exchange OWNER peer_tutoring;"
```

Hibernate creates the tables on first start (`ddl-auto=update`) and keeps the data between restarts. A Lab 02 database works without changes.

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
| GET | `/api/profiles?page=0&size=10` | 200 | 400 |
| GET | `/api/profiles/{id}` | 200 | 400, 404 |
| PUT | `/api/profiles/{id}` | 200 | 400, 404, 409 |
| PATCH | `/api/profiles/{id}` | 200 | 400, 404, 409 |
| GET | `/api/profiles/search?tag=java&page=0&size=10` | 200 | 400 |
| POST | `/api/listings` | 201 | 400, 404 (unknown owner) |
| GET | `/api/listings?page=0&size=10` | 200 | 400 |
| GET | `/api/listings/{id}` | 200 | 400, 404 |
| PUT | `/api/listings/{id}` | 200 | 400, 404 |
| PATCH | `/api/listings/{id}` | 200 | 400, 404 |
| GET | `/api/listings/search?tag=collections&page=0&size=10` | 200 | 400 |
| GET | `/api/listings/by-owner/{ownerId}?page=0&size=10` | 200 | 400, 404 (unknown owner) |

IDs must be positive integers. `tag` is required on search routes and must have 1 to 40 characters after trimming.

### Pagination

`page` starts at 0 (default 0). `size` is 1 to 100 (default 10). Results are ordered by ID, and filtering and paging happen in the database.

```json
{ "content": [ ... ], "page": 0, "size": 10, "totalElements": 12, "totalPages": 2, "first": true, "last": false }
```

A page past the end returns 200 with empty `content` and the real totals. With no matches, `totalPages` is 0 and `first` and `last` are both true.

### Errors

Every error has the same JSON shape. `errors` maps field or parameter names to messages, and is `{}` when the problem is not about a field.

```json
{ "status": 400, "message": "Validation failed", "path": "/api/profiles/0",
  "errors": { "id": "must be greater than 0", "subjectTags[0]": "must not be blank" } }
```

| Status | When |
|---|---|
| 400 | Invalid field, ID, tag, page or size; malformed JSON; wrong type; missing parameter |
| 404 | Unknown tutor, offer, owner or URL |
| 405, 406, 415 | Unsupported method, response format or request format |
| 409 | Email already used by another tutor |
| 500 | Unexpected error. The client sees only `Internal server error`; the cause is logged |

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

## Validation rules

Text is trimmed before its length is checked.

| Field | Rule |
|---|---|
| `name`, `title` | Required, 2 to 100 characters |
| `email` | Required, valid format, at most 254 characters |
| `bio`, `description` | Required, 5 to 1000 characters |
| `subjectTags`, `topicTags` | Required array of 0 to 10 tags, each 1 to 40 characters |
| `ownerId` | Required, positive integer |

## DTO decisions

- **Create and replace** need every field and follow the same rules. PUT can move an offer to another existing tutor. An `id` sent in a request is ignored.
- **Patch** changes only the supplied fields, and `{}` is a valid request that changes nothing. **An explicit `null` gives 400**; in Lab 02 it was ignored. `[]` clears a tag list.
- **Patch DTOs are classes with `Optional` fields**, while the others are records. Jackson calls a setter only for fields that are present, so an omitted field stays `null` and an explicit JSON `null` becomes an empty `Optional`, which fails validation.
- **Email** is stored in lower case and is unique regardless of case. The database constraint also covers simultaneous requests, which get 409.
- **Tags** that differ only by case are stored once. Search ignores case and matches the whole tag: `java` finds `Java`, not `JavaScript`.
- **`InvalidRequestException`** covers values that pass the annotations but cannot be used, such as text with a NUL character, which PostgreSQL cannot store.
- On PUT and PATCH, Spring validates the ID and the body together, so body errors reach `handleParameterValidation`. On POST they reach `handleBodyValidation`. The response is the same.

## Verification results

`./mvnw verify` on 23 December 2026 (macOS, JDK 17): **58 tests run, 0 failures.** The API tests use the real controllers, services and repositories with H2 in PostgreSQL mode.

| Check | Result |
|---|---|
| Valid Lab 02 requests, both modules | Pass |
| Every field rule on POST, PUT and PATCH, with stored data unchanged afterwards | Pass |
| Invalid IDs, tags, `page` and `size` | Pass |
| All five paginated routes: order, totals, first and last page, out of range, no matches | Pass |
| Missing records and owners, duplicate email, malformed requests | Pass |
| 405, 406, 415 and unknown URL keep their status | Pass |
| `catchAll` with a simulated exception: safe 500 without details | Pass |
| Records survive stopping and restarting the application (file-based H2) | Pass |

Live run against PostgreSQL 16.15 on the same day, starting from the Lab 02 database:

| Check | Result |
|---|---|
| Postman collection, run twice with Newman | Pass: 48 requests, 77 assertions, 0 failures each time |
| Eight simultaneous creates with one email | Pass: one 201, seven 409 |
| Application restarted, then records read again | Pass: identical responses |

## Postman

Import [`postman/PeerTutoringExchange.postman_collection.json`](postman/PeerTutoringExchange.postman_collection.json) and run the whole collection in order against the running app. Each request checks its status code, and IDs are passed along automatically. It uses a new email on each run, so it can be repeated.

It can also be run from the command line with Node.js installed:

```bash
npx newman run postman/PeerTutoringExchange.postman_collection.json
```
