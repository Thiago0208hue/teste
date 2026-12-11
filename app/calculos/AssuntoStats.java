package calculos;

import java.util.Objects;

/** Respostas e acertos em um assunto. */
public final class AssuntoStats {

    private final String assunto;
    private final int respondidas;
    private final int acertos;

    public AssuntoStats(String assunto, int respondidas, int acertos) {
        this.assunto = assunto;
        this.respondidas = respondidas;
        this.acertos = acertos;
    }

    public String assunto() { return assunto; }
    public int respondidas() { return respondidas; }
    public int acertos() { return acertos; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        AssuntoStats x = (AssuntoStats) o;
        return Objects.equals(assunto, x.assunto) && Objects.equals(respondidas, x.respondidas) && Objects.equals(acertos, x.acertos);
    }

    @Override
    public int hashCode() { return Objects.hash(assunto, respondidas, acertos); }

    @Override
    public String toString() {
        return "AssuntoStats{" + "assunto=" + assunto + ", " + "respondidas=" + respondidas + ", " + "acertos=" + acertos + "}";
    }
}
