package calculos;

import java.util.Objects;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import models.AreaEnem;
import models.Nivel;

/** Tudo o que a calculadora precisa. Qualquer dado pode faltar (null ou mapa vazio). */
public final class EntradaPrioridades {

    private final Map<AreaEnem, PesoArea> pesos;
    private final Map<AreaEnem, List<String>> dificuldades;
    private final Nivel nivel;
    private final Integer minutosDiarios;
    private final Map<AreaEnem, DesempenhoArea> desempenho;
    private final BigDecimal notaAlvo;

    public EntradaPrioridades(Map<AreaEnem, PesoArea> pesos, Map<AreaEnem, List<String>> dificuldades, Nivel nivel, Integer minutosDiarios, Map<AreaEnem, DesempenhoArea> desempenho, BigDecimal notaAlvo) {
        this.pesos = pesos;
        this.dificuldades = dificuldades;
        this.nivel = nivel;
        this.minutosDiarios = minutosDiarios;
        this.desempenho = desempenho;
        this.notaAlvo = notaAlvo;
    }

    public Map<AreaEnem, PesoArea> pesos() { return pesos; }
    public Map<AreaEnem, List<String>> dificuldades() { return dificuldades; }
    public Nivel nivel() { return nivel; }
    public Integer minutosDiarios() { return minutosDiarios; }
    public Map<AreaEnem, DesempenhoArea> desempenho() { return desempenho; }
    public BigDecimal notaAlvo() { return notaAlvo; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        EntradaPrioridades x = (EntradaPrioridades) o;
        return Objects.equals(pesos, x.pesos) && Objects.equals(dificuldades, x.dificuldades) && Objects.equals(nivel, x.nivel) && Objects.equals(minutosDiarios, x.minutosDiarios) && Objects.equals(desempenho, x.desempenho) && Objects.equals(notaAlvo, x.notaAlvo);
    }

    @Override
    public int hashCode() { return Objects.hash(pesos, dificuldades, nivel, minutosDiarios, desempenho, notaAlvo); }

    @Override
    public String toString() {
        return "EntradaPrioridades{" + "pesos=" + pesos + ", " + "dificuldades=" + dificuldades + ", " + "nivel=" + nivel + ", " + "minutosDiarios=" + minutosDiarios + ", " + "desempenho=" + desempenho + ", " + "notaAlvo=" + notaAlvo + "}";
    }
}
