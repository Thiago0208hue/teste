import com.google.gson.JsonObject;

import org.junit.Test;

import models.AreaEnem;
import play.db.jpa.JPA;
import play.mvc.Http;
import play.test.FunctionalTest;

/** Resumo de desempenho, sequência de dias, XP e conquistas (portado do DesempenhoApiTest do Spring). */
public class DesempenhoApiTest extends FunctionalTest {

    private static JsonObject obj(Http.Response r) {
        return ClienteApi.json(r).getAsJsonObject();
    }

    private static void responder(ClienteApi c, Long questao, String letra) {
        assertStatus(200, c.post("/api/questoes/" + questao + "/responder", "{\"letra\":\"" + letra + "\"}"));
    }

    /** Move as respostas (da mais antiga para a mais nova, na ordem do id) para "N dias atrás". */
    private static void recuar(final String email, final int... diasAtras) {
        Banco.transacao(() -> {
            @SuppressWarnings("unchecked")
            java.util.List<Number> ids = JPA.em().createNativeQuery("select r.id from resposta_questao r"
                    + " join usuario u on u.id = r.usuario_id where u.email = ?1 order by r.id")
                    .setParameter(1, email).getResultList();
            for (int i = 0; i < diasAtras.length; i++) {
                JPA.em().createNativeQuery("update resposta_questao set respondida_em = ?1 where id = ?2")
                        .setParameter(1, java.sql.Timestamp.valueOf(java.time.LocalDateTime.now().minusDays(diasAtras[i])))
                        .setParameter(2, ids.get(i).longValue()).executeUpdate();
            }
            return null;
        });
    }

    private static String emailDe(ClienteApi c) {
        return ClienteApi.campo(c.get("/api/auth/me"), "email");
    }

    @Test
    public void exigeLogin() {
        assertStatus(401, new ClienteApi().get("/api/desempenho"));
    }

    @Test
    public void semRespostasTudoZerado() {
        JsonObject d = obj(Contas.estudante().get("/api/desempenho"));
        assertEquals(0, d.get("respondidas").getAsInt());
        assertEquals(0, d.get("acertos").getAsInt());
        assertEquals(0, d.get("percentual").getAsInt());
        assertEquals(0, d.get("sequenciaDias").getAsInt());
        assertEquals(0, d.get("redacoes").getAsInt());
        assertEquals(1, d.getAsJsonObject("gamificacao").get("nivel").getAsInt());
        assertEquals(0, d.getAsJsonArray("ultimosDias").size());
        assertTrue(d.get("assuntoMaisFraco").isJsonNull());
    }

    @Test
    public void respostasGravadasViramDesempenhoXpESequencia() {
        String assunto = "dsp-" + Dados.unico();
        Long q1 = Dados.novaQuestao(AreaEnem.MATEMATICA, assunto, "A");
        Long q2 = Dados.novaQuestao(AreaEnem.HUMANAS, assunto, "A");
        ClienteApi c = Contas.estudante();
        responder(c, q1, "A");
        responder(c, q2, "B");

        JsonObject d = obj(c.get("/api/desempenho"));

        assertEquals(2, d.get("respondidas").getAsInt());
        assertEquals(1, d.get("acertos").getAsInt());
        assertEquals(50, d.get("percentual").getAsInt());
        assertEquals(1, d.get("sequenciaDias").getAsInt());
        assertEquals(5, d.getAsJsonObject("gamificacao").get("xp").getAsInt());
        assertEquals(1, d.getAsJsonArray("ultimosDias").size());
        assertEquals(2, d.getAsJsonArray("porArea").size());
        // ordem do enum: MATEMATICA antes de HUMANAS
        assertEquals("MATEMATICA", d.getAsJsonArray("porArea").get(0).getAsJsonObject().get("area").getAsString());
        assertEquals("Matemática", d.getAsJsonArray("porArea").get(0).getAsJsonObject().get("rotulo").getAsString());
    }

    @Test
    public void xpNaoInflaRepetindoAMesmaQuestao() {
        Long q = Dados.novaQuestao(AreaEnem.MATEMATICA, "xp-" + Dados.unico(), "A");
        ClienteApi c = Contas.estudante();
        responder(c, q, "A");
        responder(c, q, "A");
        responder(c, q, "A");

        JsonObject d = obj(c.get("/api/desempenho"));

        assertEquals(3, d.get("respondidas").getAsInt());
        assertEquals(5, d.getAsJsonObject("gamificacao").get("xp").getAsInt());
    }

