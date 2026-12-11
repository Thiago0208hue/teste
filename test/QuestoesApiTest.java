import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import org.junit.Test;

import models.AreaEnem;
import play.mvc.Http;
import play.test.FunctionalTest;

/** Catálogo, prática e revisão de questões (portado do QuestoesApiTest do Spring). */
public class QuestoesApiTest extends FunctionalTest {

    private static JsonArray lista(Http.Response r) {
        return ClienteApi.json(r).getAsJsonArray();
    }

    private static String resposta(String letra) {
        return "{\"letra\":\"" + letra + "\"}";
    }

    private static String pratica(String assunto, int quantidade) {
        return "{\"assunto\":\"" + assunto + "\",\"quantidade\":" + quantidade + "}";
    }

    @Test
    public void catalogoExigeLoginEListaAsQuestoesAtivas() {
        assertStatus(401, new ClienteApi().get("/api/questoes/catalogo"));

        String assunto = "cat-" + Dados.unico();
        Dados.novaQuestao(AreaEnem.HUMANAS, assunto, "A");
        Dados.novaQuestao(AreaEnem.HUMANAS, assunto, "B");
        Http.Response r = Contas.estudante().get("/api/questoes/catalogo");

        assertStatus(200, r);
        boolean achou = false;
        for (int i = 0; i < lista(r).size(); i++) {
            JsonObject item = lista(r).get(i).getAsJsonObject();
            if (assunto.equals(item.get("assunto").getAsString())) {
                achou = true;
                assertEquals("HUMANAS", item.get("area").getAsString());
                assertEquals(2, item.get("quantidade").getAsInt());
            }
        }
        assertTrue("o assunto novo deveria estar no catálogo", achou);
    }

    @Test
    public void praticaNaoRevelaOGabarito() {
        String assunto = "pra-" + Dados.unico();
        Dados.novaQuestao(AreaEnem.MATEMATICA, assunto, "C");
        Http.Response r = Contas.estudante().post("/api/questoes/praticar", pratica(assunto, 5));

        assertStatus(200, r);
        assertEquals(1, lista(r).size());
        String texto = getContent(r);
        assertFalse(texto, texto.contains("correta"));
        assertFalse(texto, texto.contains("resolucao"));
        JsonObject q = lista(r).get(0).getAsJsonObject();
        assertEquals(4, q.getAsJsonArray("alternativas").size());
        assertEquals("Questão autoral", q.get("origem").getAsString());
    }

    @Test
    public void praticaRespeitaAQuantidadeEOsFiltros() {
        String assunto = "fil-" + Dados.unico();
        for (int i = 0; i < 4; i++) Dados.novaQuestao(AreaEnem.NATUREZA, assunto, "A");
        Dados.novaQuestao(AreaEnem.NATUREZA, "outro-" + Dados.unico(), "A");
        ClienteApi c = Contas.estudante();

        assertEquals(3, lista(c.post("/api/questoes/praticar", pratica(assunto, 3))).size());
        assertEquals(4, lista(c.post("/api/questoes/praticar", pratica(assunto, 50))).size());
        assertEquals(0, lista(c.post("/api/questoes/praticar", pratica("nao-existe-" + Dados.unico(), 5))).size());
    }

    @Test
    public void praticaValidaOsParametros() {
        ClienteApi c = Contas.estudante();
        Http.Response r = c.post("/api/questoes/praticar", "{\"quantidade\":0}");
        assertStatus(400, r);
        assertNotNull(ClienteApi.json(r).getAsJsonObject().getAsJsonObject("campos").get("quantidade"));
        assertStatus(400, c.post("/api/questoes/praticar", "{\"quantidade\":51}"));
        assertStatus(400, c.post("/api/questoes/praticar", "{\"area\":\"ASTROLOGIA\"}"));
        assertStatus(400, c.post("/api/questoes/praticar", "{\"dificuldade\":\"IMPOSSIVEL\"}"));
        assertStatus(400, c.post("/api/questoes/praticar", "isto nao e json"));
        assertStatus(401, new ClienteApi().post("/api/questoes/praticar", "{}"));
    }

    @Test
    public void praticaNaoRepeteEnquantoHaQuestoesNovas() {
        String assunto = "rep-" + Dados.unico();
        Long a = Dados.novaQuestao(AreaEnem.LINGUAGENS, assunto, "A");
        Long b = Dados.novaQuestao(AreaEnem.LINGUAGENS, assunto, "A");
        Long c3 = Dados.novaQuestao(AreaEnem.LINGUAGENS, assunto, "A");
        ClienteApi c = Contas.estudante();

        JsonArray duas = lista(c.post("/api/questoes/praticar", pratica(assunto, 2)));
        for (int i = 0; i < duas.size(); i++) {
            long id = duas.get(i).getAsJsonObject().get("id").getAsLong();
            assertStatus(200, c.post("/api/questoes/" + id + "/responder", resposta("A")));
        }
        JsonArray resto = lista(c.post("/api/questoes/praticar", pratica(assunto, 1)));

        assertEquals(1, resto.size());
        long restante = resto.get(0).getAsJsonObject().get("id").getAsLong();
        long respondida1 = duas.get(0).getAsJsonObject().get("id").getAsLong();
        long respondida2 = duas.get(1).getAsJsonObject().get("id").getAsLong();
        assertTrue(restante != respondida1 && restante != respondida2);
        assertTrue(restante == a || restante == b || restante == c3);
    }

