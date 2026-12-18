# Student REST API on WildFly

A Java EE 8 REST API for managing students. It runs on the WildFly 24 application server inside Docker, stores its data in an existing MySQL table through JPA/Hibernate, and comes with a Bruno collection that tests every endpoint.

## Features

- CRUD endpoints for students under `/api/students`
- Case-insensitive, partial search by last name (`nom`)
- Student count endpoint
- Input validation with meaningful status codes (201, 204, 400, 404, 409) and JSON error messages
- Delete protection: returns **409 Conflict** when the student is still enrolled in courses (`course_student` table)
- JPA entity mapped onto an existing `students` table; the schema is never created or altered (`hbm2ddl.auto=none`)
- Two-stage Docker build that compiles the WAR, installs the MySQL JDBC driver as a WildFly module and creates the `StudentDS` datasource
- Database connection configured through environment variables
- Bruno collection with 15 requests and automated tests

## Tech Stack

| Piece | Role |
|---|---|
| Java 11 | Language of the API (the WildFly 24 image runs on Java 11) |
| JAX-RS / RESTEasy | REST endpoints (`@GET`, `@POST`, `@Path`, ...); RESTEasy is bundled with WildFly |
| EJB + CDI | `@Stateless` DAO with container-managed transactions, injected with `@Inject` |
| JPA / Hibernate | Maps the `Student` class to the MySQL `students` table (Hibernate is bundled with WildFly) |
| WildFly 24.0.0.Final | Application server that deploys the WAR and serves it on port 8080 |
| Maven | Builds `projetWildfly.war` (dependency `javax:javaee-api:8.0.1`, scope `provided`) |
| MySQL 8 | Database, reached through the `java:jboss/datasources/StudentDS` datasource (`mysql-connector-j` 8.0.33) |
| Docker | Builds and runs the application without installing Maven, Java or WildFly locally |
| Bruno | API client used to test the endpoints |

Note: the code uses `javax.*` packages (Java EE 8), which require WildFly 26 or older. WildFly 27+ uses `jakarta.*`.

## Project Structure

```
projetWildfly/
├── Dockerfile                       # Stage 1: Maven build, Stage 2: WildFly 24 runtime
├── docker/
│   └── configure-datasource.cli     # WildFly CLI script: MySQL driver module + StudentDS datasource
├── pom.xml                          # WAR packaging, Java 11, failOnMissingWebXml=false
├── src/main/java/projetWdfly/
│   ├── RestApplication.java         # Activates JAX-RS under /api
│   ├── MyResource.java              # GET /api/hello
│   ├── Student.java                 # JPA entity mapped to the students table
│   ├── IDao.java                    # Data access interface
│   ├── DaoImpl.java                 # @Stateless EJB using the JPA EntityManager
│   └── StudentRest.java             # /api/students endpoints
├── src/main/resources/META-INF/
│   └── persistence.xml              # Persistence unit studentPU using StudentDS
└── bruno/                           # Bruno collection, local environment and tests
```

### Request flow

```
Bruno / browser
   │  GET http://localhost:8080/projetWildfly/api/students/1
   ▼
WildFly container (port 8080)
   ▼
RestApplication (/api) → StudentRest (/students/{id})
   ▼
DaoImpl (EJB + JPA EntityManager)
   ▼
Datasource java:jboss/datasources/StudentDS
   ▼
MySQL → students table
```

### Data mapping

The `students` table already exists in the database, so the Java class is mapped onto its columns:

| Java field (JSON) | MySQL column |
|---|---|
| `id` | `id_student` (AUTO_INCREMENT) |
| `nom` | `last_name_student` |
| `prenom` | `first_name_student` |
| `dateNaissance` | `date_birth_student` (format `"YYYY-MM-DD"`, optional) |

Data is persisted in MySQL and survives WildFly restarts.

## Getting Started

### Prerequisites

- Docker (Docker Desktop running)
- A running MySQL 8 container with the target database and its `students` and `course_student` tables, reachable on a Docker network
- Bruno desktop app and/or Node.js (for the Bruno CLI)

### Configuration

The datasource reads its connection settings from environment variables at container start-up:

| Variable | Purpose |
|---|---|
| `DB_HOST` | MySQL host name (the MySQL container name on the shared Docker network) |
| `DB_PORT` | MySQL port |
| `DB_NAME` | Database name |
| `DB_USER` | Database user |
| `DB_PASSWORD` | Database password |

Default values are defined in the `Dockerfile`. Override them with `-e` when starting the container and set your own database credentials. The Dockerfile also creates an administrator account for the WildFly management console; change it before using the image outside a local environment.