    @Test
    public void sequenciaContaDiasSeguidosEUltimosDiasSoMostraDuasSemanas() {
        String assunto = "seq-" + Dados.unico();
        ClienteApi c = Contas.estudante();
        for (int i = 0; i < 4; i++) {
            responder(c, Dados.novaQuestao(AreaEnem.MATEMATICA, assunto, "A"), "A");
        }
        // hoje, ontem, anteontem e há 30 dias
        recuar(emailDe(c), 30, 2, 1, 0);

        JsonObject d = obj(c.get("/api/desempenho"));

        assertEquals(4, d.get("respondidas").getAsInt());
        assertEquals(3, d.get("sequenciaDias").getAsInt());
        assertEquals(3, d.getAsJsonArray("ultimosDias").size()); // o de 30 dias fica de fora do gráfico
        String primeiro = d.getAsJsonArray("ultimosDias").get(0).getAsJsonObject().get("data").getAsString();
        String ultimo = d.getAsJsonArray("ultimosDias").get(2).getAsJsonObject().get("data").getAsString();
        assertTrue(primeiro.compareTo(ultimo) < 0); // do mais antigo para o mais novo
    }

    @Test
    public void sequenciaDeOntemAindaValeMasDeAnteontemJaQuebrou() {
        String assunto = "ont-" + Dados.unico();
        ClienteApi c = Contas.estudante();
        responder(c, Dados.novaQuestao(AreaEnem.MATEMATICA, assunto, "A"), "A");
        responder(c, Dados.novaQuestao(AreaEnem.MATEMATICA, assunto, "A"), "A");
        recuar(emailDe(c), 2, 1);
        assertEquals(2, obj(c.get("/api/desempenho")).get("sequenciaDias").getAsInt());

        ClienteApi d2 = Contas.estudante();
        responder(d2, Dados.novaQuestao(AreaEnem.MATEMATICA, assunto, "A"), "A");
        recuar(emailDe(d2), 2);
        assertEquals(0, obj(d2.get("/api/desempenho")).get("sequenciaDias").getAsInt());
    }

    @Test
    public void apontaOAssuntoMaisFracoSoComRespostasSuficientes() {
        String fraco = "fraco-" + Dados.unico();
        String forte = "forte-" + Dados.unico();
        ClienteApi c = Contas.estudante();
        for (int i = 0; i < 3; i++) {
            responder(c, Dados.novaQuestao(AreaEnem.MATEMATICA, fraco, "A"), i == 0 ? "A" : "B"); // 1 de 3
        }
        for (int i = 0; i < 3; i++) {
            responder(c, Dados.novaQuestao(AreaEnem.MATEMATICA, forte, "A"), "A"); // 3 de 3
        }
        responder(c, Dados.novaQuestao(AreaEnem.MATEMATICA, "poucas-" + Dados.unico(), "A"), "B"); // 0 de 1: pouco

        JsonObject d = obj(c.get("/api/desempenho"));

        JsonObject f = d.getAsJsonObject("assuntoMaisFraco");
        assertEquals(fraco, f.get("assunto").getAsString());
        assertEquals(3, f.get("respondidas").getAsInt());
        assertEquals(33, f.get("percentual").getAsInt());
    }

    @Test
    public void desempenhoDeUmEstudanteNaoApareceParaOutro() {
        Long q = Dados.novaQuestao(AreaEnem.MATEMATICA, "iso-" + Dados.unico(), "A");
        ClienteApi a = Contas.estudante();
        responder(a, q, "A");
        assertEquals(1, obj(a.get("/api/desempenho")).get("respondidas").getAsInt());
        assertEquals(0, obj(Contas.estudante().get("/api/desempenho")).get("respondidas").getAsInt());
    }

    @Test
    public void desempenhoAlimentaAPersonalizacao() {
        // o mesmo dado gravado pelas respostas é o que as prioridades usam (DesempenhoService.porArea)
        Long q = Dados.novaQuestao(AreaEnem.NATUREZA, "pers-" + Dados.unico(), "A");
        ClienteApi c = Contas.estudante();
        responder(c, q, "B");
        java.util.Map<String, calculos.DesempenhoArea> mapa = Banco.transacao(
                () -> services.DesempenhoService.porArea(emailDe(c)));
        assertEquals(1, mapa.get("natureza").respondidas());
        assertEquals(0, mapa.get("natureza").acertos());
    }
}
