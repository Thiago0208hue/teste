import org.junit.Test;
import play.mvc.Http.Response;
import play.test.FunctionalTest;

/** Etapa 1: páginas HTML por controller, estáticos e cabeçalhos de segurança. */
public class PaginasTest extends FunctionalTest {

    @Test
    public void paginaInicialSaiComCsp() {
        Response r = GET("/");
        assertIsOk(r);
        assertContentType("text/html", r);
        assertTrue(r.getHeader("Content-Security-Policy").contains("script-src 'self'"));
        assertEquals("DENY", r.getHeader("X-Frame-Options"));
        assertEquals("same-origin", r.getHeader("Referrer-Policy"));
    }

    @Test
    public void todasAsPaginasDoFrontendAbrem() {
        String[] nomes = {"assuntos", "cadastro", "configuracoes", "cursos", "dashboard", "desempenho",
                "login", "metas", "objetivo", "onboarding", "plano", "redacao", "treinar"};
        for (String nome : nomes) {
            Response r = GET("/pages/" + nome + ".html");
            assertIsOk(r);
            assertNotNull("sem CSP em " + nome, r.getHeader("Content-Security-Policy"));
        }
    }

    @Test
    public void paginaInexistenteDa404() {
        assertStatus(404, GET("/pages/naoexiste.html"));
    }

    @Test
    public void tentativaDeSairDaPastaDa404() {
        assertNaoEncontrado("/pages/..%2Fconf%2Fapplication.html");
        assertNaoEncontrado("/pages/Login.html");
    }

    @Test
    public void arquivosEstaticosSaemDoMesmoCaminhoDoProjetoOriginal() {
        assertIsOk(GET("/js/api.js"));
        assertIsOk(GET("/css/style.css"));
        assertIsOk(GET("/data/cursos.json"));
    }

    @Test
    public void rotaCatchAllFoiRemovida() {
        // No projeto inicial, /Application/index funcionava pela rota "catch all". Agora não deve existir.
        assertNaoEncontrado("/Application/index");
        assertNaoEncontrado("/Paginas/inicio");
    }

    /**
     * URL sem rota: o FunctionalTest do Play lança NotFound em vez de devolver o status 404.
     * As duas formas significam "não encontrado".
     */
    private static void assertNaoEncontrado(String url) {
        try {
            assertStatus(404, GET(url));
        } catch (RuntimeException e) {
            Throwable t = e;
            while (t != null && !(t instanceof play.mvc.results.NotFound)) {
                t = t.getCause();
            }
            assertNotNull("esperava 404 para " + url + " mas veio: " + e, t);
        }
    }
}
