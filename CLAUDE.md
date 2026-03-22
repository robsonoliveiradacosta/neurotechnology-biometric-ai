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

This script installs 8 Neurotec JARs from `/home/robson/neurotec_biometric/sdk/Bin/Java/` into the local Maven repository. The native libraries are expected at `/home/robson/neurotec_biometric/sdk/Lib/Linux_x86_64`.

## Architecture

**Framework**: Quarkus 3.32.4 with Java 21

**Package layout** (`com.example.biometric`):
- `main/` — `@QuarkusMain` entry point; obtains Neurotec licenses before the app starts serving requests
- `resource/` — JAX-RS REST controllers
- `service/` — Business logic; each service method owns its own `NBiometricClient` and `NSubject` lifecycle (try-with-resources)
- `dto/request/` and `dto/response/` — Java records with Jakarta Validation

**Endpoints** (`/v1/faces`):
- `POST /enroll` — Enrolls a face image; returns `EnrollResponse(message)` with HTTP 201
- `POST /identify` — Identifies a face against enrolled subjects; returns `List<IdentifyResponse(id, score)>` with HTTP 201

**Request flow** (same pattern for both endpoints):
1. `FaceResource` receives `multipart/form-data` → `ImageRequest` (field `image`, type `FileUpload`)
2. Delegates to `FaceService`, which reads `uploadedFile().toString()` for the on-disk temp path
3. Opens a `NClusterBiometricConnection` to `192.168.0.46:25452` (admin port `24932`)
4. Creates `NBiometricClient` → `NSubject` → `NFace`, submits a task (`ENROLL` or `IDENTIFY`)
5. Checks `task.getStatus()` against `NBiometricStatus.OK`; enroll assigns a UUID subject ID, identify returns matched IDs with scores

**License initialization** (`Main.java`):
- Sets `jna.library.path` to the Neurotec native libs directory
- Enables trial mode via `NLicenseManager.setTrialMode(true)`
- Obtains three licenses sequentially — `"FaceExtractor"`, `"FaceFastExtractor"`, `"FaceClient"` — via `NLicense.obtain("/local", 5000, license)`; exits with code -1 if any fails

**Neurotec resource management**: `NBiometricClient` and `NSubject` implement `AutoCloseable` (use try-with-resources); `NFace`, `NClusterBiometricConnection`, and `NBiometricTask` require explicit `dispose()` in `finally` blocks.
