package models;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Table;

/**
 * Curso com os pesos padrão de cada área do ENEM (escala 1 a 5).
 * Enquanto pesosEstimados for true, os pesos são recomendação do Nivora, não dado oficial.
 */
@Entity
@Table(name = "curso")
public class Curso {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 40)
    private String codigo;
    @Column(nullable = false, length = 100)
    private String nome;

    @Column(nullable = false)
    private boolean generico;

    @Column(name = "pesos_estimados", nullable = false)
    private boolean pesosEstimados = true;
    @Column(name = "peso_matematica", nullable = false)
    private int pesoMatematica;
    @Column(name = "peso_natureza", nullable = false)
    private int pesoNatureza;
    @Column(name = "peso_redacao", nullable = false)
    private int pesoRedacao;
    @Column(name = "peso_linguagens", nullable = false)
    private int pesoLinguagens;
    @Column(name = "peso_humanas", nullable = false)
    private int pesoHumanas;

    protected Curso() {
    }

    public int pesoDaArea(AreaEnem area) {
        switch (area) {
            case MATEMATICA: return pesoMatematica;
            case NATUREZA: return pesoNatureza;
            case REDACAO: return pesoRedacao;
            case LINGUAGENS: return pesoLinguagens;
            case HUMANAS: return pesoHumanas;
            default: throw new IllegalArgumentException("Área desconhecida: " + area);
        }
    }

    public Long getId() { return id; }
    public String getCodigo() { return codigo; }
    public String getNome() { return nome; }
    public boolean isGenerico() { return generico; }
    public boolean isPesosEstimados() { return pesosEstimados; }
}
