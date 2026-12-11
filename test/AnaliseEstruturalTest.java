
import org.junit.Test;

import calculos.*;
import models.AreaEnem;
import models.Nivel;
import java.util.Arrays;
import java.util.Collections;
import java.util.stream.Collectors;

public class AnaliseEstruturalTest extends Util {

    private final AnaliseEstrutural analise = new AnaliseEstrutural();

    @Test
    public void contaPalavrasEParagrafos() {
        ResultadoAnalise r = analise.analisar("Primeiro parágrafo aqui.\n\nSegundo   parágrafo.\r\nTerceiro.");
        assertEquals(6, r.palavras());
        assertEquals(3, r.paragrafos());
    }

    @Test
    public void textoVazioNaoTemPalavrasNemParagrafos() {
        ResultadoAnalise r = analise.analisar("   \n ");
        assertEquals(0, r.palavras());
        assertEquals(0, r.paragrafos());
    }

    @Test
    public void textoCurtoERecebeOrientacoes() {
        assertEquals(2, analise.analisar("Um texto bem curto.").observacoes().size());
    }

    @Test
    public void textoComQuatroParagrafosELongoNaoRecebeOrientacoes() {
        String p = repetir("palavra ", 50);
        ResultadoAnalise r = analise.analisar(p + "\n" + p + "\n" + p + "\n" + p);
        assertTrue(r.observacoes().isEmpty());
    }
}
