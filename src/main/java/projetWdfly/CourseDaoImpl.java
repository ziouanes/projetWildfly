package projetWdfly;

import java.util.List;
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

    private void copy(CourseInput input, Course course) {
        course.setTitre(input.titre);
        course.setDescription(input.description);
        course.setHeures(input.heures);
        course.setProf(input.idProf == null ? null : em.find(Professor.class, input.idProf));
    }
}
