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

<<<<<<< HEAD
| File | Role |
|---|---|
| `RestApplication.java` | Turns on JAX-RS and puts every API under **`/api`** |
| `MyResource.java` | `GET /api/hello`, a simple test that the server works |
| `Student.java` | JPA **entity** mapped to the table `students` (see the mapping below) |
| `IDao.java` | Interface that lists the data operations (find, search, save, update, delete, count, hasCourses) |
| `DaoImpl.java` | `@Stateless` EJB that implements `IDao` with JPA (`EntityManager`). WildFly opens and commits a transaction for every method |
| `StudentRest.java` | The REST controller with all the `/api/students` endpoints. WildFly injects the DAO with `@Inject` |
| `Course.java`, `Professor.java` | JPA entities mapped to the tables `courses` and `professors` |
| `ICourseDao.java`, `CourseDaoImpl.java` | Data operations for the courses and their professor |
| `CourseInput.java` | The JSON body accepted by POST and PUT `/api/courses` |
| `CourseRest.java` | The REST controller for `/api/courses` |
| `resources/META-INF/persistence.xml` | JPA settings: uses the datasource `StudentDS`, with `hbm2ddl.auto=none` so the existing tables are **never changed** |
| `docker/configure-datasource.cli` | WildFly CLI script, run during `docker build`, that installs the MySQL driver and creates the datasource `StudentDS` |

### Where is the data?
In **MySQL**, in the table **`DB_DWM_FTA_ISGA.students`**. This table already existed (it is shared with another project), so the Java class is mapped onto it:
=======
The `students` table already exists in the database, so the Java class is mapped onto its columns:
>>>>>>> 8724feb816cdfacb481fe27c52cede3f647b4bef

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

<<<<<<< HEAD
| Method | URL | What it does | Responses |
|---|---|---|---|
| GET | `/hello` | Test message | 200 |
| GET | `/students` | List all students | 200 |
| GET | `/students/{id}` | Get one student | 200, **404** if not found |
| GET | `/students/search?nom=ala` | Search by last name (case-insensitive, partial match) | 200, **400** if `nom` is missing |
| GET | `/students/count` | Number of students → `{"count": 2}` | 200 |
| POST | `/students` | Create a student (the server chooses the id) | **201**, **400** if `nom`/`prenom` is missing |
| PUT | `/students/{id}` | Update a student | 200, 400, **404** |
| DELETE | `/students/{id}` | Delete a student | **204**, **404**, **409** if the student is enrolled in courses (`course_student`) |
| GET | `/courses` | List all courses with the professor name | 200 |
| GET | `/courses/{id}` | Get one course with the professor name | 200, **404** if not found |
| POST | `/courses` | Create a course | **201**, **400** if the data is invalid |
| PUT | `/courses/{id}` | Replace a course (a field you leave out becomes empty) | 200, 400, **404** |
| DELETE | `/courses/{id}` | Delete a course | **204**, **404**, **409** if students are enrolled |
=======
### Configuration
>>>>>>> 8724feb816cdfacb481fe27c52cede3f647b4bef

The datasource reads its connection settings from environment variables at container start-up:

<<<<<<< HEAD
JSON body for POST / PUT on courses (only `titre` is required, `idProf` must exist in `professors`):
```json
{ "titre": "Flutter", "description": "Mobile apps", "heures": 30, "idProf": 1 }
```

Error responses look like this:
```json
{ "error": "Student 999 not found" }
```
=======
| Variable | Purpose |
|---|---|
| `DB_HOST` | MySQL host name (the MySQL container name on the shared Docker network) |
| `DB_PORT` | MySQL port |
| `DB_NAME` | Database name |
| `DB_USER` | Database user |
| `DB_PASSWORD` | Database password |
>>>>>>> 8724feb816cdfacb481fe27c52cede3f647b4bef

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

<<<<<<< HEAD
### Step 5: Create the Bruno collection (`bruno/` folder)
- `bruno.json` holds the collection settings.
- `collection.bru` defines the `baseUrl` variable for the whole collection.
- `environments/local.bru` defines the same variable as the "local" environment.
- There is one `.bru` file per request, each with **tests**.

> 🐞 **Error we had:** `getaddrinfo ENOTFOUND {{baseurl}}`
> Bruno did not replace the variable because no environment was selected in the app.
> **Fix:** `baseUrl` is now also defined in `collection.bru`, so it works without choosing an environment.
> Variable names are case-sensitive: use `{{baseUrl}}`, not `{{baseurl}}`.

