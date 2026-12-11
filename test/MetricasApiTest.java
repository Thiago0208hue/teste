import com.google.gson.JsonObject;

import org.junit.Test;

import models.AreaEnem;
import play.mvc.Http;
import play.test.FunctionalTest;

/** Métricas de uso (só ADMIN, só totais). */
public class MetricasApiTest extends FunctionalTest {

    private static JsonObject metricas(ClienteApi admin) {
        Http.Response r = admin.get("/api/admin/metricas");
        assertStatus(200, r);
        return ClienteApi.json(r).getAsJsonObject();
    }

    @Test
    public void soAdminVe() {
        assertStatus(401, new ClienteApi().get("/api/admin/metricas"));
        assertStatus(403, Contas.estudante().get("/api/admin/metricas"));
    }

    @Test
    public void devolveSomenteTotais() {
        ClienteApi admin = Contas.admin();
        String texto = getContent(admin.get("/api/admin/metricas"));
        for (String proibido : new String[] {"email", "nome", "senha", "hash"}) {
            assertFalse(proibido + " não deveria aparecer: " + texto, texto.toLowerCase().contains(proibido));
        }
        JsonObject m = metricas(admin);
        for (String campo : new String[] {"usuarios", "onboardingConcluido", "ativosUltimos7Dias", "questoesRespondidas",
                "percentualAcertoGeral", "simuladosFinalizados", "redacoes", "geradoEm"}) {
            assertNotNull("faltou " + campo, m.get(campo));
        }
        assertTrue(m.get("usuarios").getAsLong() >= 1);
    }

    @Test
    public void totaisAcompanhamOUsoReal() {
        ClienteApi admin = Contas.admin();
        JsonObject antes = metricas(admin);
        Dados.isolarQuestoes();
        Long q = Dados.novaQuestao(AreaEnem.MATEMATICA, "met-" + Dados.unico(), "A");
        ClienteApi aluno = Contas.estudante();
        aluno.post("/api/questoes/" + q + "/responder", "{\"letra\":\"A\"}");
        aluno.post("/api/questoes/" + q + "/responder", "{\"letra\":\"B\"}");
        aluno.post("/api/redacao", "{\"tema\":\"T\",\"texto\":\"Texto.\"}");
        long sim = ClienteApi.json(aluno.post("/api/simulados", "{\"tipo\":\"AREA\",\"area\":\"MATEMATICA\",\"quantidade\":1}"))
                .getAsJsonObject().get("id").getAsLong();
        aluno.post("/api/simulados/" + sim + "/finalizar", null);

        JsonObject depois = metricas(admin);

        assertEquals(antes.get("usuarios").getAsLong() + 1, depois.get("usuarios").getAsLong());
        assertEquals(antes.get("questoesRespondidas").getAsLong() + 2, depois.get("questoesRespondidas").getAsLong());
        assertEquals(antes.get("redacoes").getAsLong() + 1, depois.get("redacoes").getAsLong());
        assertEquals(antes.get("simuladosFinalizados").getAsLong() + 1, depois.get("simuladosFinalizados").getAsLong());
        assertTrue(depois.get("ativosUltimos7Dias").getAsLong() >= 1);
        int pct = depois.get("percentualAcertoGeral").getAsInt();
        assertTrue(pct >= 0 && pct <= 100);
    }
}
