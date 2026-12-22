package projetWdfly;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.ejb.Stateless;
import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;

/** Data access for the courses and their professor (MySQL). */
@Stateless
public class CourseDaoImpl implements ICourseDao {

    @PersistenceContext(unitName = "studentPU")
    private EntityManager em;

    @Override
    public List<Course> findAll() {
        // LEFT JOIN keeps the courses without a professor; FETCH loads everything in one query
        return em.createQuery("SELECT c FROM Course c LEFT JOIN FETCH c.prof ORDER BY c.id", Course.class)
                .getResultList();
    }

    @Override
    public Course findById(Long id) {
        return em.find(Course.class, id);
    }

    @Override
    public Course save(CourseInput input) {
        Course course = new Course();
        copy(input, course);
        em.persist(course);
        return course;
    }

    @Override
    public Course update(Long id, CourseInput input) {
        Course existing = em.find(Course.class, id);
        if (existing == null) {
            return null;
        }
        copy(input, existing);
        return existing; // saved automatically at the end of the transaction
    }

    @Override
    public boolean delete(Long id) {
        Course existing = em.find(Course.class, id);
        if (existing == null) {
            return false;
        }
        em.remove(existing);
        return true;
    }

    /** True if students are enrolled in the course (a foreign key blocks deleting it). */
    @Override
    public boolean hasStudents(Long id) {
        Number n = (Number) em.createNativeQuery("SELECT COUNT(*) FROM course_student WHERE id_course = ?1")
                .setParameter(1, id)
                .getSingleResult();
        return n.longValue() > 0;
    }

    @Override
    public boolean professorExists(Long idProf) {
        return em.find(Professor.class, idProf) != null;
    }

    @Override
    public boolean studentExists(Long idStudent) {
        return em.find(Student.class, idStudent) != null;
    }

    /** Every row of course_student, as {"idCourse": 1, "idStudent": 3}. */
    @Override
    @SuppressWarnings("unchecked")
    public List<Map<String, Long>> findEnrollments() {
        List<Object[]> rows = em.createNativeQuery(
                "SELECT id_course, id_student FROM course_student ORDER BY id_course, id_student")
                .getResultList();
        List<Map<String, Long>> result = new ArrayList<>();
        for (Object[] row : rows) {
            Map<String, Long> e = new LinkedHashMap<>();
            e.put("idCourse", ((Number) row[0]).longValue());
            e.put("idStudent", ((Number) row[1]).longValue());
            result.add(e);
        }
        return result;
    }

    /** Enrolls the student; does nothing if already enrolled. */
    @Override
    public void enroll(Long idCourse, Long idStudent) {
        em.createNativeQuery("INSERT IGNORE INTO course_student (id_course, id_student) VALUES (?1, ?2)")
                .setParameter(1, idCourse)
                .setParameter(2, idStudent)
                .executeUpdate();
    }

    /** Returns false if the student was not enrolled in the course. */
    @Override
    public boolean unenroll(Long idCourse, Long idStudent) {
        return em.createNativeQuery("DELETE FROM course_student WHERE id_course = ?1 AND id_student = ?2")
                .setParameter(1, idCourse)
                .setParameter(2, idStudent)
                .executeUpdate() > 0;
    }

    private void copy(CourseInput input, Course course) {
        course.setTitre(input.titre);
        course.setDescription(input.description);
        course.setHeures(input.heures);
        course.setProf(input.idProf == null ? null : em.find(Professor.class, input.idProf));
    }
}
