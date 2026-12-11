package models;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Table;

@Entity
@Table(name = "instituicao")
public class Instituicao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 30)
    private String sigla;
    @Column(nullable = false, length = 150)
    private String nome;

    protected Instituicao() {
    }

    public Long getId() { return id; }
    public String getSigla() { return sigla; }
    public String getNome() { return nome; }
}
