import com.google.gson.JsonObject;

import org.junit.Test;

import play.db.jpa.JPA;
import play.mvc.Http;
import play.test.FunctionalTest;

/** Redação: temas, autoavaliação, histórico e isolamento (portado do RedacaoApiTest do Spring). */
public class RedacaoApiTest extends FunctionalTest {

    private static String corpo(String texto, String competencias) {
        return "{\"tema\":\"Tema de teste\",\"texto\":\"" + texto + "\",\"competencias\":" + competencias + "}";
    }

    private static JsonObject obj(Http.Response r) {
        return ClienteApi.json(r).getAsJsonObject();
    }

    @Test
    public void exigeLogin() {
        assertStatus(401, new ClienteApi().get("/api/redacao"));
        assertStatus(401, new ClienteApi().get("/api/redacao/temas"));
        assertStatus(401, new ClienteApi().post("/api/redacao", corpo("x", "null")));
    }

    @Test
    public void listaOsTemasAtivosMarcadosComoExemplo() {
        final String titulo = "Tema " + Dados.unico();
        Banco.transacao(() -> {
            JPA.em().createNativeQuery("insert into tema_redacao (titulo, origem, ativo) values (?1, 'EXEMPLO', true)")
                    .setParameter(1, titulo).executeUpdate();
            JPA.em().createNativeQuery("insert into tema_redacao (titulo, origem, ativo) values (?1, 'EXEMPLO', false)")
                    .setParameter(1, titulo + " inativo").executeUpdate();
            return null;
        });

        Http.Response r = Contas.estudante().get("/api/redacao/temas");

        assertStatus(200, r);
        String texto = getContent(r);
        assertTrue(texto.contains(titulo));
        assertFalse(texto.contains(titulo + " inativo"));
        assertTrue(texto.contains("Exemplo do Nivora (não oficial)"));
    }

    @Test
    public void salvaComAutoavaliacaoESomaOTotal() {
        ClienteApi c = Contas.estudante();

        Http.Response r = c.post("/api/redacao", corpo("Um texto curto de teste.", "[160,120,120,160,200]"));

        assertStatus(201, r);
        assertEquals(760, obj(r).get("total").getAsInt());
        assertEquals(5, obj(r).get("palavras").getAsInt());
        assertEquals(1, obj(r).get("paragrafos").getAsInt());
        assertEquals(5, obj(r).getAsJsonArray("competencias").size());
        assertEquals(2, obj(r).getAsJsonArray("observacoes").size()); // poucos parágrafos e texto curto
        assertFalse(obj(r).get("criadaEm").isJsonNull());

        JsonObject h = ClienteApi.json(c.get("/api/redacao")).getAsJsonArray().get(0).getAsJsonObject();
        assertEquals(760, h.get("total").getAsInt());

        JsonObject d = obj(c.get("/api/desempenho"));
        assertEquals(1, d.get("redacoes").getAsInt());
        assertEquals(10, d.getAsJsonObject("gamificacao").get("xp").getAsInt());
        assertEquals("primeiraRedacao", d.getAsJsonObject("gamificacao").getAsJsonArray("conquistas").get(0).getAsString());
    }

    @Test
    public void autoavaliacaoEOpcional() {
        ClienteApi c = Contas.estudante();
        for (String competencias : new String[] {"null", "[]"}) {
            Http.Response r = c.post("/api/redacao", corpo("Texto sem nota.", competencias));
            assertStatus(201, r);
            assertTrue(obj(r).get("total").isJsonNull());
            assertEquals(0, obj(r).getAsJsonArray("competencias").size());
        }
        // sem o campo competencias também vale
        assertStatus(201, c.post("/api/redacao", "{\"tema\":\"T\",\"texto\":\"Texto.\"}"));
    }

    @Test
    public void rejeitaNotaForaDosNiveisTextoVazioETamanhos() {
        ClienteApi c = Contas.estudante();
        assertStatus(400, c.post("/api/redacao", corpo("Texto.", "[100,120,120,160,200]")));
        assertStatus(400, c.post("/api/redacao", corpo("Texto.", "[40,40]")));
        assertStatus(400, c.post("/api/redacao", corpo("Texto.", "[40,40,40,40,null]")));
        assertStatus(400, c.post("/api/redacao", corpo("Texto.", "[40,40,40,40,40,40]")));
        assertStatus(400, c.post("/api/redacao", corpo("   ", "null")));
        assertStatus(400, c.post("/api/redacao", "{\"texto\":\"x\"}")); // sem tema
        assertStatus(400, c.post("/api/redacao", "{\"tema\":\"" + new String(new char[301]).replace('\0', 'a')
                + "\",\"texto\":\"x\"}"));
        assertStatus(400, c.post("/api/redacao", corpo(new String(new char[8001]).replace('\0', 'a'), "null")));
        assertStatus(201, c.post("/api/redacao", corpo(new String(new char[8000]).replace('\0', 'a'), "null")));
        assertEquals(1, ClienteApi.json(c.get("/api/redacao")).getAsJsonArray().size()); // as rejeitadas não gravaram
    }

    @Test
    public void contaParagrafosEPalavrasDoTextoSalvo() {
        ClienteApi c = Contas.estudante();
        Http.Response r = c.post("/api/redacao", corpo("Um dois tres.\\n\\nQuatro cinco.\\nSeis.", "null"));
        assertStatus(201, r);
        assertEquals(6, obj(r).get("palavras").getAsInt());
        assertEquals(3, obj(r).get("paragrafos").getAsInt());
    }

    @Test
    public void ninguemLeRedacaoDeOutro() {
        ClienteApi dono = Contas.estudante();
        long id = obj(dono.post("/api/redacao", corpo("Meu texto.", "null"))).get("id").getAsLong();
        ClienteApi outro = Contas.estudante();

        assertStatus(404, outro.get("/api/redacao/" + id));
        assertStatus(200, dono.get("/api/redacao/" + id));
        assertEquals(0, ClienteApi.json(outro.get("/api/redacao")).getAsJsonArray().size());
        assertStatus(404, dono.get("/api/redacao/999999999"));
        assertStatus(400, dono.get("/api/redacao/abc"));
    }

    @Test
    public void historicoTrazOsMaisNovosPrimeiroELimitaEmVinte() {
        ClienteApi c = Contas.estudante();
        long primeira = 0, ultima = 0;
        for (int i = 0; i < 21; i++) {
            long id = obj(c.post("/api/redacao", corpo("Texto " + i + ".", "null"))).get("id").getAsLong();
            if (i == 0) primeira = id;
            ultima = id;
        }
        com.google.gson.JsonArray h = ClienteApi.json(c.get("/api/redacao")).getAsJsonArray();
        assertEquals(20, h.size());
        assertEquals(ultima, h.get(0).getAsJsonObject().get("id").getAsLong());
        assertFalse(getContent(c.get("/api/redacao")).contains("\"id\":" + primeira + ","));
    }

    @Test
    public void salvarExigeCsrf() {
        ClienteApi c = Contas.estudante();
        c.enviarCsrf = false;
        assertStatus(403, c.post("/api/redacao", corpo("Texto.", "null")));
    }
}
