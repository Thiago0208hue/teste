import org.junit.Test;

import models.AreaEnem;
import play.mvc.Http;
import play.test.FunctionalTest;

/** Cadastro e desativação de questões (somente ADMIN). */
public class QuestaoAdminApiTest extends FunctionalTest {

    private static String alternativas(String... corretas) {
        StringBuilder sb = new StringBuilder("[");
        String[] letras = {"A", "B", "C", "D"};
        for (int i = 0; i < letras.length; i++) {
            boolean certa = java.util.Arrays.asList(corretas).contains(letras[i]);
            sb.append(i > 0 ? "," : "").append("{\"letra\":\"").append(letras[i]).append("\",\"texto\":\"Texto ")
                    .append(letras[i]).append("\",\"correta\":").append(certa).append("}");
        }
        return sb.append("]").toString();
    }

    private static String questao(String assunto, String origem, String ano, String fonte, String alternativas) {
        return "{\"area\":\"MATEMATICA\",\"disciplina\":\"Matemática\",\"assunto\":\"" + assunto + "\","
                + "\"dificuldade\":\"FACIL\",\"origem\":\"" + origem + "\","
                + (ano == null ? "" : "\"ano\":" + ano + ",")
                + (fonte == null ? "" : "\"fonte\":\"" + fonte + "\",")
                + "\"enunciado\":\"Quanto é 1+1?\",\"resolucao\":\"Soma simples.\",\"alternativas\":" + alternativas + "}";
    }

    @Test
    public void soAdminCadastraEDesativa() {
        String corpo = questao("adm-" + Dados.unico(), "AUTORAL", null, null, alternativas("A"));
        assertStatus(401, new ClienteApi().post("/api/admin/questoes", corpo));
        assertStatus(403, Contas.estudante().post("/api/admin/questoes", corpo));
        assertStatus(401, new ClienteApi().delete("/api/admin/questoes/1"));
        assertStatus(403, Contas.estudante().delete("/api/admin/questoes/1"));
    }

    @Test
    public void adminCadastraQuestaoQueAparecePraEstudantesSemGabarito() {
        String assunto = "novo-" + Dados.unico();
        ClienteApi admin = Contas.admin();

        Http.Response r = admin.post("/api/admin/questoes", questao(assunto, "AUTORAL", null, null, alternativas("C")));

        assertStatus(201, r);
        assertEquals(assunto, ClienteApi.campo(r, "assunto"));
        assertEquals("Questão autoral", ClienteApi.campo(r, "origem"));
        assertFalse(getContent(r).contains("correta"));
        long id = ClienteApi.json(r).getAsJsonObject().get("id").getAsLong();

        ClienteApi aluno = Contas.estudante();
        Http.Response pratica = aluno.post("/api/questoes/praticar", "{\"assunto\":\"" + assunto + "\"}");
        assertEquals(1, ClienteApi.json(pratica).getAsJsonArray().size());
        Http.Response correcao = aluno.post("/api/questoes/" + id + "/responder", "{\"letra\":\"C\"}");
        assertTrue(ClienteApi.json(correcao).getAsJsonObject().get("acertou").getAsBoolean());
    }

    @Test
    public void questaoOficialExigeAnoEFonte() {
        ClienteApi admin = Contas.admin();
        String a = "of-" + Dados.unico();
        assertStatus(400, admin.post("/api/admin/questoes", questao(a, "ENEM_OFICIAL", null, null, alternativas("A"))));
        assertStatus(400, admin.post("/api/admin/questoes", questao(a, "ENEM_OFICIAL", "2022", null, alternativas("A"))));
        assertStatus(400, admin.post("/api/admin/questoes", questao(a, "ENEM_OFICIAL", "2022", "  ", alternativas("A"))));
        Http.Response ok = admin.post("/api/admin/questoes",
                questao(a, "ENEM_OFICIAL", "2022", "Caderno azul, questão 91", alternativas("A")));
        assertStatus(201, ok);
        assertEquals("ENEM oficial", ClienteApi.campo(ok, "origem"));
    }

