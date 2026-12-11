import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import org.junit.Assert;

/**
 * Apoio dos testes em Java 8 (no lugar de List.of, Map.of e Set.of, que só existem no Java 9+)
 * e comparação de double com tolerância (o JUnit 4 exige uma).
 */
public abstract class Util extends Assert {

    @SuppressWarnings("unchecked")
    public static <K, V> Map<K, V> mapa(Object... paresChaveValor) {
        Map<K, V> m = new LinkedHashMap<K, V>();
        for (int i = 0; i < paresChaveValor.length; i += 2) {
            m.put((K) paresChaveValor[i], (V) paresChaveValor[i + 1]);
        }
        return m;
    }

    @SafeVarargs
    public static <T> Set<T> conjunto(T... itens) {
        return new HashSet<T>(Arrays.asList(itens));
    }

    public static String repetir(String texto, int vezes) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < vezes; i++) {
            sb.append(texto);
        }
        return sb.toString();
    }

    /** Mesma assinatura do método (obsoleto e sempre falho) do JUnit 4, agora com tolerância. */
    public static void assertEquals(double esperado, double atual) {
        Assert.assertEquals(esperado, atual, 1e-9);
    }
}
