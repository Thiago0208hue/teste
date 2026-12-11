package calculos;

import java.util.Objects;
import java.time.LocalDateTime;

/** Quantas vezes e quando o estudante respondeu a questão. */
public final class Uso {

    private final int vezes;
    private final LocalDateTime ultima;

    public Uso(int vezes, LocalDateTime ultima) {
        this.vezes = vezes;
        this.ultima = ultima;
    }

    public int vezes() { return vezes; }
    public LocalDateTime ultima() { return ultima; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Uso x = (Uso) o;
        return Objects.equals(vezes, x.vezes) && Objects.equals(ultima, x.ultima);
    }

    @Override
    public int hashCode() { return Objects.hash(vezes, ultima); }

    @Override
    public String toString() {
        return "Uso{" + "vezes=" + vezes + ", " + "ultima=" + ultima + "}";
    }
}
