# projetWildfly: Student REST API on WildFly (Docker) + Bruno

A small Java REST API for managing **students**. It runs on the **WildFly 24** application server inside **Docker**, stores its data in **MySQL** (database `DB_DWM_FTA_ISGA`), and is tested with **Bruno**.

---

## 1. What is this project?

| Piece | What it is |
|---|---|
| **Java** | The language the API is written in |
| **JAX-RS / RESTEasy** | The Java standard for writing REST APIs (`@GET`, `@POST`, `@Path`…). WildFly includes RESTEasy as its implementation |
| **WildFly 24** | The application server. It runs the `.war` file and serves it over HTTP on port 8080 |
| **Maven** | The build tool. It compiles the code and packages it as `projetWildfly.war` |
| **JPA / Hibernate** | Maps the Java class `Student` to the MySQL table `students` (Hibernate is included in WildFly) |
| **MySQL 8** | The database, running in the existing container `mysql_db`. Database: `DB_DWM_FTA_ISGA` |
| **Docker** | Runs WildFly in a container, so you don't need to install WildFly or the right Java version on your PC |
| **Bruno** | An API client (like Postman). It sends requests to the API and checks the responses |

### How a request flows

```
Bruno / browser
   │  GET http://localhost:8080/projetWildfly/api/students/1
   ▼
Docker container "wildfly-app"  (port 8080)
   ▼
WildFly → app "projetWildfly"  → /api  (RestApplication)
   ▼
StudentRest  (/students/{id})
   ▼
DaoImpl  (EJB + JPA EntityManager)
   ▼
Datasource java:jboss/datasources/StudentDS
   ▼
Docker container "mysql_db" → DB_DWM_FTA_ISGA.students
   ▼
JSON response: {"id":1,"nom":"Mehdi","prenom":"Mehdi","dateNaissance":"2004-12-23"}
```

### The code (`src/main/java/projetWdfly/`)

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

| Java field (JSON) | MySQL column |
|---|---|
| `id` | `id_student` (AUTO_INCREMENT) |
| `nom` | `last_name_student` |
| `prenom` | `first_name_student` |
| `dateNaissance` | `date_birth_student` (format `"YYYY-MM-DD"`, optional) |

Data **is kept** when WildFly restarts. Before the switch to MySQL it was an in-memory list in `DaoImpl` that was lost on every restart.

---

## 2. The APIs

Base URL: **`http://localhost:8080/projetWildfly/api`**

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

JSON body for POST / PUT:
```json
{ "nom": "Benali", "prenom": "Youssef", "dateNaissance": "2005-01-15" }
```

JSON body for POST / PUT on courses (only `titre` is required, `idProf` must exist in `professors`):
```json
{ "titre": "Flutter", "description": "Mobile apps", "heures": 30, "idProf": 1 }
```

Error responses look like this:
```json
{ "error": "Student 999 not found" }
```

---

## 3. All the steps (what was done)

### Step 1: Read the project
It was an Eclipse "Dynamic Web Project" with no build file. It targets **WildFly 24** and uses `javax.ws.rs` (Java EE 8).

> ⚠️ `javax.*` only works on **WildFly 26 or older**. WildFly 27+ uses `jakarta.*`.

### Step 2: Add `pom.xml` (Maven)
This lets the project build outside Eclipse:
- packaging `war`, output name `projetWildfly.war`
- dependency `javax:javaee-api:8.0.1` with scope `provided`, because WildFly already supplies it
- Java 11, because the WildFly 24 Docker image runs on Java 11
- `failOnMissingWebXml=false`, because the project has no `web.xml` (it uses `@ApplicationPath` instead)

### Step 3: Add the `Dockerfile` (two stages)
```dockerfile
# Stage 1: build the WAR
FROM maven:3.9-eclipse-temurin-11 AS build
...
RUN mvn -B -q package

# Stage 2: run it on WildFly
FROM jboss/wildfly:24.0.0.Final
RUN /opt/jboss/wildfly/bin/add-user.sh admin Admin#123 --silent
COPY --from=build /app/target/projetWildfly.war /opt/jboss/wildfly/standalone/deployments/
CMD ["/opt/jboss/wildfly/bin/standalone.sh", "-b", "0.0.0.0", "-bmanagement", "0.0.0.0"]
```
- Stage 1 compiles the code, so neither Maven nor Java has to be installed locally.
- Stage 2 copies the `.war` into `standalone/deployments/`, and WildFly **deploys it automatically** at startup.
- `-b 0.0.0.0` lets WildFly accept connections from outside the container.

A `.dockerignore` keeps the Eclipse files and the old `build/` folder out of the image.

### Step 4: Build the image and start the container
```bash
docker build -t projet-wildfly:1.0 .
docker run -d --name wildfly-app --network java2eenv_default -p 8080:8080 -p 9990:9990 projet-wildfly:1.0
```
- **Image:** `projet-wildfly:1.0`
- **Container:** `wildfly-app`
- Port **8080** is the application, and port **9990** is the WildFly admin console (`admin` / `Admin#123`)

Check that it deployed:
```bash
docker logs wildfly-app
# look for: WFLYSRV0010: Deployed "projetWildfly.war"
```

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

### Useful Docker commands
```bash
docker logs -f wildfly-app     # follow the logs
docker stop wildfly-app        # stop
docker start wildfly-app       # start again

# after changing the Java code:
docker build -t projet-wildfly:1.0 .
docker rm -f wildfly-app
docker run -d --name wildfly-app --network java2eenv_default -p 8080:8080 -p 9990:9990 projet-wildfly:1.0
```

---

## 6. Notes
- Data is stored in **MySQL** and kept between restarts.
- The connection settings are environment variables with defaults: `DB_HOST=mysql_db`, `DB_PORT=3306`, `DB_NAME=DB_DWM_FTA_ISGA`, `DB_USER=root`, `DB_PASSWORD=root`. Change them with `-e`, for example `docker run -e DB_NAME=student ...`.
- If you see `Communications link failure`, the WildFly container is not on the same network as MySQL. Use `--network java2eenv_default`.
- In VS Code you may see errors like *"The import javax.ws cannot be resolved"*. They come from the Eclipse `.classpath`, which points to a WildFly runtime that isn't installed. The **Maven/Docker build compiles without errors**, so you can ignore them, or open the project as a Maven project to make them go away.
