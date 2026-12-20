package projetWdfly;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Table;

/** JPA entity mapped to the existing table DB_DWM_FTA_ISGA.professors. */
@Entity
@Table(name = "professors")
public class Professor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_prof")
    private Long id;

    @Column(name = "last_name_prof")
    private String nom;

    @Column(name = "first_name_prof")
    private String prenom;

    public Professor() {}

    public Long getId() { return id; }
    public String getNom() { return nom; }
    public String getPrenom() { return prenom; }
}
