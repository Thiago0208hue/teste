import java.util.UUID;
import java.util.concurrent.Callable;

import org.junit.Test;

import models.Papel;
import models.Usuario;
import play.mvc.Http;
import play.test.FunctionalTest;
import repositories.UsuarioRepository;

/** Cadastro, login, logout, sessão, CSRF, papel ADMIN e erros em JSON (portado do AutenticacaoTest do Spring). */
public class AutenticacaoTest extends FunctionalTest {

    private static final String SENHA = "senha-segura-1";

    private static String novoEmail() {
        return "u" + UUID.randomUUID().toString().substring(0, 8) + "@email.com";
    }

    private static String cadastroJson(String email) {
        return "{\"nome\":\"Ana\",\"email\":\"" + email + "\",\"senha\":\"" + SENHA + "\"}";
    }

    private static String loginJson(String email, String senha) {
        return "{\"email\":\"" + email + "\",\"senha\":\"" + senha + "\"}";
    }

    private void cadastrar(ClienteApi c, String email) {
        assertStatus(201, c.post("/api/auth/cadastro", cadastroJson(email)));
    }

    private ClienteApi logado(String email) {
        ClienteApi c = new ClienteApi();
        cadastrar(c, email);
        assertStatus(200, c.post("/api/auth/login", loginJson(email, SENHA)));
        return c;
    }

    private void promoverAAdmin(final String email) {
        Banco.transacao(new Callable<Object>() {
            public Object call() {
                Usuario u = UsuarioRepository.findByEmail(email).get();
                u.tornarAdmin();
                UsuarioRepository.save(u);
                return null;
            }
        });
    }

    private Usuario buscar(final String email) {
        return Banco.transacao(new Callable<Usuario>() {
            public Usuario call() { return UsuarioRepository.findByEmail(email).get(); }
        });
    }

    @Test
    public void cadastroGuardaSenhaCriptografadaENuncaDevolveASenha() {
        String email = novoEmail();
        ClienteApi c = new ClienteApi();
        Http.Response r = c.post("/api/auth/cadastro", cadastroJson(email));
        assertStatus(201, r);
        String corpo = getContent(r);
        assertFalse(corpo.contains("senha"));
        assertEquals(email, ClienteApi.campo(r, "email"));

        String hash = buscar(email).getSenhaHash();
        assertTrue(hash.startsWith("pbkdf2$"));
        assertFalse(SENHA.equals(hash));
        assertEquals(Papel.ESTUDANTE, buscar(email).getPapel());
    }

    @Test
    public void cadastroNormalizaOEmail() {
        String email = novoEmail();
        ClienteApi c = new ClienteApi();
        Http.Response r = c.post("/api/auth/cadastro", cadastroJson("  " + email.toUpperCase() + " "));
        assertStatus(201, r);
        assertEquals(email, ClienteApi.campo(r, "email"));
    }

    @Test
    public void cadastroComEmailRepetidoRetorna409() {
        String email = novoEmail();
        ClienteApi c = new ClienteApi();
        cadastrar(c, email);
        Http.Response r = c.post("/api/auth/cadastro", cadastroJson(email.toUpperCase()));
        assertStatus(409, r);
        assertEquals("E-mail já cadastrado.", ClienteApi.campo(r, "erro"));
    }

    @Test
    public void cadastroInvalidoRetorna400ComOsCampos() {
        ClienteApi c = new ClienteApi();
        Http.Response r = c.post("/api/auth/cadastro", "{\"nome\":\"\",\"email\":\"x\",\"senha\":\"123\"}");
        assertStatus(400, r);
        assertEquals("Dados inválidos.", ClienteApi.campo(r, "erro"));
        assertNotNull(ClienteApi.json(r).getAsJsonObject().getAsJsonObject("campos").get("nome"));
        assertNotNull(ClienteApi.json(r).getAsJsonObject().getAsJsonObject("campos").get("email"));
        assertEquals("A senha deve ter de 8 a 72 caracteres.",
                ClienteApi.json(r).getAsJsonObject().getAsJsonObject("campos").get("senha").getAsString());
    }

    @Test
    public void senhaComMaisDe72BytesERejeitada() {
        ClienteApi c = new ClienteApi();
        StringBuilder longa = new StringBuilder();
        for (int i = 0; i < 73; i++) longa.append('a');
        Http.Response r = c.post("/api/auth/cadastro",
                "{\"nome\":\"Ana\",\"email\":\"" + novoEmail() + "\",\"senha\":\"" + longa + "\"}");
        assertStatus(400, r);
    }

