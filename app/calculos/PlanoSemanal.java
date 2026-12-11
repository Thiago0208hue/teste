package calculos;

import java.util.Objects;
import java.util.List;
import java.util.Map;

/** Dias da semana e o total de minutos de estudo por área (chave em minúsculas). */
public final class PlanoSemanal {

    private final List<DiaPlano> dias;
    private final Map<String, Integer> minutosPorArea;

    public PlanoSemanal(List<DiaPlano> dias, Map<String, Integer> minutosPorArea) {
        this.dias = dias;
        this.minutosPorArea = minutosPorArea;
    }

    public List<DiaPlano> dias() { return dias; }
    public Map<String, Integer> minutosPorArea() { return minutosPorArea; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        PlanoSemanal x = (PlanoSemanal) o;
        return Objects.equals(dias, x.dias) && Objects.equals(minutosPorArea, x.minutosPorArea);
    }

    @Override
    public int hashCode() { return Objects.hash(dias, minutosPorArea); }

    @Override
    public String toString() {
        return "PlanoSemanal{" + "dias=" + dias + ", " + "minutosPorArea=" + minutosPorArea + "}";
    }
}
