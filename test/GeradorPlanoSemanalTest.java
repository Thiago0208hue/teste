
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.Test;

import calculos.*;
import models.AreaEnem;
import models.Nivel;
import java.util.Arrays;
import java.util.Collections;
import java.util.stream.Collectors;

public class GeradorPlanoSemanalTest extends Util {

    private final CalculadoraPrioridades calculadora = new CalculadoraPrioridades();
    private final GeradorPlanoSemanal gerador = new GeradorPlanoSemanal();

    /** Pesos estimados dos cursos no protótipo: matemática, natureza, redação, linguagens, humanas. */
    private static final Map<String, int[]> CURSOS = mapa(
            "direito", new int[] {2, 2, 5, 5, 5},
            "medicina", new int[] {5, 5, 4, 3, 2},
            "computacao", new int[] {5, 4, 4, 3, 2});

    private List<PrioridadeArea> prioridades(String curso, Nivel nivel, int minutos,
                                             Map<AreaEnem, DesempenhoArea> desempenho) {
        int[] p = CURSOS.get(curso);
        Map<AreaEnem, PesoArea> pesos = new EnumMap<>(AreaEnem.class);
        AreaEnem[] areas = {AreaEnem.MATEMATICA, AreaEnem.NATUREZA, AreaEnem.REDACAO,
                AreaEnem.LINGUAGENS, AreaEnem.HUMANAS};
        for (int i = 0; i < areas.length; i++) {
            pesos.put(areas[i], new PesoArea(p[i], OrigemPeso.CURSO_ESTIMADO, "estimativa de teste"));
        }
        return calculadora.calcular(new EntradaPrioridades(pesos, Collections.emptyMap(), nivel, minutos, desempenho, null));
    }

    private PlanoSemanal plano(String curso, int minutos) {
        return gerador.gerar(prioridades(curso, Nivel.INTERMEDIARIO, minutos, Collections.emptyMap()), minutos, Collections.emptyMap());
    }

    private Map<String, Integer> blocosPorArea(PlanoSemanal plano) {
        Map<String, Integer> contagem = new HashMap<>();
        plano.dias().forEach(d -> d.blocos().stream()
                .filter(b -> b.tipo() == TipoBloco.ESTUDO)
                .forEach(b -> contagem.merge(b.area(), 1, Integer::sum)));
        return contagem;
    }

    /** As regras que valem para qualquer perfil. */
    private void verificarRegras(PlanoSemanal plano, List<PrioridadeArea> prioridades, int minutos) {
        assertEquals(6, plano.dias().size());
        for (DiaPlano dia : plano.dias()) {
            List<BlocoPlano> estudo = dia.blocos().stream().filter(b -> b.tipo() == TipoBloco.ESTUDO).collect(Collectors.toList());
            assertEquals(dia.dia(), 2, estudo.size());
            Set<String> areasDoDia = new HashSet<>();
            estudo.forEach(b -> areasDoDia.add(b.area()));
            assertEquals("área repetida em " + dia.dia(), 2, areasDoDia.size());
            assertEquals("soma de " + dia.dia(), minutos, dia.blocos().stream().mapToInt(BlocoPlano::minutos).sum());
            dia.blocos().forEach(b -> assertTrue(b.minutos() > 0));
            boolean temRevisao = dia.blocos().stream().anyMatch(b -> b.tipo() == TipoBloco.REVISAO);
            assertEquals(minutos >= 60, temRevisao);
        }
        Map<String, Integer> contagem = blocosPorArea(plano);
        for (PrioridadeArea p : prioridades) {
            int vezes = contagem.getOrDefault(p.area(), 0);
            assertTrue(p.area() + " sumiu da semana", vezes >= 1);
            if (p.nivel() == NivelPrioridade.ALTA) {
                assertTrue(p.area() + " é prioridade alta e apareceu só " + vezes + " vez", vezes >= 2);
            }
        }
        assertEquals(minutos * 6 - plano.dias().stream().flatMap(d -> d.blocos().stream())
                .filter(b -> b.tipo() == TipoBloco.REVISAO).mapToInt(BlocoPlano::minutos).sum(),
                plano.minutosPorArea().values().stream().mapToInt(Integer::intValue).sum());
    }

