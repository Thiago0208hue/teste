import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import org.junit.Test;

import models.AreaEnem;
import play.mvc.Http;
import play.test.FunctionalTest;

/** Simulados: criação, resposta sem gabarito, finalização e isolamento entre estudantes. */
public class SimuladosApiTest extends FunctionalTest {

    private static JsonObject objeto(Http.Response r) {
        return ClienteApi.json(r).getAsJsonObject();
    }

    private static String letra(String l) {
        return "{\"letra\":\"" + l + "\"}";
    }

    private static String areaJson(String area, int quantidade) {
        return "{\"tipo\":\"AREA\",\"area\":\"" + area + "\",\"quantidade\":" + quantidade + "}";
    }

    private static String responderUrl(long simulado, long questao) {
        return "/api/simulados/" + simulado + "/questoes/" + questao + "/responder";
    }

    private static long id(JsonObject o) {
        return o.get("id").getAsLong();
    }

    @Test
    public void simuladoPorAreaUsaSoAQuelaAreaESemGabarito() {
        Dados.isolarQuestoes();
        for (int i = 0; i < 4; i++) Dados.novaQuestao(AreaEnem.NATUREZA, "n" + i, "A");
        Dados.novaQuestao(AreaEnem.HUMANAS, "h", "A");
        ClienteApi c = Contas.estudante();

        Http.Response r = c.post("/api/simulados", areaJson("natureza", 3));

        assertStatus(201, r);
        JsonObject s = objeto(r);
        assertEquals("AREA", s.get("tipo").getAsString());
        assertEquals("NATUREZA", s.get("area").getAsString());
        assertFalse(s.get("finalizado").getAsBoolean());
        assertEquals(3, s.getAsJsonArray("questoes").size());
        assertEquals(0, s.getAsJsonArray("respondidas").size());
        for (int i = 0; i < 3; i++) {
            assertEquals("NATUREZA", s.getAsJsonArray("questoes").get(i).getAsJsonObject().get("area").getAsString());
        }
        assertFalse(getContent(r).contains("correta"));
    }

    @Test
    public void simuladoCompletoDivideIgualmenteEntreAsAreasComQuestoes() {
        Dados.isolarQuestoes();
        for (int i = 0; i < 5; i++) Dados.novaQuestao(AreaEnem.MATEMATICA, "m" + i, "A");
        for (int i = 0; i < 5; i++) Dados.novaQuestao(AreaEnem.LINGUAGENS, "l" + i, "A");
        ClienteApi c = Contas.estudante();

        Http.Response r = c.post("/api/simulados", "{\"tipo\":\"COMPLETO\",\"quantidade\":6}");

        assertStatus(201, r);
        JsonArray qs = objeto(r).getAsJsonArray("questoes");
        assertEquals(6, qs.size());
        int mat = 0, lin = 0;
        for (int i = 0; i < qs.size(); i++) {
            String area = qs.get(i).getAsJsonObject().get("area").getAsString();
            if ("MATEMATICA".equals(area)) mat++;
            if ("LINGUAGENS".equals(area)) lin++;
        }
        assertEquals(3, mat);
        assertEquals(3, lin);
    }

    @Test
    public void simuladoCompletoDaOsobraParaAsPrimeirasAreas() {
        Dados.isolarQuestoes();
        for (int i = 0; i < 5; i++) Dados.novaQuestao(AreaEnem.MATEMATICA, "m" + i, "A");
        for (int i = 0; i < 5; i++) Dados.novaQuestao(AreaEnem.HUMANAS, "h" + i, "A");
        for (int i = 0; i < 5; i++) Dados.novaQuestao(AreaEnem.LINGUAGENS, "l" + i, "A");

        JsonArray qs = objeto(Contas.estudante().post("/api/simulados", "{\"tipo\":\"COMPLETO\",\"quantidade\":10}"))
                .getAsJsonArray("questoes");

        assertEquals(10, qs.size());
        java.util.Map<String, Integer> por = new java.util.HashMap<String, Integer>();
        for (int i = 0; i < qs.size(); i++) {
            String area = qs.get(i).getAsJsonObject().get("area").getAsString();
            por.put(area, por.containsKey(area) ? por.get(area) + 1 : 1);
        }
        // ordem do enum: MATEMATICA, LINGUAGENS, HUMANAS; 10 / 3 = 3 e sobra 1 para a primeira
        assertEquals(4, por.get("MATEMATICA").intValue());
        assertEquals(3, por.get("LINGUAGENS").intValue());
        assertEquals(3, por.get("HUMANAS").intValue());
    }

