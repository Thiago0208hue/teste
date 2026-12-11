
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.junit.Test;

import calculos.*;
import models.AreaEnem;
import models.Nivel;
import java.util.Arrays;
import java.util.Collections;
import java.util.stream.Collectors;

public class SeletorDeQuestoesTest extends Util {

    private final SeletorDeQuestoes seletor = new SeletorDeQuestoes(new Random(42));

    @Test
    public void naoDevolveMaisQuestoesDoQueExistem() {
        assertEquals(3, seletor.selecionar(Arrays.asList(1L, 2L, 3L), Collections.emptyMap(), 10).size());
    }

    @Test
    public void naoRepeteQuestoesNaMesmaSelecao() {
        List<Long> ids = Arrays.asList(1L, 2L, 3L, 4L, 5L, 6L);
        List<Long> r = seletor.selecionar(ids, Collections.emptyMap(), 6);
        assertEquals(new HashSet<>(ids), new HashSet<>(r));
    }

    @Test
    public void prefereQuestoesNuncaRespondidas() {
        Uso uso = new Uso(1, LocalDateTime.now());
        List<Long> r = seletor.selecionar(Arrays.asList(1L, 2L, 3L, 4L), mapa(1L, uso, 2L, uso), 2);
        assertEquals(new HashSet<>(Arrays.asList(3L, 4L)), new HashSet<>(r));
    }

    @Test
    public void depoisDasNovasUsaAsRespondidasHaMaisTempo() {
        LocalDateTime agora = LocalDateTime.now();
        Map<Long, Uso> usos = mapa(
                1L, new Uso(1, agora.minusDays(1)),
                2L, new Uso(1, agora.minusDays(30)),
                3L, new Uso(1, agora.minusDays(10)));
        assertEquals(Arrays.asList(2L, 3L), seletor.selecionar(Arrays.asList(1L, 2L, 3L), usos, 2));
    }

    @Test
    public void embaralharMantemOsMesmosElementos() {
        List<Integer> lista = new ArrayList<>(Arrays.asList(1, 2, 3, 4, 5, 6, 7, 8));
        seletor.embaralhar(lista);
        assertEquals(8, lista.size());
        assertTrue(lista.containsAll(Arrays.asList(1, 2, 3, 4, 5, 6, 7, 8)));
    }
}
