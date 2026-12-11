import java.io.File;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.google.gson.JsonObject;

import org.junit.Test;

import models.AreaEnem;
import play.Play;
import play.mvc.Http;
import play.test.FunctionalTest;

/** Integração final: o frontend original encontra tudo o que pede, e a jornada completa do estudante funciona. */
public class IntegracaoTest extends FunctionalTest {

    private static final Charset UTF8 = Charset.forName("UTF-8");

    private static String ler(File f) throws Exception {
        return new String(Files.readAllBytes(f.toPath()), UTF8);
    }

    private static File[] arquivos(String pasta, final String sufixo) {
        File[] lista = Play.getFile(pasta).listFiles(new java.io.FilenameFilter() {
            public boolean accept(File dir, String nome) { return nome.endsWith(sufixo); }
        });
        assertNotNull(pasta, lista);
        assertTrue(pasta + " vazio", lista.length > 0);
        return lista;
    }

    @Test
    public void todoArquivoLocalReferenciadoPelasPaginasEServido() throws Exception {
        Pattern ref = Pattern.compile("(?:src|href)=\"(/[^\"#?]*)\"");
        TreeSet<String> urls = new TreeSet<String>();
        List<File> paginas = new ArrayList<File>();
        paginas.add(Play.getFile("html/index.html"));
        for (File f : arquivos("html/pages", ".html")) paginas.add(f);
        for (File pagina : paginas) {
            Matcher m = ref.matcher(ler(pagina));
            while (m.find()) urls.add(m.group(1));
        }
        assertFalse("nenhuma referência encontrada", urls.isEmpty());
        ClienteApi c = new ClienteApi();
        for (String url : urls) {
            Http.Response r = c.get(url);
            assertEquals("referenciado pelo HTML e não servido: " + url, 200, r.status.intValue());
        }
    }

    @Test
    public void todaChamadaDeApiDoJavaScriptTemRota() throws Exception {
        Pattern api = Pattern.compile("[\"'`](/api/[^\"'`?]*)");
        TreeSet<String> caminhos = new TreeSet<String>();
        for (File js : arquivos("public/js", ".js")) {
            Matcher m = api.matcher(ler(js));
            while (m.find()) caminhos.add(m.group(1).replaceAll("\\$\\{[^}]*\\}", "1"));
        }
        assertTrue("o frontend deveria chamar a API", caminhos.size() >= 15);
        ClienteApi c = Contas.admin(); // logado e ADMIN: rota que existe nunca responde 404 nem 401/403 por permissão
        for (String caminho : caminhos) {
            int get = c.get(caminho).status;
            // o POST de logout encerraria a sessão usada nas chamadas seguintes; o GET (405) já prova que a rota existe
            int post = caminho.endsWith("/logout") ? get : c.post(caminho, "{}").status;
            // 404 nos dois métodos = rota inexistente (rota que existe com outro método responde 405)
            assertFalse("o JavaScript chama " + caminho + " mas não há rota", get == 404 && post == 404);
        }
    }

    @Test
    public void jornadaCompletaDoEstudante() {
        Dados.isolarQuestoes();
        String curso = Dados.cursoMedicina();
        String inst = Dados.novaInstituicao();
        Long q1 = Dados.novaQuestao(AreaEnem.MATEMATICA, "jor-a", "A");
        Long q2 = Dados.novaQuestao(AreaEnem.LINGUAGENS, "jor-b", "B");
        String email = Dados.novoEmail();
        ClienteApi c = new ClienteApi();

        assertStatus(201, c.post("/api/auth/cadastro",
                "{\"nome\":\"Ana\",\"email\":\"" + email + "\",\"senha\":\"senha-segura-1\"}"));
        assertStatus(200, c.post("/api/auth/login", "{\"email\":\"" + email + "\",\"senha\":\"senha-segura-1\"}"));
        assertStatus(200, c.get("/api/auth/me"));
        assertStatus(200, c.get("/api/cursos"));
        assertStatus(200, c.get("/api/instituicoes"));
        assertStatus(200, c.put("/api/perfil", "{\"cursoCodigo\":\"" + curso + "\",\"instituicaoSigla\":\"" + inst
                + "\",\"nivel\":\"INICIANTE\",\"minutosDiarios\":120,\"dificuldades\":[\"Matemática\"],"
                + "\"onboardingConcluido\":true}"));
        assertStatus(200, c.post("/api/personalizacao/prioridades", "{}"));
        assertStatus(200, c.post("/api/plano/semanal", "{}"));

        // pratica uma questão e erra: entra na revisão e no desempenho
        assertStatus(200, c.post("/api/questoes/praticar", "{\"area\":\"MATEMATICA\",\"quantidade\":1}"));
        assertStatus(200, c.post("/api/questoes/" + q1 + "/responder", "{\"letra\":\"B\"}"));
        assertEquals(1, ClienteApi.json(c.get("/api/questoes/revisao")).getAsJsonArray().size());

        // simulado completo com a outra questão
        Http.Response s = c.post("/api/simulados", "{\"tipo\":\"AREA\",\"area\":\"LINGUAGENS\",\"quantidade\":1}");
        assertStatus(201, s);
        long sim = ClienteApi.json(s).getAsJsonObject().get("id").getAsLong();
        assertStatus(204, c.post("/api/simulados/" + sim + "/questoes/" + q2 + "/responder", "{\"letra\":\"B\"}"));
        JsonObject fim = ClienteApi.json(c.post("/api/simulados/" + sim + "/finalizar", null)).getAsJsonObject();
        assertEquals(1, fim.get("acertos").getAsInt());

        assertStatus(201, c.post("/api/redacao", "{\"tema\":\"T\",\"texto\":\"Meu texto de teste.\",\"competencias\":[40,40,40,40,40]}"));

        // o desempenho reflete tudo, e o plano seguinte já usa esse desempenho
        JsonObject d = ClienteApi.json(c.get("/api/desempenho")).getAsJsonObject();
        assertEquals(2, d.get("respondidas").getAsInt());
        assertEquals(1, d.get("acertos").getAsInt());
        assertEquals(1, d.get("redacoes").getAsInt());
        assertEquals(15, d.getAsJsonObject("gamificacao").get("xp").getAsInt()); // 1 questão certa (5) + 1 redação (10)
        assertStatus(200, c.post("/api/plano/semanal", "{}"));

        // sair encerra o acesso
        assertStatus(204, c.post("/api/auth/logout", null));
        assertStatus(401, c.get("/api/desempenho"));
        assertStatus(401, c.get("/api/perfil"));
    }
}
