# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Build & Run Commands

```bash
# Development mode (live reload)
./mvnw quarkus:dev

# Build
./mvnw package

# Run tests
./mvnw test

# Run a single test class
./mvnw test -Dtest=MyTestClass

# Run integration tests
./mvnw verify

# Build native executable (requires GraalVM)
./mvnw package -Dnative

# Build native using Docker (no local GraalVM needed)
./mvnw package -Dnative -Dquarkus.native.container-build=true
```

## Prerequisites

The Neurotec SDK JARs are not in any public Maven repository. They must be installed locally before building:

```bash
./mvn-install.sh
```

This script installs the Neurotec JARs from `/home/robson/neurotec_biometric/sdk/Bin/Java/` into the local Maven repository. The native libraries are expected at `/home/robson/neurotec_biometric/sdk/Lib/Linux_x86_64`.

## Architecture

**Framework**: Quarkus 3.32.4 with Java 21

**Package layout** (`com.example.biometric`):
- `main/` — `@QuarkusMain` entry point; obtains Neurotec licenses before the app starts serving requests
- `resource/` — JAX-RS REST controllers
- `service/` — Business logic (see Service Layer below)
- `entity/` — JPA entities (`FaceEntity`, `PhotoEntity`)
- `repository/` — Panache repositories (`FaceRepository`, `PhotoRepository`)
- `dto/request/` and `dto/response/` — Java records with Jakarta Validation; `MatchLevel` enum maps Neurotec integer scores to human-readable bands (WEAK 48–99, FAIR 100–199, GOOD 200–499, STRONG 500+)

**Endpoints** (`/v1/faces`):
- `POST /enroll` — Enrolls one or more face images (`EnrollRequest` with `List<FileUpload> images`); returns `EnrollResponse(uuid, message)` with HTTP 201
- `POST /identify` — Identifies a face against enrolled subjects (`ImageRequest` with `FileUpload image`); returns `List<IdentifyResponse(id, score, matchLevel, photos)>` with HTTP 200 — `matchLevel` is a `MatchLevel` enum derived from the score; `photos` is a list of MinIO URLs for the matched subject's stored images

**Request flow** (enroll):
1. `FaceResource` receives `multipart/form-data`; `@Valid` triggers Jakarta Validation
2. `FaceService` opens a `NClusterBiometricConnection`, creates `NBiometricClient` → `NSubject` → `NFace`(s), runs `ENROLL` task
3. On `NBiometricStatus.OK`, extracts the biometric template and delegates to `FacePersistenceService.persist()`
4. `FacePersistenceService` writes a `FaceEntity` (UUID + template) to PostgreSQL, then for each image writes a `PhotoEntity` and uploads bytes to MinIO. All DB writes and MinIO uploads are coordinated: if any upload fails, already-uploaded objects are deleted and the transaction rolls back.

**Request flow** (identify):
1. Same Neurotec setup; runs `IDENTIFY` task
2. For each `NMatchingResult`, calls `FacePersistenceService.findPhotoUrls()` to retrieve stored image URLs from PostgreSQL
3. Returns `IdentifyResponse(id, score, photos)`

**Service layer**:
- `FaceService` — Neurotec SDK orchestration; each method owns its own `NBiometricClient`/`NSubject` lifecycle (try-with-resources)
- `FacePersistenceService` — `@Transactional`; persists `FaceEntity` + `PhotoEntity` rows and delegates uploads to `StorageService`; on failure, calls `storageService.deleteQuietly()` before re-throwing so the DB transaction rolls back cleanly
- `StorageService` — MinIO client; `@PostConstruct` creates the bucket if absent and sets a public read policy; `buildKey()` produces date-partitioned paths (`YYYY/MM/DD/<uuid>.<ext>`)

**Persistence**:
- PostgreSQL via Hibernate ORM + Flyway (`quarkus.hibernate-orm.schema-management.strategy=validate`; Flyway migrates at startup)
- Schema: `faces(uuid PK, template bytea)` ← `photos(id PK, face_uuid FK, hash, bucket, content_type, size)`
- `hash` in `PhotoEntity` is the MinIO object key (date-partitioned path), not a content hash

**Configuration** (`application.properties`):
- `biometric.cluster.host` / `.port` / `.admin-port` — Neurotec cluster coordinates
- `biometric.matching.threshold` (default `48`) — minimum Neurotec score for a result to be returned; scores below this are filtered out (`MatchLevel.BELOW_THRESHOLD` is 0–47)
- `biometric.license.enabled` (default `true`) — set to `false` in tests to skip native SDK license acquisition
- `quarkus.datasource.*` — PostgreSQL connection (default: `localhost:5432/biometric`, user/pass `biometric`)
- `minio.endpoint` / `.access-key` / `.secret-key` / `.bucket` — MinIO connection (default: `http://localhost:9000`, bucket `faces`)

**License initialization** (`Main.java`):
- Guarded by `biometric.license.enabled`; when enabled, sets `jna.library.path`, enables trial mode, and obtains `"FaceExtractor"`, `"FaceFastExtractor"`, `"FaceClient"` licenses via `NLicense.obtain("/local", 5000, license)`; exits with code -1 if any fails

**Neurotec resource management**: `NBiometricClient` and `NSubject` implement `AutoCloseable` (use try-with-resources); `NFace`, `NClusterBiometricConnection`, and `NBiometricTask` require explicit `dispose()` in `finally` blocks.

## Tests

**Unit tests** (`./mvnw test`) — run without the Neurotec SDK or cluster; `FaceService` is replaced with a CDI mock (`@InjectMock`). Test classes: `FaceResourceEnrollTest`, `FaceResourceIdentifyTest`, `FaceResourceRoutingTest`, `EnrollResponseSerializationTest`, `IdentifyResponseSerializationTest`.

**Integration tests** (`./mvnw verify`) — use Testcontainers to spin up real PostgreSQL and MinIO instances via `QuarkusTestResourceLifecycleManager` implementations:
- `MinioTestResource` — starts `minio/minio:RELEASE.2025-09-07T16-13-09Z`, overrides `minio.*` config
- `PostgresTestResource` — starts `postgres:18.3-alpine3.23`, overrides `quarkus.datasource.*`, activates datasource/Hibernate/Flyway (disabled by default in the test profile)

Integration test classes: `StorageServiceIT`, `FacePersistenceServiceIT`, `FacePersistenceRollbackIT`.

**Test profile** (`src/test/resources/application.properties`): sets `biometric.license.enabled=false`, disables the datasource/Hibernate/Flyway (integration tests re-enable them via `PostgresTestResource`), and sets placeholder cluster values.

To send multipart in tests without real files: `given().multiPart("images", "face.jpg", new byte[]{0x00}, "application/octet-stream")`.
