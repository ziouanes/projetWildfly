package projetWdfly;


import java.net.URI;
import java.util.Collections;
import java.util.List;
import javax.enterprise.context.RequestScoped;
import javax.inject.Inject;
import javax.ws.rs.*;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;

@Path("/students")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RequestScoped
public class StudentRest {

    @Inject
    private IDao dao; // WildFly injects the DaoImpl EJB (MySQL)

    // GET /api/students
    @GET
    public List<Student> getAllStudents() {
        return dao.findAll();
    }

    // GET /api/students/{id}  -> 200 or 404
    @GET
    @Path("/{id: \\d+}")
    public Response getStudent(@PathParam("id") Long id) {
        Student s = dao.findById(id);
        if (s == null) {
            return notFound(id);
        }
        return Response.ok(s).build();
    }

    // GET /api/students/search?nom=ala  -> 200 or 400
    @GET
    @Path("/search")
    public Response search(@QueryParam("nom") String nom) {
        if (nom == null || nom.isBlank()) {
            return error(Response.Status.BAD_REQUEST, "Query parameter 'nom' is required");
        }
        return Response.ok(dao.searchByNom(nom)).build();
    }

    // GET /api/students/count
    @GET
    @Path("/count")
    public Response count() {
        return Response.ok(Collections.singletonMap("count", dao.count())).build();
    }

    // POST /api/students  -> 201 or 400
    @POST
    public Response create(Student student) {
        if (!isValid(student)) {
            return error(Response.Status.BAD_REQUEST, "Fields 'nom' and 'prenom' are required");
        }
        Student created = dao.save(student);
        return Response.created(URI.create("students/" + created.getId())).entity(created).build();
    }

    // PUT /api/students/{id}  -> 200, 400 or 404
    @PUT
    @Path("/{id: \\d+}")
    public Response update(@PathParam("id") Long id, Student student) {
        if (!isValid(student)) {
            return error(Response.Status.BAD_REQUEST, "Fields 'nom' and 'prenom' are required");
        }
        Student updated = dao.update(id, student);
        if (updated == null) {
            return notFound(id);
        }
        return Response.ok(updated).build();
    }

    // DELETE /api/students/{id}  -> 204, 404 or 409 (student still enrolled in courses)
    @DELETE
    @Path("/{id: \\d+}")
    public Response delete(@PathParam("id") Long id) {
        if (dao.findById(id) == null) {
            return notFound(id);
        }
        if (dao.hasCourses(id)) {
            return error(Response.Status.CONFLICT,
                    "Student " + id + " is enrolled in courses (course_student) and cannot be deleted");
        }
        dao.delete(id);
        return Response.noContent().build();
    }

    private static boolean isValid(Student s) {
        return s != null
                && s.getNom() != null && !s.getNom().isBlank()
                && s.getPrenom() != null && !s.getPrenom().isBlank();
    }

    private static Response notFound(Long id) {
        return error(Response.Status.NOT_FOUND, "Student " + id + " not found");
    }

    private static Response error(Response.Status status, String message) {
        return Response.status(status)
                .entity(Collections.singletonMap("error", message))
                .type(MediaType.APPLICATION_JSON)
                .build();
    }
}
