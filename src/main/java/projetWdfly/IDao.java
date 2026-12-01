package projetWdfly;


import java.util.List;

public interface IDao {
    List<Student> findAll();
    Student findById(Long id);
    List<Student> searchByNom(String nom);
    Student save(Student student);
    Student update(Long id, Student student);
    boolean delete(Long id);
    boolean hasCourses(Long id);
    long count();
}
