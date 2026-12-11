package models;

import javax.persistence.CollectionTable;
import javax.persistence.Column;
import javax.persistence.ElementCollection;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.FetchType;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.OrderColumn;
import javax.persistence.PrePersist;
import javax.persistence.Table;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "simulado")
public class Simulado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoSimulado tipo;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private AreaEnem area;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    @Column(name = "finalizado_em")
    private LocalDateTime finalizadoEm;

    // IDs das questões, na ordem em que aparecem no simulado
    @ElementCollection
    @CollectionTable(name = "simulado_questao", joinColumns = @JoinColumn(name = "simulado_id"))
    @OrderColumn(name = "ordem")
    @Column(name = "questao_id", nullable = false)
    private List<Long> questoes = new ArrayList<>();

    protected Simulado() {
    }

    public Simulado(Usuario usuario, TipoSimulado tipo, AreaEnem area) {
        this.usuario = usuario;
        this.tipo = tipo;
        this.area = area;
    }

    @PrePersist
    void aoCriar() {
        criadoEm = LocalDateTime.now();
    }

    public boolean isFinalizado() { return finalizadoEm != null; }

    public void finalizar() {
        if (finalizadoEm == null) finalizadoEm = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Usuario getUsuario() { return usuario; }
    public TipoSimulado getTipo() { return tipo; }
    public AreaEnem getArea() { return area; }
    public LocalDateTime getCriadoEm() { return criadoEm; }
    public LocalDateTime getFinalizadoEm() { return finalizadoEm; }
    public List<Long> getQuestoes() { return questoes; }
}
