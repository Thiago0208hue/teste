import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import org.junit.Test;

import play.mvc.Http;
import play.test.FunctionalTest;

/** Perfil, catálogo, personalização e plano pela API (portado do AutenticacaoTest e do Personalizacao/Plano do Spring). */
public class PerfilApiTest extends FunctionalTest {

    private static final String SENHA = "senha-segura-1";

    private ClienteApi logado() {
        String email = Dados.novoEmail();
        ClienteApi c = new ClienteApi();
        assertStatus(201, c.post("/api/auth/cadastro",
                "{\"nome\":\"Ana\",\"email\":\"" + email + "\",\"senha\":\"" + SENHA + "\"}"));
        assertStatus(200, c.post("/api/auth/login", "{\"email\":\"" + email + "\",\"senha\":\"" + SENHA + "\"}"));
        return c;
    }

    private static JsonObject objeto(Http.Response r) {
        return ClienteApi.json(r).getAsJsonObject();
    }

    private static String perfilJson(String curso, String inst, int minutos) {
        return "{\"cursoCodigo\":\"" + curso + "\",\"instituicaoSigla\":\"" + inst + "\",\"nivel\":\"INICIANTE\","
                + "\"formaIngresso\":\"SISU\",\"meta\":\"Passar no curso desejado\",\"minutosDiarios\":" + minutos + ","
                + "\"dificuldades\":[\"Matemática\",\"Física\"],\"onboardingConcluido\":true}";
    }

    @Test
    public void perfilNovoNaoTemOnboardingConcluido() {
        Http.Response r = logado().get("/api/perfil");
        assertStatus(200, r);
        assertFalse(objeto(r).get("onboardingConcluido").getAsBoolean());
        assertTrue(objeto(r).get("cursoCodigo").isJsonNull());
    }

    @Test
    public void usuarioLogadoLeEAtualizaOProprioPerfil() {
        String curso = Dados.cursoMedicina();
        String inst = Dados.novaInstituicao();
        ClienteApi c = logado();

        Http.Response r = c.put("/api/perfil", perfilJson(curso, inst, 120));

        assertStatus(200, r);
        JsonObject p = objeto(r);
        assertEquals(curso, p.get("cursoCodigo").getAsString());
        assertEquals(inst, p.get("instituicaoSigla").getAsString());
        assertEquals("SISU", p.get("formaIngresso").getAsString());
        assertEquals("Passar no curso desejado", p.get("meta").getAsString());
        assertEquals("INICIANTE", p.get("nivel").getAsString());
        assertEquals(2, p.getAsJsonArray("dificuldades").size());
        assertTrue(p.get("onboardingConcluido").getAsBoolean());
        // gravou de verdade: uma nova leitura devolve o mesmo
        assertEquals(curso, objeto(c.get("/api/perfil")).get("cursoCodigo").getAsString());
    }

    @Test
    public void atualizarComCorpoVazioLimpaOsCamposEnviadosComoNulos() {
        ClienteApi c = logado();
        c.put("/api/perfil", perfilJson(Dados.cursoDireito(), Dados.novaInstituicao(), 90));
        Http.Response r = c.put("/api/perfil", "{}");
        assertStatus(200, r);
        assertTrue(objeto(r).get("cursoCodigo").isJsonNull());
        assertEquals(0, objeto(r).getAsJsonArray("dificuldades").size());
        assertTrue(objeto(r).get("onboardingConcluido").getAsBoolean()); // não enviado: mantém o valor anterior
    }

    @Test
    public void cursoOuInstituicaoInexistenteRetorna404ENaoAlteraOPerfil() {
        String curso = Dados.cursoDireito();
        String inst = Dados.novaInstituicao();
        ClienteApi c = logado();
        c.put("/api/perfil", perfilJson(curso, inst, 100));

        assertStatus(404, c.put("/api/perfil", "{\"cursoCodigo\":\"nao-existe\"}"));
        assertStatus(404, c.put("/api/perfil", "{\"cursoCodigo\":\"" + curso + "\",\"instituicaoSigla\":\"nao-existe\"}"));
        assertEquals(100, objeto(c.get("/api/perfil")).get("minutosDiarios").getAsInt());
        assertEquals(curso, objeto(c.get("/api/perfil")).get("cursoCodigo").getAsString());
    }

    @Test
    public void camposInvalidosRetornam400ComOsCampos() {
        ClienteApi c = logado();
        Http.Response r = c.put("/api/perfil",
                "{\"minutosDiarios\":5,\"nivel\":\"MESTRE\",\"notaPretendida\":2000,"
                + "\"dificuldades\":[\"a\",\"b\",\"c\",\"d\",\"e\",\"f\",\"g\",\"h\",\"i\",\"j\",\"k\",\"l\",\"m\"]}");
        assertStatus(400, r);
        JsonObject campos = objeto(r).getAsJsonObject("campos");
        assertNotNull(campos.get("minutosDiarios"));
        assertNotNull(campos.get("nivel"));
        assertNotNull(campos.get("notaPretendida"));
        assertNotNull(campos.get("dificuldades"));
    }

