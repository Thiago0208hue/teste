package calculos;

import java.util.Objects;
import java.util.List;

/** Palavras, parágrafos e observações de estrutura de um texto. */
public final class ResultadoAnalise {

    private final int palavras;
    private final int paragrafos;
    private final List<String> observacoes;

    public ResultadoAnalise(int palavras, int paragrafos, List<String> observacoes) {
        this.palavras = palavras;
        this.paragrafos = paragrafos;
        this.observacoes = observacoes;
    }

    public int palavras() { return palavras; }
    public int paragrafos() { return paragrafos; }
    public List<String> observacoes() { return observacoes; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ResultadoAnalise x = (ResultadoAnalise) o;
        return Objects.equals(palavras, x.palavras) && Objects.equals(paragrafos, x.paragrafos) && Objects.equals(observacoes, x.observacoes);
    }

    @Override
    public int hashCode() { return Objects.hash(palavras, paragrafos, observacoes); }

    @Override
    public String toString() {
        return "ResultadoAnalise{" + "palavras=" + palavras + ", " + "paragrafos=" + paragrafos + ", " + "observacoes=" + observacoes + "}";
    }
}