### Build and run

```bash
docker build -t projet-wildfly:1.0 .
docker run -d --name wildfly-app --network <mysql-docker-network> \
  -e DB_USER=<user> -e DB_PASSWORD=<password> \
  -p 8080:8080 -p 9990:9990 projet-wildfly:1.0
```

- Port **8080** serves the application, port **9990** the WildFly management console.
- The container must be on the **same Docker network** as MySQL so that WildFly can reach it by container name.

Check that the application is deployed:

```bash
docker logs wildfly-app
# look for: WFLYSRV0010: Deployed "projetWildfly.war"
```

Then open `http://localhost:8080/projetWildfly/api/students`.

### Useful Docker commands

```bash
docker logs -f wildfly-app     # follow the logs
docker stop wildfly-app        # stop
docker start wildfly-app       # start again

# after changing the Java code:
docker build -t projet-wildfly:1.0 .
docker rm -f wildfly-app
docker run -d --name wildfly-app --network <mysql-docker-network> -p 8080:8080 -p 9990:9990 projet-wildfly:1.0
```

## Usage

Base URL: `http://localhost:8080/projetWildfly/api`

| Method | URL | Description | Responses |
|---|---|---|---|
| GET | `/hello` | Test message | 200 |
| GET | `/students` | List all students | 200 |
| GET | `/students/{id}` | Get one student | 200, 404 if not found |
| GET | `/students/search?nom=ala` | Search by last name (case-insensitive, partial match) | 200, 400 if `nom` is missing |
| GET | `/students/count` | Number of students, e.g. `{"count": 2}` | 200 |
| POST | `/students` | Create a student (the database assigns the id) | 201, 400 if `nom` or `prenom` is missing |
| PUT | `/students/{id}` | Update a student | 200, 400, 404 |
| DELETE | `/students/{id}` | Delete a student | 204, 404, 409 if the student is enrolled in courses |

JSON body for POST / PUT:

```json
{ "nom": "Benali", "prenom": "Youssef", "dateNaissance": "2005-01-15" }
```

Error responses:

```json
{ "error": "Student 999 not found" }
```

## Testing with Bruno

The `bruno/` folder contains the collection:

- `bruno.json`: collection settings
- `collection.bru`: defines the `baseUrl` variable for the whole collection, so requests work even without selecting an environment
- `environments/local.bru`: the same variable as a "local" environment
- one `.bru` file per request, each with tests

| # | Request | Expected |
|---|---|---|
| 1 | Hello | 200 + greeting |
| 2 | Get all students | 200 + list |
| 3 | Get student by id (1) | 200 + student 1 |
| 4 | Search students by nom (`ben`) | 200 + every result contains "ben" |
| 5 | Count students | 200 + number |
| 6 | Create student | 201 + new id (saved as `createdId`) |
| 7 | Get created student | 200 |
| 8 | Update student | 200 + new prenom |
| 9 | Delete student | 204 |
| 10 | Get deleted student | 404 |
| 11 | Get unknown student (999) | 404 |
| 12 | Create student missing field | 400 |
| 13 | Search without nom | 400 |
| 14 | Update unknown student | 404 |
| 15 | Delete unknown student | 404 |

Requests 6 to 10 form a chain: **Create** stores the new id with `bru.setVar("createdId", ...)`, and the following requests use `{{createdId}}`.

Requests 6 to 9 **write to the real MySQL table**: they insert a test student and delete it at the end. If a run stops in the middle, the row stays behind and can be removed with a DELETE request.

### Run with the Bruno app

1. Choose **Open Collection** and select the `bruno` folder.
2. Optionally select the **local** environment.
3. Open a request and press **Ctrl+Enter**, or right-click the collection and choose **Run** to run them all.

### Run with the Bruno CLI

```bash
cd bruno
npx @usebruno/cli run --env local
```

Variable names are case-sensitive: use `{{baseUrl}}`, not `{{baseurl}}`.

## Troubleshooting

- **`Communications link failure`**: the WildFly container is not on the same Docker network as MySQL. Start it with `--network <mysql-docker-network>`.
- **`getaddrinfo ENOTFOUND {{baseurl}}` in Bruno**: the variable name is misspelled; use `{{baseUrl}}`.
- **"The import javax.ws cannot be resolved" in VS Code**: these errors come from the Eclipse `.classpath`, which points to a WildFly runtime that is not installed locally. The Maven/Docker build compiles without errors; open the folder as a Maven project to make them disappear.
