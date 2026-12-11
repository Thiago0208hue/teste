
import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.Test;

import calculos.*;
import models.AreaEnem;
import models.Nivel;
import java.util.Arrays;
import java.util.Collections;
import java.util.stream.Collectors;

public class CalculadoraPrioridadesTest extends Util {

    private final CalculadoraPrioridades calculadora = new CalculadoraPrioridades();

    // Pesos estimados do curso de Direito no protótipo
    private Map<AreaEnem, PesoArea> pesosDireito() {
        Map<AreaEnem, PesoArea> pesos = new EnumMap<>(AreaEnem.class);
        pesos.put(AreaEnem.MATEMATICA, peso(2));
        pesos.put(AreaEnem.NATUREZA, peso(2));
        pesos.put(AreaEnem.REDACAO, peso(5));
        pesos.put(AreaEnem.LINGUAGENS, peso(5));
        pesos.put(AreaEnem.HUMANAS, peso(5));
        return pesos;
    }

    private PesoArea peso(double valor) {
        return new PesoArea(valor, OrigemPeso.CURSO_ESTIMADO, "estimativa de teste");
    }

    private EntradaPrioridades entrada(Map<AreaEnem, PesoArea> pesos, Nivel nivel, Integer minutos,
                                       Map<AreaEnem, List<String>> dificuldades,
                                       Map<AreaEnem, DesempenhoArea> desempenho, BigDecimal notaAlvo) {
        return new EntradaPrioridades(pesos, dificuldades, nivel, minutos, desempenho, notaAlvo);
    }

    private EntradaPrioridades simples(Nivel nivel, Integer minutos) {
        return entrada(pesosDireito(), nivel, minutos, Collections.emptyMap(), Collections.emptyMap(), null);
    }

    private PrioridadeArea da(List<PrioridadeArea> lista, String area) {
        return lista.stream().filter(p -> p.area().equals(area)).findFirst().get();
    }

    @Test
    public void cursoComPesoAltoGeraPrioridadeAltaMesmoSemDificuldades() {
        List<PrioridadeArea> r = calculadora.calcular(simples(Nivel.INTERMEDIARIO, 120));

        assertEquals(NivelPrioridade.ALTA, da(r, "redacao").nivel());
        assertEquals(NivelPrioridade.ALTA, da(r, "linguagens").nivel());
        assertEquals(NivelPrioridade.ALTA, da(r, "humanas").nivel());
        assertEquals(NivelPrioridade.BAIXA, da(r, "matematica").nivel());
        assertEquals(NivelPrioridade.BAIXA, da(r, "natureza").nivel());
    }

    @Test
    public void sempreDevolveAsCincoAreas() {
        assertEquals(5, calculadora.calcular(simples(null, null)).size());
    }

    @Test
    public void dificuldadeSoma2PontosEExplicaOMotivo() {
        Map<AreaEnem, List<String>> dificuldades = mapa(AreaEnem.MATEMATICA, Arrays.asList("Matemática"));
        List<PrioridadeArea> r = calculadora.calcular(
                entrada(pesosDireito(), Nivel.INTERMEDIARIO, 120, dificuldades, Collections.emptyMap(), null));

        PrioridadeArea matematica = da(r, "matematica");
        assertEquals(4.0, matematica.score());
        assertEquals(NivelPrioridade.MEDIA, matematica.nivel());
        assertTrue(matematica.motivos().stream().anyMatch(m -> m.contains("dificuldade em: Matemática")));
    }

    @Test
    public void nivelMudaAClassificacaoMasNaoAOrdem() {
        List<PrioridadeArea> iniciante = calculadora.calcular(simples(Nivel.INICIANTE, 120));
        List<PrioridadeArea> avancado = calculadora.calcular(simples(Nivel.AVANCADO, 120));

        assertEquals(iniciante.stream().map(PrioridadeArea::area).collect(Collectors.toList()),
                avancado.stream().map(PrioridadeArea::area).collect(Collectors.toList()));
        assertEquals(6.0, da(iniciante, "redacao").score());
        assertEquals(4.5, da(avancado, "redacao").score());
        assertEquals(NivelPrioridade.MEDIA, da(avancado, "redacao").nivel());
    }

