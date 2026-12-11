package calculos;

import java.util.Objects;
import java.util.List;

/** Um bloco de estudo do dia. Em blocos de revisão, area, prioridade e foco são nulos/vazios. */
public final class BlocoPlano {

    private final TipoBloco tipo;
    private final String area;
    private final String rotulo;
    private final int minutos;
    private final NivelPrioridade prioridade;
    private final List<String> foco;

    public BlocoPlano(TipoBloco tipo, String area, String rotulo, int minutos, NivelPrioridade prioridade, List<String> foco) {
        this.tipo = tipo;
        this.area = area;
        this.rotulo = rotulo;
        this.minutos = minutos;
        this.prioridade = prioridade;
        this.foco = foco;
    }

    public TipoBloco tipo() { return tipo; }
    public String area() { return area; }
    public String rotulo() { return rotulo; }
    public int minutos() { return minutos; }
    public NivelPrioridade prioridade() { return prioridade; }
    public List<String> foco() { return foco; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        BlocoPlano x = (BlocoPlano) o;
        return Objects.equals(tipo, x.tipo) && Objects.equals(area, x.area) && Objects.equals(rotulo, x.rotulo) && Objects.equals(minutos, x.minutos) && Objects.equals(prioridade, x.prioridade) && Objects.equals(foco, x.foco);
    }

    @Override
    public int hashCode() { return Objects.hash(tipo, area, rotulo, minutos, prioridade, foco); }

    @Override
    public String toString() {
        return "BlocoPlano{" + "tipo=" + tipo + ", " + "area=" + area + ", " + "rotulo=" + rotulo + ", " + "minutos=" + minutos + ", " + "prioridade=" + prioridade + ", " + "foco=" + foco + "}";
    }
}
