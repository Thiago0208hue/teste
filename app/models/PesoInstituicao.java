package models;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.FetchType;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.Table;
import java.math.BigDecimal;

/** Peso de uma área do ENEM para um curso em uma instituição, sempre com ano e fonte. */
@Entity
@Table(name = "peso_instituicao")
public class PesoInstituicao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "curso_id", nullable = false)
    private Curso curso;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "instituicao_id", nullable = false)
    private Instituicao instituicao;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AreaEnem area;
    @Column(nullable = false, precision = 4, scale = 2)
    private BigDecimal peso;
    @Column(nullable = false)
    private Integer ano;
    @Column(nullable = false, length = 200)
    private String fonte;

    @Column(length = 300)
    private String link;

    @Column(nullable = false)
    private boolean estimado;

    protected PesoInstituicao() {
    }

    public PesoInstituicao(Curso curso, Instituicao instituicao, AreaEnem area,
                           BigDecimal peso, Integer ano, String fonte, boolean estimado) {
        this.curso = curso;
        this.instituicao = instituicao;
        this.area = area;
        this.peso = peso;
        this.ano = ano;
        this.fonte = fonte;
        this.estimado = estimado;
    }

    public Long getId() { return id; }
    public Curso getCurso() { return curso; }
    public Instituicao getInstituicao() { return instituicao; }
    public AreaEnem getArea() { return area; }
    public BigDecimal getPeso() { return peso; }
    public Integer getAno() { return ano; }
    public String getFonte() { return fonte; }
    public String getLink() { return link; }
    public void setLink(String link) { this.link = link; }
    public boolean isEstimado() { return estimado; }
}
