
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.junit.Test;

import calculos.*;
import models.AreaEnem;
import models.Nivel;
import java.util.Arrays;
import java.util.Collections;
import java.util.stream.Collectors;

public class CalculadoraProgressoTest extends Util {

    private final CalculadoraProgresso calc = new CalculadoraProgresso();
    private final LocalDate hoje = LocalDate.of(2026, 11, 25);

    @Test
    public void xpENivel() {
        assertEquals(50, calc.xp(10));
        assertEquals(1, calc.nivel(99));
        assertEquals(2, calc.nivel(100));
        assertEquals(30, calc.xpNoNivel(130));
    }

    @Test
    public void sequenciaContaDiasSeguidosAteHoje() {
        Set<LocalDate> dias = conjunto(hoje, hoje.minusDays(1), hoje.minusDays(2), hoje.minusDays(5));
        assertEquals(3, calc.sequenciaAtual(dias, hoje));
    }

    @Test
    public void sequenciaDeOntemAindaValeSeHojeNaoTeveAtividade() {
        assertEquals(2, calc.sequenciaAtual(conjunto(hoje.minusDays(1), hoje.minusDays(2)), hoje));
    }

    @Test
    public void sequenciaZeraAposDoisDiasSemEstudar() {
        assertEquals(0, calc.sequenciaAtual(conjunto(hoje.minusDays(2)), hoje));
        assertEquals(0, calc.sequenciaAtual(Collections.emptySet(), hoje));
    }

    @Test
    public void maiorSequenciaIgnoraBuracos() {
        Set<LocalDate> dias = conjunto(hoje, hoje.minusDays(1), hoje.minusDays(10), hoje.minusDays(11), hoje.minusDays(12));
        assertEquals(3, calc.maiorSequencia(dias));
    }

    @Test
    public void conquistasPorMarcos() {
        assertTrue(calc.conquistas(10, 1, 5).isEmpty());
        assertEquals(Arrays.asList("xp100", "sequencia7", "questoes100"), calc.conquistas(100, 7, 100));
    }

    @Test
    public void redacaoDaXpEConquista() {
        assertEquals(60, calc.xp(10, 1));
        assertEquals(Arrays.asList("primeiraRedacao"), calc.conquistas(0, 0, 0, 1));
    }

    @Test
    public void assuntoMaisFracoExigeRespostasSuficientesETaxaBaixa() {
        AssuntoStats poucoDado = new AssuntoStats("A", 2, 0);
        AssuntoStats bom = new AssuntoStats("B", 10, 9);
        AssuntoStats ruim = new AssuntoStats("C", 10, 3);
        AssuntoStats pior = new AssuntoStats("D", 4, 1);
        assertEquals("D", calc.assuntoMaisFraco(Arrays.asList(poucoDado, bom, ruim, pior)).get().assunto());
        assertFalse(calc.assuntoMaisFraco(Arrays.asList(poucoDado, bom)).isPresent());
    }
}
