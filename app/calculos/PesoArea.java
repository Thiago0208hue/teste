package calculos;

import java.util.Objects;

/** Peso de uma área (escala 0 a 5), com a origem e uma descrição legível da fonte. */
public final class PesoArea {

    private final double valor;
    private final OrigemPeso origem;
    private final String detalhe;

    public PesoArea(double valor, OrigemPeso origem, String detalhe) {
        this.valor = valor;
        this.origem = origem;
        this.detalhe = detalhe;
    }

    public double valor() { return valor; }
    public OrigemPeso origem() { return origem; }
    public String detalhe() { return detalhe; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        PesoArea x = (PesoArea) o;
        return Objects.equals(valor, x.valor) && Objects.equals(origem, x.origem) && Objects.equals(detalhe, x.detalhe);
    }

    @Override
    public int hashCode() { return Objects.hash(valor, origem, detalhe); }

    @Override
    public String toString() {
        return "PesoArea{" + "valor=" + valor + ", " + "origem=" + origem + ", " + "detalhe=" + detalhe + "}";
    }
}
