package calculos;

import java.util.Objects;
import java.util.List;

/** Resultado para uma área. "area" é a chave em minúsculas (matematica, natureza...). */
public final class PrioridadeArea {

    private final String area;
    private final String rotulo;
    private final double score;
    private final NivelPrioridade nivel;
    private final double peso;
    private final OrigemPeso origemPeso;
    private final List<String> motivos;

    public PrioridadeArea(String area, String rotulo, double score, NivelPrioridade nivel, double peso, OrigemPeso origemPeso, List<String> motivos) {
        this.area = area;
        this.rotulo = rotulo;
        this.score = score;
        this.nivel = nivel;
        this.peso = peso;
        this.origemPeso = origemPeso;
        this.motivos = motivos;
    }

    public String area() { return area; }
    public String rotulo() { return rotulo; }
    public double score() { return score; }
    public NivelPrioridade nivel() { return nivel; }
    public double peso() { return peso; }
    public OrigemPeso origemPeso() { return origemPeso; }
    public List<String> motivos() { return motivos; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        PrioridadeArea x = (PrioridadeArea) o;
        return Objects.equals(area, x.area) && Objects.equals(rotulo, x.rotulo) && Objects.equals(score, x.score) && Objects.equals(nivel, x.nivel) && Objects.equals(peso, x.peso) && Objects.equals(origemPeso, x.origemPeso) && Objects.equals(motivos, x.motivos);
    }

    @Override
    public int hashCode() { return Objects.hash(area, rotulo, score, nivel, peso, origemPeso, motivos); }

    @Override
    public String toString() {
        return "PrioridadeArea{" + "area=" + area + ", " + "rotulo=" + rotulo + ", " + "score=" + score + ", " + "nivel=" + nivel + ", " + "peso=" + peso + ", " + "origemPeso=" + origemPeso + ", " + "motivos=" + motivos + "}";
    }
}