    @Test
    public void naoCriaSimuladoSemQuestoes() {
        Dados.isolarQuestoes();
        ClienteApi c = Contas.estudante();
        assertStatus(409, c.post("/api/simulados", "{\"tipo\":\"COMPLETO\"}"));
        assertStatus(409, c.post("/api/simulados", areaJson("MATEMATICA", 5)));
    }

    @Test
    public void criacaoValidaOsParametros() {
        ClienteApi c = Contas.estudante();
        assertStatus(400, c.post("/api/simulados", "{}"));
        assertStatus(400, c.post("/api/simulados", "{\"tipo\":\"SURPRESA\"}"));
        assertStatus(400, c.post("/api/simulados", "{\"tipo\":\"AREA\"}")); // falta a área
        assertStatus(400, c.post("/api/simulados", "{\"tipo\":\"AREA\",\"area\":\"X\"}"));
        assertStatus(400, c.post("/api/simulados", "{\"tipo\":\"COMPLETO\",\"quantidade\":0}"));
        assertStatus(400, c.post("/api/simulados", "{\"tipo\":\"COMPLETO\",\"quantidade\":91}"));
        assertStatus(401, new ClienteApi().post("/api/simulados", "{\"tipo\":\"COMPLETO\"}"));
        assertStatus(401, new ClienteApi().get("/api/simulados"));
    }

    @Test
    public void responderNaoRevelaGabaritoEFinalizarMostraOResultado() {
        Dados.isolarQuestoes();
        Long q1 = Dados.novaQuestao(AreaEnem.MATEMATICA, "a", "A");
        Long q2 = Dados.novaQuestao(AreaEnem.MATEMATICA, "b", "B");
        Long q3 = Dados.novaQuestao(AreaEnem.MATEMATICA, "c", "C");
        ClienteApi c = Contas.estudante();
        long s = id(objeto(c.post("/api/simulados", areaJson("MATEMATICA", 3))));

        Http.Response ok = c.post(responderUrl(s, q1), letra("A"));
        Http.Response erro = c.post(responderUrl(s, q2), letra("D"));
        assertStatus(204, ok);
        assertStatus(204, erro);
        assertEquals("", getContent(ok).trim());
        assertEquals(2, objeto(c.get("/api/simulados/" + s)).getAsJsonArray("respondidas").size());

        Http.Response fim = c.post("/api/simulados/" + s + "/finalizar", null);

        assertStatus(200, fim);
        JsonObject r = objeto(fim);
        assertEquals(3, r.get("total").getAsInt());
        assertEquals(1, r.get("acertos").getAsInt());
        assertEquals(1, r.get("emBranco").getAsInt());
        JsonArray itens = r.getAsJsonArray("itens");
        assertEquals(3, itens.size());
        for (int i = 0; i < 3; i++) {
            JsonObject item = itens.get(i).getAsJsonObject();
            long qid = item.get("questaoId").getAsLong();
            if (qid == q1) {
                assertTrue(item.get("acertou").getAsBoolean());
            } else if (qid == q2) {
                assertFalse(item.get("acertou").getAsBoolean());
                assertEquals("D", item.get("letraEscolhida").getAsString());
                assertEquals("B", item.get("letraCorreta").getAsString());
            } else {
                assertEquals(q3.longValue(), qid);
                assertTrue(item.get("letraEscolhida").isJsonNull());
                assertEquals("C", item.get("letraCorreta").getAsString());
            }
        }
        assertTrue(objeto(c.get("/api/simulados/" + s)).get("finalizado").getAsBoolean());
    }

