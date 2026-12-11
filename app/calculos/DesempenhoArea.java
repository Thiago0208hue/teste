package calculos;

import java.util.Objects;

/** Questões respondidas e acertos do estudante em uma área do ENEM. */
public final class DesempenhoArea {

    private final int respondidas;
    private final int acertos;

    public DesempenhoArea(int respondidas, int acertos) {
        this.respondidas = respondidas;
        this.acertos = acertos;
    }

    public int respondidas() { return respondidas; }
    public int acertos() { return acertos; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        DesempenhoArea x = (DesempenhoArea) o;
        return Objects.equals(respondidas, x.respondidas) && Objects.equals(acertos, x.acertos);
    }

    @Override
    public int hashCode() { return Objects.hash(respondidas, acertos); }

    @Override
    public String toString() {
        return "DesempenhoArea{" + "respondidas=" + respondidas + ", " + "acertos=" + acertos + "}";
    }
}
