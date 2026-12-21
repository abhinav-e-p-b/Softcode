# SoftCode

SoftCode analyses Java Spring Boot projects against architecture rules — so teams can
catch layering, dependency and structure violations before they reach production.

## Repository layout

| Folder | Purpose | Owner |
| --- | --- | --- |
| `backend/` | Spring Boot service: REST API and the analysis engine. | Backend team |
| `frontend/` | React + Vite web UI (coming soon). | Frontend team |
| `analyzer/` | Static-analysis rules and checks for Spring Boot projects. | Analyzer team |
| `docs/` | Design notes, rule catalogue and onboarding docs. | Everyone |

## Prerequisites

- **JDK 21** (any distribution: Temurin, Oracle, OpenJDK …)
- **Git**
- No Maven install needed — the Maven Wrapper (`mvnw`) downloads Maven for you on first run.

Windows users: install a JDK and make sure `JAVA_HOME` points to it and `%JAVA_HOME%\bin`
is on `PATH`. Linux/macOS users: `sudo apt install openjdk-21-jdk` (or use your package
manager / SDKMAN) and export `JAVA_HOME` if your `java -version` is not 21.

## Run the backend

### Windows (PowerShell / CMD)

```powershell
cd backend
.\mvnw.cmd test          # run the tests
.\mvnw.cmd spring-boot:run   # start the app
```

Then, in another terminal:

```powershell
curl http://localhost:8080/api/health
```

Expected response: `{"status":"ok"}`

### Linux / macOS

```bash
cd backend
./mvnw test              # run the tests
./mvnw spring-boot:run   # start the app
```

Then, in another terminal:

```bash
curl http://localhost:8080/api/health
```

Expected response: `{"status":"ok"}`

## Notes

- The backend targets **Spring Boot 4.2.1** (latest stable) and **Java 21**.
- First `./mvnw` run downloads the Maven distribution and dependencies, so it needs
  internet access; later runs are cached locally.
- No database or security dependencies are wired up yet — that comes next.
