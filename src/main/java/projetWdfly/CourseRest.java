package projetWdfly;

import java.net.URI;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import javax.enterprise.context.RequestScoped;
import javax.inject.Inject;
import javax.ws.rs.Consumes;
import javax.ws.rs.DELETE;
import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.PUT;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;

@Path("/courses")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RequestScoped
public class CourseRest {

    private static final int MAX_LENGTH = 255; // VARCHAR(255) in MySQL

    @Inject
    private ICourseDao dao;

    // GET /api/courses
    @GET
    public List<Course> getAllCourses() {
        return dao.findAll();
    }

    // GET /api/courses/{id}  -> 200 or 404
    @GET
    @Path("/{id: \\d+}")
    public Response getCourse(@PathParam("id") Long id) {
        Course c = dao.findById(id);
        return c == null ? notFound(id) : Response.ok(c).build();
    }

    // POST /api/courses  -> 201 or 400
    @POST
    public Response create(CourseInput input) {
        String problem = validate(input);
        if (problem != null) {
            return error(Response.Status.BAD_REQUEST, problem);
        }
        Course created = dao.save(input);
        return Response.created(URI.create("courses/" + created.getId())).entity(created).build();
    }

    // PUT /api/courses/{id}  -> 200, 400 or 404 (replaces every field)
    @PUT
    @Path("/{id: \\d+}")
    public Response update(@PathParam("id") Long id, CourseInput input) {
        String problem = validate(input);
        if (problem != null) {
            return error(Response.Status.BAD_REQUEST, problem);
        }
        Course updated = dao.update(id, input);
        return updated == null ? notFound(id) : Response.ok(updated).build();
    }

    // DELETE /api/courses/{id}  -> 204, 404 or 409 (students still enrolled)
    @DELETE
    @Path("/{id: \\d+}")
    public Response delete(@PathParam("id") Long id) {
        if (dao.hasStudents(id)) {
            return error(Response.Status.CONFLICT,
                    "Course " + id + " has enrolled students (course_student) and cannot be deleted");
        }
        return dao.delete(id) ? Response.noContent().build() : notFound(id);
    }

    // GET /api/courses/enrollments  -> every (course, student) pair of course_student
    @GET
    @Path("/enrollments")
    public List<Map<String, Long>> getEnrollments() {
        return dao.findEnrollments();
    }

    // PUT /api/courses/{id}/students/{idStudent}  -> 204 or 404 (enrolls the student)
    @PUT
    @Path("/{id: \\d+}/students/{idStudent: \\d+}")
    public Response enroll(@PathParam("id") Long id, @PathParam("idStudent") Long idStudent) {
        if (dao.findById(id) == null) {
            return notFound(id);
        }
        if (!dao.studentExists(idStudent)) {
            return error(Response.Status.NOT_FOUND, "Student " + idStudent + " not found");
        }
        dao.enroll(id, idStudent);
        return Response.noContent().build();
    }

    // DELETE /api/courses/{id}/students/{idStudent}  -> 204 or 404 (removes the student from the course)
    @DELETE
    @Path("/{id: \\d+}/students/{idStudent: \\d+}")
    public Response unenroll(@PathParam("id") Long id, @PathParam("idStudent") Long idStudent) {
        return dao.unenroll(id, idStudent)
                ? Response.noContent().build()
                : error(Response.Status.NOT_FOUND,
                        "Student " + idStudent + " is not enrolled in course " + id);
    }

    /** Returns the error message, or null if the input is valid. */
    private String validate(CourseInput input) {
        if (input == null || input.titre == null || input.titre.isBlank()) {
            return "Field 'titre' is required";
        }
        if (input.titre.length() > MAX_LENGTH
                || (input.description != null && input.description.length() > MAX_LENGTH)) {
            return "Fields 'titre' and 'description' are limited to " + MAX_LENGTH + " characters";
        }
        if (input.heures != null && input.heures < 0) {
            return "Field 'heures' cannot be negative";
        }
        if (input.idProf != null && !dao.professorExists(input.idProf)) {
            return "Professor " + input.idProf + " not found";
        }
        return null;
    }

    private static Response notFound(Long id) {
        return error(Response.Status.NOT_FOUND, "Course " + id + " not found");
    }

    private static Response error(Response.Status status, String message) {
        return Response.status(status).entity(Collections.singletonMap("error", message)).build();
    }
}