### Step 6: Add more APIs and test cases
- `IDao` / `DaoImpl`: added `searchByNom`, `update`, `count`, automatic ids (`AtomicLong`), and a thread-safe list.
- `StudentRest`: added POST, PUT, DELETE, search, and count, with proper status codes (201, 204, 400, 404) and JSON error messages.
- Rebuilt the image, restarted the container, and ran all Bruno requests.

**Result: 15 requests, 26 tests, all passing ✅**

### Step 7: Connect to MySQL (`DB_DWM_FTA_ISGA`)
1. Looked at the `mysql_db` container: user `root` / `root`, Docker network `java2eenv_default`, and an existing `students` table with 5 rows linked to `courses` through `course_student`.
2. Turned `Student` into a JPA `@Entity` mapped to the existing columns, and added `dateNaissance`.
3. Rewrote `DaoImpl` as a `@Stateless` EJB that uses an `EntityManager`.
4. Added `persistence.xml` (`hbm2ddl.auto=none`, so the schema is never touched).
5. Added `docker/configure-datasource.cli`. During `docker build` it installs the MySQL driver (`mysql-connector-j 8.0.33`) as a WildFly module and creates `java:jboss/datasources/StudentDS`.
6. DELETE now returns **409 Conflict** instead of crashing when the student still has courses, because the foreign key in `course_student` blocks the delete.
7. The container now runs on the **same Docker network** as MySQL (`--network java2eenv_default`), so WildFly reaches it at `mysql_db:3306`.
8. Updated the Bruno tests to use the real MySQL data.

---

## 4. Bruno test cases

| # | Request | Expected |
|---|---|---|
| 1 | Hello | 200 + greeting |
| 2 | Get all students | 200 + list |
| 3 | Get student by id (1) | 200 + student 1 from MySQL |
| 4 | Search students by nom (`ben`) | 200 + every result contains "ben" |
| 5 | Count students | 200 + number |
| 6 | Create student | 201 + new id (saved as `createdId`) |
| 7 | Get created student | 200 |
| 8 | Update student | 200 + new prenom |
| 9 | Delete student | 204 |
| 10 | Get deleted student | **404** |
| 11 | Get unknown student (999) | **404** |
| 12 | Create student missing field | **400** |
| 13 | Search without nom | **400** |
| 14 | Update unknown student | **404** |
| 15 | Delete unknown student | **404** |
| 16 | Get all courses | 200 + courses with professor name |
| 17 | Get course by id (1) | 200 + course 1 |
| 18 | Get unknown course (999) | **404** |
| 19 | Create course | 201 + new id (saved as `createdCourseId`) |
| 20 | Update course | 200 + new title |
| 21 | Delete course | 204 |
| 22 | Get deleted course | **404** |
| 23 | Create course missing titre | **400** |
| 24 | Create course unknown prof | **400** |

Requests 6 to 10 form a chain: **Create** saves the new id with `bru.setVar("createdId", ...)`, and the next requests use `{{createdId}}`.

> ⚠️ Requests 6 to 9 **write to the real MySQL table**. They insert a test student "Benali" and delete it again at the end. If a run stops in the middle, that row stays behind and you can remove it with DELETE.

---

## 5. How to run everything

### Requirements
- **Docker Desktop**, running
- The MySQL container **`mysql_db`** running, with the database `DB_DWM_FTA_ISGA` (it is on the Docker network `java2eenv_default`)
- **Bruno** desktop app, and/or **Node.js** for the Bruno CLI

### Start the API
```bash
docker build -t projet-wildfly:1.0 .
docker run -d --name wildfly-app --network java2eenv_default -p 8080:8080 -p 9990:9990 projet-wildfly:1.0
```
Open http://localhost:8080/projetWildfly/api/students in a browser.

### Test with the Bruno app
1. **Open Collection**, then select the `bruno` folder.
2. (Optional) Select the **local** environment at the top right.
3. Click a request and press **Ctrl+Enter**, or right-click the collection and choose **Run** to run all of them.

### Test with the Bruno CLI
```bash
cd bruno
npx @usebruno/cli run --env local
```
=======
Then open `http://localhost:8080/projetWildfly/api/students`.
>>>>>>> 8724feb816cdfacb481fe27c52cede3f647b4bef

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
