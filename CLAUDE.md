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
- `service/` — Business logic; each service method owns its own `NBiometricClient` and `NSubject` lifecycle (try-with-resources)
- `dto/request/` and `dto/response/` — Java records with Jakarta Validation

**Endpoints** (`/v1/faces`):
- `POST /enroll` — Enrolls one or more face images (`EnrollRequest` with `List<FileUpload> images`); returns `EnrollResponse(message)` with HTTP 201
- `POST /identify` — Identifies a face against enrolled subjects (`ImageRequest` with `FileUpload image`); returns `List<IdentifyResponse(id, score)>` with HTTP 200

**Request flow** (same pattern for both endpoints):
1. `FaceResource` receives `multipart/form-data`; parameter annotated with `@Valid` to trigger Jakarta Validation
2. Delegates to `FaceService`, which reads `uploadedFile().toString()` for the on-disk temp path
3. Opens a `NClusterBiometricConnection` to the configured cluster host/port
4. Creates `NBiometricClient` → `NSubject` → `NFace`(s), submits a task (`ENROLL` or `IDENTIFY`)
5. Checks `task.getStatus()` against `NBiometricStatus.OK`; enroll assigns a UUID subject ID, identify returns matched IDs with scores

**Configuration** (`application.properties`):
- `biometric.cluster.host` / `biometric.cluster.port` / `biometric.cluster.admin-port` — injected via `@ConfigProperty` in `FaceService`
- `biometric.license.enabled` (default `true`) — set to `false` in tests to skip native SDK license acquisition at startup

**License initialization** (`Main.java`):
- Guarded by `biometric.license.enabled`; when enabled, sets `jna.library.path`, enables trial mode, and obtains `"FaceExtractor"`, `"FaceFastExtractor"`, `"FaceClient"` licenses via `NLicense.obtain("/local", 5000, license)`; exits with code -1 if any fails

**Neurotec resource management**: `NBiometricClient` and `NSubject` implement `AutoCloseable` (use try-with-resources); `NFace`, `NClusterBiometricConnection`, and `NBiometricTask` require explicit `dispose()` in `finally` blocks.

## Tests

Tests run without the Neurotec SDK or cluster — `FaceService` is replaced with a CDI mock (`@InjectMock`) at the `FaceResource` injection point.

**Test dependencies**: `quarkus-junit-mockito` (provides `@InjectMock`), `rest-assured` (HTTP DSL).

**Test profile** (`src/test/resources/application.properties`): sets `biometric.license.enabled=false` and placeholder cluster values.

**Test classes**:
- `FaceResourceEnrollTest` / `FaceResourceIdentifyTest` — HTTP contract, validation, error propagation
- `FaceResourceRoutingTest` — wrong verb (405), unknown path (404), wrong content-type (415)
- `EnrollResponseSerializationTest` / `IdentifyResponseSerializationTest` — Jackson JSON shape (pure JUnit, no `@QuarkusTest`)

To send multipart in tests without real files: `given().multiPart("images", "face.jpg", new byte[]{0x00}, "application/octet-stream")`.