    @Test
    public void naoRespondeDuasVezesNemForaDoSimuladoNemDepoisDeFinalizar() {
        Dados.isolarQuestoes();
        Long q1 = Dados.novaQuestao(AreaEnem.MATEMATICA, "a", "A");
        Long q2 = Dados.novaQuestao(AreaEnem.MATEMATICA, "b", "A");
        Long fora = Dados.novaQuestao(AreaEnem.HUMANAS, "fora", "A");
        ClienteApi c = Contas.estudante();
        long s = id(objeto(c.post("/api/simulados", areaJson("MATEMATICA", 2))));

        assertStatus(204, c.post(responderUrl(s, q1), letra("A")));
        assertStatus(409, c.post(responderUrl(s, q1), letra("B"))); // repetida
        assertStatus(404, c.post(responderUrl(s, fora), letra("A"))); // não pertence
        assertStatus(400, c.post(responderUrl(s, q2), letra("Z")));
        assertStatus(400, c.post(responderUrl(s, q2), letra("E"))); // alternativa inexistente na questão
        assertStatus(400, c.post("/api/simulados/" + s + "/questoes/xyz/responder", letra("A")));
        assertStatus(200, c.post("/api/simulados/" + s + "/finalizar", null));
        assertStatus(409, c.post(responderUrl(s, q2), letra("A"))); // já finalizado
        // finalizar de novo não muda nada e não falha
        assertStatus(200, c.post("/api/simulados/" + s + "/finalizar", null));
    }

    @Test
    public void simuladoDeOutraPessoaParecenaoExistir() {
        Dados.isolarQuestoes();
        Long q = Dados.novaQuestao(AreaEnem.MATEMATICA, "a", "A");
        ClienteApi ana = Contas.estudante();
        ClienteApi bia = Contas.estudante();
        long s = id(objeto(ana.post("/api/simulados", areaJson("MATEMATICA", 1))));

        assertStatus(404, bia.get("/api/simulados/" + s));
        assertStatus(404, bia.post(responderUrl(s, q), letra("A")));
        assertStatus(404, bia.post("/api/simulados/" + s + "/finalizar", null));
        assertStatus(404, bia.get("/api/simulados/999999999"));
        assertStatus(400, bia.get("/api/simulados/abc"));
        assertEquals(0, ClienteApi.json(bia.get("/api/simulados")).getAsJsonArray().size());
        // e nada disso mexeu no simulado da Ana
        assertFalse(objeto(ana.get("/api/simulados/" + s)).get("finalizado").getAsBoolean());
    }

    @Test
    public void historicoListaDoMaisNovoParaOMaisAntigo() {
        Dados.isolarQuestoes();
        Dados.novaQuestao(AreaEnem.MATEMATICA, "a", "A");
        ClienteApi c = Contas.estudante();
        long primeiro = id(objeto(c.post("/api/simulados", areaJson("MATEMATICA", 1))));
        long segundo = id(objeto(c.post("/api/simulados", areaJson("MATEMATICA", 1))));
        c.post("/api/simulados/" + primeiro + "/finalizar", null);

        JsonArray h = ClienteApi.json(c.get("/api/simulados")).getAsJsonArray();

        assertEquals(2, h.size());
        assertEquals(segundo, h.get(0).getAsJsonObject().get("id").getAsLong());
        assertTrue(h.get(0).getAsJsonObject().get("finalizadoEm").isJsonNull());
        assertEquals(primeiro, h.get(1).getAsJsonObject().get("id").getAsLong());
        assertFalse(h.get(1).getAsJsonObject().get("finalizadoEm").isJsonNull());
        assertEquals(1, h.get(1).getAsJsonObject().get("total").getAsInt());
    }

    @Test
    public void praticaNaoVazaGabaritoDeQuestaoDeSimuladoAberto() {
        Dados.isolarQuestoes();
        Long q = Dados.novaQuestao(AreaEnem.MATEMATICA, "a", "A");
        ClienteApi c = Contas.estudante();
        long s = id(objeto(c.post("/api/simulados", areaJson("MATEMATICA", 1))));

        assertStatus(409, c.post("/api/questoes/" + q + "/responder", letra("B")));
        // outro estudante, sem simulado aberto com essa questão, pratica normalmente
        assertStatus(200, Contas.estudante().post("/api/questoes/" + q + "/responder", letra("B")));
        // depois de finalizar, a questão volta a poder ser praticada
        c.post("/api/simulados/" + s + "/finalizar", null);
        assertStatus(200, c.post("/api/questoes/" + q + "/responder", letra("B")));
    }

    @Test
    public void respostaDoSimuladoEntraNaRevisao() {
        Dados.isolarQuestoes();
        Long q = Dados.novaQuestao(AreaEnem.MATEMATICA, "a", "A");
        ClienteApi c = Contas.estudante();
        long s = id(objeto(c.post("/api/simulados", areaJson("MATEMATICA", 1))));
        c.post(responderUrl(s, q), letra("B"));

        assertEquals(1, ClienteApi.json(c.get("/api/questoes/revisao")).getAsJsonArray().size());
    }
}