    @Test
    public void responderCorrigeEGravaAResposta() {
        String assunto = "res-" + Dados.unico();
        Long id = Dados.novaQuestao(AreaEnem.MATEMATICA, assunto, "C");
        ClienteApi c = Contas.estudante();
        long antes = Dados.respostasGravadas();

        Http.Response certa = c.post("/api/questoes/" + id + "/responder", resposta("C"));
        Http.Response errada = c.post("/api/questoes/" + id + "/responder", resposta("a")); // minúscula é aceita

        assertStatus(200, certa);
        assertTrue(ClienteApi.json(certa).getAsJsonObject().get("acertou").getAsBoolean());
        assertEquals("C", ClienteApi.campo(certa, "letraCorreta"));
        assertEquals("Resolução " + assunto, ClienteApi.campo(certa, "resolucao"));
        assertStatus(200, errada);
        assertFalse(ClienteApi.json(errada).getAsJsonObject().get("acertou").getAsBoolean());
        assertEquals("A", ClienteApi.campo(errada, "letraEscolhida"));
        assertEquals(antes + 2, Dados.respostasGravadas());
    }

    @Test
    public void responderRejeitaEntradasInvalidas() {
        Long id = Dados.novaQuestao(AreaEnem.MATEMATICA, "inv-" + Dados.unico(), "A");
        ClienteApi c = Contas.estudante();
        long antes = Dados.respostasGravadas();

        assertStatus(400, c.post("/api/questoes/" + id + "/responder", resposta("Z")));
        assertStatus(400, c.post("/api/questoes/" + id + "/responder", resposta("E"))); // a questão só tem A-D
        assertStatus(400, c.post("/api/questoes/" + id + "/responder", "{}"));
        assertStatus(400, c.post("/api/questoes/abc/responder", resposta("A")));
        assertStatus(404, c.post("/api/questoes/999999999/responder", resposta("A")));
        assertStatus(401, new ClienteApi().post("/api/questoes/" + id + "/responder", resposta("A")));
        assertEquals(antes, Dados.respostasGravadas());
    }

    @Test
    public void responderExigeTokenCsrf() {
        Long id = Dados.novaQuestao(AreaEnem.MATEMATICA, "csrf-" + Dados.unico(), "A");
        ClienteApi c = Contas.estudante();
        c.enviarCsrf = false;
        assertStatus(403, c.post("/api/questoes/" + id + "/responder", resposta("A")));
    }

    @Test
    public void revisaoMostraSoOQueFoiErradoNaUltimaResposta() {
        String assunto = "rev-" + Dados.unico();
        Long errada = Dados.novaQuestao(AreaEnem.HUMANAS, assunto, "A");
        Long corrigida = Dados.novaQuestao(AreaEnem.HUMANAS, assunto, "A");
        Long certa = Dados.novaQuestao(AreaEnem.HUMANAS, assunto, "A");
        ClienteApi c = Contas.estudante();

        c.post("/api/questoes/" + errada + "/responder", resposta("B"));
        c.post("/api/questoes/" + corrigida + "/responder", resposta("B"));
        c.post("/api/questoes/" + corrigida + "/responder", resposta("A")); // acertou depois: sai da revisão
        c.post("/api/questoes/" + certa + "/responder", resposta("A"));
        Http.Response r = c.get("/api/questoes/revisao");

        assertStatus(200, r);
        assertEquals(1, lista(r).size());
        JsonObject item = lista(r).get(0).getAsJsonObject();
        assertEquals(errada.longValue(), item.getAsJsonObject("questao").get("id").getAsLong());
        assertEquals("B", item.get("letraEscolhida").getAsString());
        assertEquals("A", item.get("letraCorreta").getAsString());
        assertFalse(item.get("respondidaEm").isJsonNull());
    }

    @Test
    public void revisaoDeUmEstudanteNaoMostraErrosDeOutro() {
        Long id = Dados.novaQuestao(AreaEnem.HUMANAS, "iso-" + Dados.unico(), "A");
        ClienteApi ana = Contas.estudante();
        ClienteApi bia = Contas.estudante();
        ana.post("/api/questoes/" + id + "/responder", resposta("B"));

        assertEquals(1, lista(ana.get("/api/questoes/revisao")).size());
        assertEquals(0, lista(bia.get("/api/questoes/revisao")).size());
        assertStatus(401, new ClienteApi().get("/api/questoes/revisao"));
    }
}
