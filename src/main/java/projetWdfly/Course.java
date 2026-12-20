package projetWdfly;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.Table;

/** JPA entity mapped to the existing table DB_DWM_FTA_ISGA.courses. */
@Entity
@Table(name = "courses")
public class Course {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_course")
    private Long id;

    @Column(name = "title_course")
    private String titre;

    @Column(name = "description_course")
    private String description;

    @Column(name = "hours_course")
    private Integer heures;

    // No getter on purpose: the JSON only contains the professor's id and name (see below)
    @ManyToOne
    @JoinColumn(name = "id_prof")
    private Professor prof;

    public Course() {}

    public Long getId() { return id; }
    public String getTitre() { return titre; }
    public String getDescription() { return description; }
    public Integer getHeures() { return heures; }

    public void setTitre(String titre) { this.titre = titre; }
    public void setDescription(String description) { this.description = description; }
    public void setHeures(Integer heures) { this.heures = heures; }
    public void setProf(Professor prof) { this.prof = prof; }

    // A course may have no professor (id_prof is nullable)
    public Long getIdProf() { return prof == null ? null : prof.getId(); }
    public String getNomProf() { return prof == null ? null : prof.getNom(); }
    public String getPrenomProf() { return prof == null ? null : prof.getPrenom(); }
}
