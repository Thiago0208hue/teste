package models;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Table;

@Entity
@Table(name = "tema_redacao")
public class TemaRedacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 300)
    private String titulo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrigemQuestao origem;

    private Integer ano;

    @Column(length = 200)
    private String fonte;

    @Column(nullable = false)
    private boolean ativo = true;

    protected TemaRedacao() {
    }

    public Long getId() { return id; }
    public String getTitulo() { return titulo; }
    public OrigemQuestao getOrigem() { return origem; }
    public Integer getAno() { return ano; }
    public String getFonte() { return fonte; }
    public boolean isAtivo() { return ativo; }
}
