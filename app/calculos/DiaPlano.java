package calculos;

import java.util.Objects;
import java.util.List;

/** Um dia da semana com seus blocos. */
public final class DiaPlano {

    private final String dia;
    private final List<BlocoPlano> blocos;

    public DiaPlano(String dia, List<BlocoPlano> blocos) {
        this.dia = dia;
        this.blocos = blocos;
    }

    public String dia() { return dia; }
    public List<BlocoPlano> blocos() { return blocos; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        DiaPlano x = (DiaPlano) o;
        return Objects.equals(dia, x.dia) && Objects.equals(blocos, x.blocos);
    }

    @Override
    public int hashCode() { return Objects.hash(dia, blocos); }

    @Override
    public String toString() {
        return "DiaPlano{" + "dia=" + dia + ", " + "blocos=" + blocos + "}";
    }
}