    @Test
    public void direitoNaoRepeteMateriaNoDiaENaoExcluiMatematicaENatureza() {
        PlanoSemanal plano = plano("direito", 120);
        verificarRegras(plano, prioridades("direito", Nivel.INTERMEDIARIO, 120, Collections.emptyMap()), 120);

        Map<String, Integer> contagem = blocosPorArea(plano);
        assertTrue(contagem.get("matematica") >= 1);
        assertTrue(contagem.get("natureza") >= 1);
        assertTrue(contagem.get("redacao") > contagem.get("matematica"));
    }

    @Test
    public void medicinaDaMaisBlocosParaMatematicaENatureza() {
        PlanoSemanal plano = plano("medicina", 120);
        verificarRegras(plano, prioridades("medicina", Nivel.INTERMEDIARIO, 120, Collections.emptyMap()), 120);

        Map<String, Integer> contagem = blocosPorArea(plano);
        assertTrue(contagem.get("matematica") > contagem.get("humanas"));
        assertTrue(contagem.get("natureza") > contagem.get("humanas"));
    }

    @Test
    public void computacaoRespeitaAsRegras() {
        PlanoSemanal plano = plano("computacao", 120);
        verificarRegras(plano, prioridades("computacao", Nivel.INTERMEDIARIO, 120, Collections.emptyMap()), 120);

        assertTrue(blocosPorArea(plano).get("matematica") >= 2);
    }

    @Test
    public void somaDosBlocosEhSempreOTempoDisponivel() {
        for (String curso : CURSOS.keySet()) {
            for (int minutos : new int[] {15, 30, 45, 55, 60, 65, 90, 120, 180, 240, 300, 720}) {
                List<PrioridadeArea> prioridades = prioridades(curso, Nivel.INTERMEDIARIO, minutos, Collections.emptyMap());
                verificarRegras(gerador.gerar(prioridades, minutos, Collections.emptyMap()), prioridades, minutos);
            }
        }
    }

    @Test
    public void todosOsNiveisEPrioridadesAltasGeramPlanosValidos() {
        for (Nivel nivel : Nivel.values()) {
            for (String curso : CURSOS.keySet()) {
                List<PrioridadeArea> prioridades = prioridades(curso, nivel, 120, Collections.emptyMap());
                verificarRegras(gerador.gerar(prioridades, 120, Collections.emptyMap()), prioridades, 120);
            }
        }
    }

    @Test
    public void desempenhoBaixoAumentaOsBlocosDaAreaFraca() {
        int antes = blocosPorArea(plano("direito", 120)).get("matematica");

        List<PrioridadeArea> comDesempenho = prioridades("direito", Nivel.INTERMEDIARIO, 120,
                mapa(AreaEnem.MATEMATICA, new DesempenhoArea(10, 3)));
        PlanoSemanal depois = gerador.gerar(comDesempenho, 120, Collections.emptyMap());
        verificarRegras(depois, comDesempenho, 120);

        assertTrue(blocosPorArea(depois).get("matematica") > antes);
        assertTrue(depois.minutosPorArea().get("matematica") > plano("direito", 120).minutosPorArea().get("matematica"));
    }

    @Test
    public void dificuldadesViramFocoNosBlocosDaArea() {
        List<PrioridadeArea> prioridades = prioridades("direito", Nivel.INTERMEDIARIO, 120, Collections.emptyMap());
        PlanoSemanal plano = gerador.gerar(prioridades, 120, mapa("matematica", Arrays.asList("Matemática")));

        plano.dias().stream().flatMap(d -> d.blocos().stream())
                .filter(b -> "matematica".equals(b.area()))
                .forEach(b -> assertEquals(Arrays.asList("Matemática"), b.foco()));
        plano.dias().stream().flatMap(d -> d.blocos().stream())
                .filter(b -> "redacao".equals(b.area()))
                .forEach(b -> assertTrue(b.foco().isEmpty()));
    }

    @Test
    public void blocoPrincipalVemPrimeiroEEhOMaior() {
        PlanoSemanal plano = plano("medicina", 120);

        for (DiaPlano dia : plano.dias()) {
            assertTrue(dia.blocos().get(0).minutos() > dia.blocos().get(1).minutos());
            assertEquals(TipoBloco.REVISAO, dia.blocos().get(2).tipo());
        }
    }

    @Test
    public void mesmoPerfilGeraSempreOMesmoPlano() {
        assertEquals(plano("medicina", 120), plano("medicina", 120));
    }

    @Test
    public void perfisDiferentesGeramPlanosDiferentes() {
        assertNotEquals(plano("direito", 120).minutosPorArea(), plano("medicina", 120).minutosPorArea());
    }
}