    @Test
    public void loginCriaSessaoEMeDevolveOUsuario() {
        String email = novoEmail();
        ClienteApi c = logado(email);
        Http.Response r = c.get("/api/auth/me");
        assertStatus(200, r);
        assertEquals(email, ClienteApi.campo(r, "email"));
        assertFalse(getContent(r).contains("senha"));
    }

    @Test
    public void loginComSenhaErradaEComEmailInexistenteTemAMesmaMensagem() {
        String email = novoEmail();
        ClienteApi c = new ClienteApi();
        cadastrar(c, email);
        Http.Response errada = c.post("/api/auth/login", loginJson(email, "senha-errada-1"));
        Http.Response inexistente = c.post("/api/auth/login", loginJson(novoEmail(), "senha-errada-1"));
        assertStatus(401, errada);
        assertStatus(401, inexistente);
        assertEquals("E-mail ou senha inválidos.", ClienteApi.campo(errada, "erro"));
        assertEquals("E-mail ou senha inválidos.", ClienteApi.campo(inexistente, "erro"));
        assertStatus(401, c.get("/api/auth/me"));
    }

    @Test
    public void depoisDeCincoFalhasOLoginEBloqueadoMesmoComASenhaCerta() {
        String email = novoEmail();
        ClienteApi c = new ClienteApi();
        cadastrar(c, email);
        for (int i = 0; i < 5; i++) {
            assertStatus(401, c.post("/api/auth/login", loginJson(email, "senha-errada-" + i)));
        }
        assertStatus(429, c.post("/api/auth/login", loginJson(email, SENHA)));
    }

    @Test
    public void logoutEncerraASessaoNoNavegador() {
        ClienteApi c = logado(novoEmail());
        assertStatus(200, c.get("/api/auth/me"));
        assertStatus(204, c.post("/api/auth/logout", null));
        assertStatus(401, c.get("/api/auth/me"));
        assertNull(c.cookie("XSRF-TOKEN"));
    }

    @Test
    public void logoutSemLoginTambemRetorna204() {
        assertStatus(204, new ClienteApi().post("/api/auth/logout", null));
    }

    @Test
    public void depoisDoLogoutOUsuarioConsegueEntrarDeNovo() {
        String email = novoEmail();
        ClienteApi c = logado(email);
        assertStatus(204, c.post("/api/auth/logout", null));
        assertStatus(200, c.post("/api/auth/login", loginJson(email, SENHA)));
        assertStatus(200, c.get("/api/auth/me"));
    }

    // ----- CSRF -----

    @Test
    public void postSemTokenCsrfRetorna403() {
        ClienteApi c = new ClienteApi();
        c.enviarCsrf = false;
        Http.Response r = c.post("/api/auth/cadastro", cadastroJson(novoEmail()));
        assertStatus(403, r);
        assertEquals("application/json", r.contentType.split(";")[0]);
    }

    @Test
    public void tokenCsrfErradoRetorna403EOCookieSeCorrigeNaTentativaSeguinte() {
        ClienteApi c = new ClienteApi();
        c.get("/api/auth/csrf");
        assertStatus(403, c.postComToken("/api/auth/cadastro", cadastroJson(novoEmail()), "token-falso"));
        // o cookie XSRF-TOKEN foi reenviado: a próxima chamada normal funciona
        assertStatus(201, c.post("/api/auth/cadastro", cadastroJson(novoEmail())));
    }

    @Test
    public void tokenDeOutraSessaoNaoServe() {
        ClienteApi a = new ClienteApi();
        ClienteApi b = new ClienteApi();
        a.get("/api/auth/csrf");
        b.get("/api/auth/csrf");
        assertStatus(403, b.postComToken("/api/auth/cadastro", cadastroJson(novoEmail()), a.cookie("XSRF-TOKEN")));
    }

    @Test
    public void getNaoPrecisaDeTokenCsrf() {
        Http.Response r = new ClienteApi().get("/api/auth/csrf");
        assertStatus(200, r);
        assertNotNull(ClienteApi.campo(r, "token"));
    }

    @Test
    public void tokenCsrfMudaNoLogin() {
        String email = novoEmail();
        ClienteApi c = new ClienteApi();
        cadastrar(c, email);
        String antes = c.cookie("XSRF-TOKEN");
        assertStatus(200, c.post("/api/auth/login", loginJson(email, SENHA)));
        assertFalse(antes.equals(c.cookie("XSRF-TOKEN")));
    }

