package projetWdfly;

import java.util.List;
import javax.ejb.Stateless;
import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;

/**
 * Data access backed by MySQL (database DB_DWM_FTA_ISGA) through JPA/Hibernate.
 * @Stateless = an EJB, so every method runs inside a transaction managed by WildFly.
 */
@Stateless
public class DaoImpl implements IDao {

    @PersistenceContext(unitName = "studentPU")
    private EntityManager em;

    @Override
    public List<Student> findAll() {
        return em.createQuery("SELECT s FROM Student s ORDER BY s.id", Student.class).getResultList();
    }

    @Override
    public Student findById(Long id) {
        return em.find(Student.class, id);
    }

    @Override
    public List<Student> searchByNom(String nom) {
        return em.createQuery("SELECT s FROM Student s WHERE LOWER(s.nom) LIKE :q ORDER BY s.id", Student.class)
                .setParameter("q", "%" + nom.toLowerCase() + "%")
                .getResultList();
    }

    @Override
    public Student save(Student student) {
        student.setId(null); // MySQL AUTO_INCREMENT chooses the id
        em.persist(student);
        return student;
    }

    @Override
    public Student update(Long id, Student student) {
        Student existing = em.find(Student.class, id);
        if (existing == null) {
            return null;
        }
        existing.setNom(student.getNom());
        existing.setPrenom(student.getPrenom());
        if (student.getDateNaissance() != null) {
            existing.setDateNaissance(student.getDateNaissance());
        }
        return existing; // saved automatically at the end of the transaction
    }

    @Override
    public boolean delete(Long id) {
        Student existing = em.find(Student.class, id);
        if (existing == null) {
            return false;
        }
        em.remove(existing);
        return true;
    }

    /** True if the student is linked to courses in course_student (a foreign key blocks deleting it). */
    @Override
    public boolean hasCourses(Long id) {
        Number n = (Number) em.createNativeQuery("SELECT COUNT(*) FROM course_student WHERE id_student = ?1")
                .setParameter(1, id)
                .getSingleResult();
        return n.longValue() > 0;
    }

    @Override
    public long count() {
        return em.createQuery("SELECT COUNT(s) FROM Student s", Long.class).getSingleResult();
    }
}
