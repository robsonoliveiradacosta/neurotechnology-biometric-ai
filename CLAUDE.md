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
- `main/` — `@QuarkusMain` entry point; obtains the Neurotec license before the app starts serving requests
- `resource/` — JAX-RS REST controllers
- `service/` — Business logic; each service method owns its own `NBiometricClient` lifecycle (try-with-resources)
- `dto/request/` and `dto/response/` — Java records with Jakarta Validation
- `lifecycle/` — Unused `AppLifecycleBean` (kept for reference, currently commented out)

**Request flow for `POST /v1/faces/enroll`**:
1. `FaceResource` receives `multipart/form-data` → `ImageRequest` (field `image`, type `FileUpload`)
2. Delegates to `FaceService.enroll()`, which reads `uploadedFile().toString()` for the on-disk temp path
3. Creates `NBiometricClient` → `NSubject` → `NFace`, calls `createTemplate()`
4. Returns `EnrollResponse(message, templateSize)` with HTTP 201

**License initialization** (`Main.java`):
- Sets `jna.library.path` to the Neurotec native libs directory
- Enables trial mode via `NLicenseManager.setTrialMode(true)`
- Obtains `"FaceExtractor"` license via `NLicense.obtain("/local", 5000, license)` before `Quarkus.waitForExit()`

**Neurotec resource management**: All `NBiometricClient`, `NSubject`, `NFace`, and buffer objects must be disposed. `NBiometricClient` implements `AutoCloseable` (use try-with-resources); `NSubject` and `NFace` require explicit `dispose()` in `finally` blocks.