    // ----- Login obrigatório e papel ADMIN -----

    @Test
    public void rotasDaApiExigemLogin() {
        ClienteApi c = new ClienteApi();
        assertStatus(401, c.get("/api/auth/me"));
        assertStatus(401, c.get("/api/perfil"));
        assertStatus(401, c.post("/api/plano/semanal", null));
    }

    @Test
    public void adminSoParaQuemTemOPapel() {
        assertStatus(401, new ClienteApi().get("/api/admin/metricas"));

        String email = novoEmail();
        ClienteApi estudante = logado(email);
        assertStatus(403, estudante.get("/api/admin/metricas"));

        String emailAdmin = novoEmail();
        ClienteApi admin = new ClienteApi();
        cadastrar(admin, emailAdmin);
        promoverAAdmin(emailAdmin); // promove antes do login, como o Spring exigia nos testes
        assertStatus(200, admin.post("/api/auth/login", loginJson(emailAdmin, SENHA)));
        assertStatus(200, admin.get("/api/admin/metricas")); // passou pela barreira de ADMIN
        assertStatus(404, admin.get("/api/admin/rota-que-nao-existe"));
    }

    @Test
    public void opapelVemDoBancoACadaRequisicao() {
        String email = novoEmail();
        ClienteApi c = logado(email);
        assertStatus(403, c.get("/api/admin/qualquer"));
        promoverAAdmin(email); // sem entrar de novo
        assertStatus(404, c.get("/api/admin/qualquer"));
    }

    // ----- Cabeçalhos e erros em JSON -----

    @Test
    public void respostasDaApiTrazemCabecalhosDeSeguranca() {
        Http.Response r = new ClienteApi().get("/api/auth/csrf");
        assertHeaderEquals("X-Content-Type-Options", "nosniff", r);
        assertHeaderEquals("X-Frame-Options", "DENY", r);
        assertTrue(r.getHeader("Content-Security-Policy").contains("script-src 'self'"));
        assertTrue(r.getHeader("Content-Security-Policy").contains("frame-ancestors 'none'"));
        assertTrue(r.getHeader("Cache-Control").contains("no-store"));
    }

    @Test
    public void erroDeAutenticacaoTambemTrazOsCabecalhos() {
        Http.Response r = new ClienteApi().get("/api/auth/me");
        assertStatus(401, r);
        assertHeaderEquals("X-Content-Type-Options", "nosniff", r);
    }

    @Test
    public void jsonMalFormadoEBodyVazioViramErro400EmJson() {
        ClienteApi c = new ClienteApi();
        Http.Response r = c.post("/api/auth/login", "{nao é json");
        assertStatus(400, r);
        assertEquals("Corpo da requisição inválido.", ClienteApi.campo(r, "erro"));
        assertStatus(400, c.post("/api/auth/login", ""));
        assertStatus(400, c.post("/api/auth/login", "[]"));
    }

    @Test
    public void tipoDeConteudoErradoRetorna415() {
        assertStatus(415, new ClienteApi().postTipo("/api/auth/login", "x", "text/plain"));
    }

    @Test
    public void metodoErradoRetorna405ERotaInexistenteRetorna404() {
        ClienteApi c = logado(novoEmail());
        Http.Response r = c.get("/api/auth/login");
        assertStatus(405, r);
        assertEquals("Método não permitido.", ClienteApi.campo(r, "erro"));
        Http.Response nao = c.get("/api/nao-existe");
        assertStatus(404, nao);
        assertEquals("Recurso não encontrado.", ClienteApi.campo(nao, "erro"));
    }

    @Test
    public void rotaInexistenteSemLoginRetorna401() {
        assertStatus(401, new ClienteApi().get("/api/nao-existe"));
    }

    @Test
    public void sessaoAdulteradaNaoVale() {
        ClienteApi c = logado(novoEmail());
        Http.Cookie original = c.copiaDosCookies().get("PLAY_SESSION");
        assertNotNull(original);
        Http.Cookie falso = new Http.Cookie();
        falso.name = original.name;
        falso.value = "assinaturafalsa-" + original.value.substring(original.value.indexOf('-') + 1);
        java.util.Map<String, Http.Cookie> copia = c.copiaDosCookies();
        copia.put("PLAY_SESSION", falso);
        c.restaurarCookies(copia);
        assertStatus(401, c.get("/api/auth/me"));
    }
}