    @Test
    public void exigeExatamenteUmaAlternativaCorretaESemLetraRepetida() {
        ClienteApi admin = Contas.admin();
        String a = "alt-" + Dados.unico();
        assertStatus(400, admin.post("/api/admin/questoes", questao(a, "AUTORAL", null, null, alternativas())));
        assertStatus(400, admin.post("/api/admin/questoes", questao(a, "AUTORAL", null, null, alternativas("A", "B"))));
        String repetida = "[{\"letra\":\"A\",\"texto\":\"x\",\"correta\":true},{\"letra\":\"A\",\"texto\":\"y\",\"correta\":false}]";
        Http.Response r = admin.post("/api/admin/questoes", questao(a, "AUTORAL", null, null, repetida));
        assertStatus(400, r);
        assertTrue(getContent(r), getContent(r).contains("repetida"));
    }

    @Test
    public void validaOsCampos() {
        ClienteApi admin = Contas.admin();
        Http.Response r = admin.post("/api/admin/questoes", "{\"alternativas\":[]}");
        assertStatus(400, r);
        com.google.gson.JsonObject campos = ClienteApi.json(r).getAsJsonObject().getAsJsonObject("campos");
        for (String nome : new String[] {"area", "disciplina", "assunto", "origem", "enunciado", "alternativas"}) {
            assertNotNull("faltou erro para " + nome, campos.get(nome));
        }
        assertStatus(400, admin.post("/api/admin/questoes", questao("x", "INVENTADA", null, null, alternativas("A"))));
        String letraMinuscula = "[{\"letra\":\"a\",\"texto\":\"x\",\"correta\":true},{\"letra\":\"B\",\"texto\":\"y\",\"correta\":false}]";
        assertStatus(400, admin.post("/api/admin/questoes", questao("x", "AUTORAL", null, null, letraMinuscula)));
        String umaSo = "[{\"letra\":\"A\",\"texto\":\"x\",\"correta\":true}]";
        assertStatus(400, admin.post("/api/admin/questoes", questao("x", "AUTORAL", null, null, umaSo)));
        assertStatus(400, admin.post("/api/admin/questoes", questao("x", "AUTORAL", "1900", null, alternativas("A"))));
        assertStatus(400, admin.post("/api/admin/questoes",
                questao("x", "AUTORAL", null, null, alternativas("A")).replace("\"MATEMATICA\"", "\"ASTROLOGIA\"")));
    }

    @Test
    public void desativarNaoApagaOHistoricoEEscondeAQuestao() {
        String assunto = "des-" + Dados.unico();
        Long id = Dados.novaQuestao(AreaEnem.MATEMATICA, assunto, "A");
        ClienteApi aluno = Contas.estudante();
        aluno.post("/api/questoes/" + id + "/responder", "{\"letra\":\"B\"}");
        long respostas = Dados.respostasGravadas();
        ClienteApi admin = Contas.admin();

        assertStatus(204, admin.delete("/api/admin/questoes/" + id));

        assertEquals(0, ClienteApi.json(aluno.post("/api/questoes/praticar",
                "{\"assunto\":\"" + assunto + "\"}")).getAsJsonArray().size());
        assertStatus(404, aluno.post("/api/questoes/" + id + "/responder", "{\"letra\":\"A\"}"));
        assertEquals(respostas, Dados.respostasGravadas()); // o histórico continua lá
        assertStatus(404, admin.delete("/api/admin/questoes/999999999"));
        assertStatus(400, admin.delete("/api/admin/questoes/abc"));
    }

    @Test
    public void desativarExigeCsrf() {
        Long id = Dados.novaQuestao(AreaEnem.MATEMATICA, "csrf-" + Dados.unico(), "A");
        ClienteApi admin = Contas.admin();
        admin.enviarCsrf = false;
        assertStatus(403, admin.delete("/api/admin/questoes/" + id));
    }
}