    @Test
    public void nivelEmMinusculasOuTipoErradoNaoQuebra() {
        ClienteApi c = logado();
        assertStatus(400, c.put("/api/perfil", "{\"minutosDiarios\":\"muitos\"}"));
        assertStatus(415, c.postTipo("/api/auth/login", "x", "text/plain"));
    }

    @Test
    public void umEstudanteNaoAlteraOPerfilDeOutro() {
        String curso = Dados.cursoDireito();
        ClienteApi a = logado();
        ClienteApi b = logado();
        a.put("/api/perfil", perfilJson(curso, Dados.novaInstituicao(), 200));
        assertTrue(objeto(b.get("/api/perfil")).get("cursoCodigo").isJsonNull());
    }

    @Test
    public void putSemTokenCsrfRetorna403() {
        ClienteApi c = logado();
        c.enviarCsrf = false;
        assertStatus(403, c.put("/api/perfil", "{}"));
    }

    @Test
    public void catalogoExigeLoginEListaCursosEInstituicoes() {
        assertStatus(401, new ClienteApi().get("/api/cursos"));
        assertStatus(401, new ClienteApi().get("/api/instituicoes"));

        String curso = Dados.cursoMedicina();
        String inst = Dados.novaInstituicao();
        ClienteApi c = logado();
        Http.Response cursos = c.get("/api/cursos");
        assertStatus(200, cursos);
        JsonObject achado = null;
        for (com.google.gson.JsonElement e : ClienteApi.json(cursos).getAsJsonArray()) {
            if (curso.equals(e.getAsJsonObject().get("codigo").getAsString())) achado = e.getAsJsonObject();
        }
        assertNotNull(achado);
        assertEquals(5, achado.getAsJsonObject("pesos").get("matematica").getAsInt());
        assertEquals(2, achado.getAsJsonObject("pesos").get("humanas").getAsInt());
        assertEquals(5, achado.getAsJsonObject("pesos").entrySet().size());
        assertTrue(achado.get("pesosEstimados").getAsBoolean());

        JsonArray insts = ClienteApi.json(c.get("/api/instituicoes")).getAsJsonArray();
        boolean achou = false;
        for (com.google.gson.JsonElement e : insts) achou |= inst.equals(e.getAsJsonObject().get("sigla").getAsString());
        assertTrue(achou);
    }

    @Test
    public void personalizacaoSemOnboardingRetorna409EIgnoraDesempenhoDoNavegador() {
        ClienteApi c = logado();
        Http.Response r = c.post("/api/personalizacao/prioridades",
                "{\"desempenho\":{\"matematica\":{\"respondidas\":1000,\"acertos\":1000}}}");
        assertStatus(409, r); // sem onboarding, em vez de aceitar o desempenho falso
        assertEquals("Conclua o onboarding para receber recomendações.", ClienteApi.campo(r, "erro"));
    }

    @Test
    public void personalizacaoDevolveCincoAreasComAvisos() {
        ClienteApi c = logado();
        c.put("/api/perfil", perfilJson(Dados.cursoDireito(), Dados.novaInstituicao(), 120));
        Http.Response r = c.post("/api/personalizacao/prioridades", null);
        assertStatus(200, r);
        assertEquals(5, objeto(r).getAsJsonArray("prioridades").size());
        JsonObject primeira = objeto(r).getAsJsonArray("prioridades").get(0).getAsJsonObject();
        assertNotNull(primeira.get("area"));
        assertNotNull(primeira.get("origemPeso"));
        assertTrue(objeto(r).getAsJsonArray("avisos").size() >= 1);
        assertTrue(objeto(r).get("notaCorte").isJsonNull());
    }

    @Test
    public void planoSemanalExigeLoginEDevolveSeisDias() {
        assertStatus(401, new ClienteApi().post("/api/plano/semanal", null));

        ClienteApi c = logado();
        assertStatus(409, c.post("/api/plano/semanal", null)); // sem onboarding
        c.put("/api/perfil", perfilJson(Dados.cursoDireito(), Dados.novaInstituicao(), 120));

        Http.Response r = c.post("/api/plano/semanal",
                "{\"desempenho\":{\"matematica\":{\"respondidas\":10,\"acertos\":3}}}");
        assertStatus(200, r);
        assertEquals(6, objeto(r).getAsJsonArray("dias").size());
        assertEquals(120, objeto(r).get("minutosPorDia").getAsInt());
        assertEquals(5, objeto(r).getAsJsonObject("minutosPorArea").entrySet().size());
        // o bloco de revisão não tem área nem prioridade (null no JSON)
        JsonObject dia = objeto(r).getAsJsonArray("dias").get(0).getAsJsonObject();
        boolean achouRevisao = false;
        for (com.google.gson.JsonElement b : dia.getAsJsonArray("blocos")) {
            if ("REVISAO".equals(b.getAsJsonObject().get("tipo").getAsString())) {
                achouRevisao = true;
                assertTrue(b.getAsJsonObject().get("area").isJsonNull());
            }
        }
        assertTrue(achouRevisao);
    }
}