    @Test
    public void poucoTempoReduzOsItensDePrioridadeAltaEMuitoTempoAmplia() {
        assertEquals(NivelPrioridade.MEDIA, da(calculadora.calcular(simples(Nivel.INTERMEDIARIO, 30)), "redacao").nivel());
        assertEquals(NivelPrioridade.ALTA, da(calculadora.calcular(simples(Nivel.INTERMEDIARIO, 120)), "redacao").nivel());
        // 240 min: limiares caem 1 ponto, então peso 4 (ex.: dificuldade em área de peso 2) vira alta
        Map<AreaEnem, List<String>> dificuldades = mapa(AreaEnem.MATEMATICA, Arrays.asList("Matemática"));
        PrioridadeArea matematica = da(calculadora.calcular(
                entrada(pesosDireito(), Nivel.INTERMEDIARIO, 240, dificuldades, Collections.emptyMap(), null)), "matematica");
        assertEquals(NivelPrioridade.ALTA, matematica.nivel());
    }

    @Test
    public void desempenhoBaixoSobeEDesempenhoAltoDesce() {
        Map<AreaEnem, DesempenhoArea> desempenho = mapa(
                AreaEnem.MATEMATICA, new DesempenhoArea(10, 3),   // 30%: +2
                AreaEnem.REDACAO, new DesempenhoArea(10, 10),     // 100%: -1
                AreaEnem.NATUREZA, new DesempenhoArea(10, 6));    // 60%: +1
        List<PrioridadeArea> r = calculadora.calcular(
                entrada(pesosDireito(), Nivel.INTERMEDIARIO, 120, Collections.emptyMap(), desempenho, null));

        assertEquals(4.0, da(r, "matematica").score());
        assertEquals(3.0, da(r, "natureza").score());
        assertEquals(4.0, da(r, "redacao").score());
    }

    @Test
    public void poucasQuestoesNaoAlteramAPrioridade() {
        Map<AreaEnem, DesempenhoArea> desempenho = mapa(AreaEnem.MATEMATICA, new DesempenhoArea(2, 0));
        List<PrioridadeArea> r = calculadora.calcular(
                entrada(pesosDireito(), Nivel.INTERMEDIARIO, 120, Collections.emptyMap(), desempenho, null));

        assertEquals(2.0, da(r, "matematica").score());
    }

    @Test
    public void notaAlvoAltaReforcaApenasAreasDePesoAlto() {
        List<PrioridadeArea> r = calculadora.calcular(
                entrada(pesosDireito(), Nivel.INTERMEDIARIO, 120, Collections.emptyMap(), Collections.emptyMap(), new BigDecimal("720")));

        assertEquals(5.5, da(r, "redacao").score());
        assertEquals(2.0, da(r, "matematica").score());
        assertTrue(da(r, "redacao").motivos().stream().anyMatch(m -> m.contains("nota-alvo")));
    }

    @Test
    public void notaAlvoBaixaNaoMudaNada() {
        List<PrioridadeArea> r = calculadora.calcular(
                entrada(pesosDireito(), Nivel.INTERMEDIARIO, 120, Collections.emptyMap(), Collections.emptyMap(), new BigDecimal("600")));

        assertEquals(5.0, da(r, "redacao").score());
    }

    @Test
    public void pesoDaInstituicaoDefineAOrdem() {
        Map<AreaEnem, PesoArea> pesos = pesosDireito();
        pesos.put(AreaEnem.MATEMATICA, new PesoArea(5, OrigemPeso.INSTITUICAO_OFICIAL, "instituição de teste"));
        pesos.put(AreaEnem.REDACAO, new PesoArea(2, OrigemPeso.INSTITUICAO_OFICIAL, "instituição de teste"));

        List<PrioridadeArea> r = calculadora.calcular(entrada(pesos, Nivel.INTERMEDIARIO, 120, Collections.emptyMap(), Collections.emptyMap(), null));

        assertEquals(OrigemPeso.INSTITUICAO_OFICIAL, da(r, "matematica").origemPeso());
        assertEquals(NivelPrioridade.ALTA, da(r, "matematica").nivel());
        assertEquals(NivelPrioridade.BAIXA, da(r, "redacao").nivel());
    }

    @Test
    public void funcionaSemNenhumDado() {
        List<PrioridadeArea> r = calculadora.calcular(
                new EntradaPrioridades(Collections.emptyMap(), Collections.emptyMap(), null, null, Collections.emptyMap(), null));

        assertEquals(5, r.size());
        r.forEach(p -> {
            assertEquals(3.0, p.score());
            assertFalse(p.motivos().isEmpty());
        });
    }

    @Test
    public void resultadoVemOrdenadoDoMaiorParaOMenorScore() {
        List<PrioridadeArea> r = calculadora.calcular(simples(Nivel.INTERMEDIARIO, 120));

        for (int i = 1; i < r.size(); i++) {
            assertTrue(r.get(i - 1).score() >= r.get(i).score());
        }
    }
}
