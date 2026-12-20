package projetWdfly;

/** JSON body for POST and PUT /api/courses. The professor is chosen with idProf. */
public class CourseInput {
    public String titre;       // required
    public String description; // optional
    public Integer heures;     // optional
    public Long idProf;        // optional
}
