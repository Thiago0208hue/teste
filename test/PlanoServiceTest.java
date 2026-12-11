import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import org.junit.Test;

import api.PlanoResponse;
import calculos.BlocoPlano;
import calculos.DesempenhoArea;
import calculos.DiaPlano;
import repositories.PerfilEstudoRepository;
import services.PlanoService;

/** Portado do PlanoServiceTest do Spring. */
public class PlanoServiceTest extends Util {

    private static long blocos(PlanoResponse plano, String area) {
        long n = 0;
        for (DiaPlano d : plano.dias()) {
            for (BlocoPlano b : d.blocos()) {
                if (area.equals(b.area())) n++;
            }
        }
        return n;
    }

    private static PlanoResponse gerar(final String email, final Map<String, DesempenhoArea> desempenho) {
        return Banco.transacao(() -> PlanoService.gerarSemana(email, desempenho));
    }

    @Test
    public void geraSemanaCompletaComTempoDoPerfil() {
        String email = Dados.novoPerfil(Dados.cursoDireito(), Dados.novaInstituicao(), null, 90);

        PlanoResponse plano = gerar(email, null);

        assertEquals(90, plano.minutosPorDia());
        assertEquals(6, plano.dias().size());
        for (DiaPlano d : plano.dias()) {
            int soma = 0;
            for (BlocoPlano b : d.blocos()) soma += b.minutos();
            assertEquals(90, soma);
        }
        assertEquals(5, plano.minutosPorArea().size());
        assertTrue(blocos(plano, "matematica") >= 1);
        assertTrue(blocos(plano, "natureza") >= 1);
        boolean avisoDeEstimativa = false;
        for (String a : plano.avisos()) avisoDeEstimativa |= a.contains("estimativa");
        assertTrue(avisoDeEstimativa);
    }

    @Test
    public void dificuldadesDoPerfilAparecemComoFoco() {
        final String email = Dados.novoPerfil(Dados.cursoDireito(), Dados.novaInstituicao(), null, 120);
        Banco.transacao(() -> {
            PerfilEstudoRepository.findByUsuarioEmail(email).get().getDificuldades()
                    .addAll(Arrays.asList("Matemática", "Física"));
            return null;
        });

        PlanoResponse plano = gerar(email, null);

        for (DiaPlano d : plano.dias()) {
            for (BlocoPlano b : d.blocos()) {
                if ("natureza".equals(b.area())) {
                    assertEquals(Collections.singletonList("Física"), b.foco());
                }
            }
        }
        // peso 2 + dificuldade 2 = 4: Matemática e Natureza ganham mais de um bloco
        assertTrue(blocos(plano, "matematica") >= 2);
    }

    @Test
    public void planoSeAdaptaAoDesempenho() {
        String email = Dados.novoPerfil(Dados.cursoDireito(), Dados.novaInstituicao(), null, 120);
        long antes = blocos(gerar(email, null), "matematica");

        Map<String, DesempenhoArea> desempenho = new HashMap<String, DesempenhoArea>();
        desempenho.put("matematica", new DesempenhoArea(10, 2));
        long depois = blocos(gerar(email, desempenho), "matematica");

        assertTrue(depois > antes);
    }

    @Test
    public void semOnboardingNaoGeraPlano() {
        final String email = Dados.novoPerfil(null, null, null, 120);
        assertEquals(409, Dados.statusDoErro(() -> PlanoService.gerarSemana(email, null)));
    }
}
