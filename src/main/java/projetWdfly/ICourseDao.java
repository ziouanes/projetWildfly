package projetWdfly;

import java.util.List;

public interface ICourseDao {
    List<Course> findAll();
    Course findById(Long id);
    Course save(CourseInput input);
    Course update(Long id, CourseInput input);
    boolean delete(Long id);
    boolean hasStudents(Long id);
    boolean professorExists(Long idProf);
}
