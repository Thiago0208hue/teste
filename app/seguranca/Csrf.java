package seguranca;

import java.nio.charset.Charset;
import java.security.MessageDigest;

import play.libs.Codec;
import play.mvc.Http;
import play.mvc.Scope;

/**
 * Proteção contra CSRF (outro site fazendo o navegador enviar pedidos em seu nome). O token fica na
 * sessão do Play (cookie assinado, que o atacante não consegue forjar) e também no cookie XSRF-TOKEN,
 * legível pelo JavaScript do próprio site, que o devolve no cabeçalho X-XSRF-TOKEN. Um site de fora
 * não consegue ler o cookie, então não consegue montar o cabeçalho.
 */
public class Csrf {

    public static final String CHAVE_SESSAO = "csrf";
    public static final String COOKIE = "XSRF-TOKEN";
    public static final String CABECALHO = "x-xsrf-token"; // o Play guarda os nomes de cabeçalho em minúsculas

    /** Token da sessão atual (cria se ainda não existir). */
    public static String token() {
        Scope.Session sessao = Scope.Session.current();
        String token = sessao.get(CHAVE_SESSAO);
        if (token == null) {
            token = Codec.UUID();
            sessao.put(CHAVE_SESSAO, token);
        }
        return token;
    }

    /** Grava o token no cookie XSRF-TOKEN (não é HttpOnly de propósito: o JavaScript precisa lê-lo). */
    public static void publicar() {
        boolean seguro = "true".equals(play.Play.configuration.getProperty("application.session.secure", "false"));
        Http.Response.current().setCookie(COOKIE, token(), null, "/", null, seguro, false);
    }

    /** Troca o token (no login), para que um token anterior ao login não valha depois dele. */
    public static void renovar() {
        Scope.Session.current().put(CHAVE_SESSAO, Codec.UUID());
        publicar();
    }

    public static void apagarCookie() {
        Http.Response.current().setCookie(COOKIE, "", null, "/", 0, false, false);
    }

    public static boolean exigeVerificacao(String metodo) {
        return !("GET".equals(metodo) || "HEAD".equals(metodo) || "OPTIONS".equals(metodo));
    }

    public static boolean valido(Http.Request request) {
        String esperado = Scope.Session.current().get(CHAVE_SESSAO);
        Http.Header cabecalho = request.headers.get(CABECALHO);
        if (esperado == null || cabecalho == null || cabecalho.value() == null) {
            return false;
        }
        Charset utf8 = Charset.forName("UTF-8");
        return MessageDigest.isEqual(esperado.getBytes(utf8), cabecalho.value().getBytes(utf8)); // tempo constante
    }
}
