package projetWdfly;

import java.util.List;
import java.util.Map;

public interface ICourseDao {
    List<Course> findAll();
    Course findById(Long id);
    Course save(CourseInput input);
    Course update(Long id, CourseInput input);
    boolean delete(Long id);
    boolean hasStudents(Long id);
    boolean professorExists(Long idProf);
    boolean studentExists(Long idStudent);
    List<Map<String, Long>> findEnrollments();
    void enroll(Long idCourse, Long idStudent);
    boolean unenroll(Long idCourse, Long idStudent);
}
