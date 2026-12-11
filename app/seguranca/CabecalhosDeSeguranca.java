package seguranca;

import play.mvc.Http;

/**
 * Cabeçalhos de segurança do Nivora, iguais aos do projeto Spring (SecurityConfig):
 * a CSP impede scripts de outros sites (defesa extra contra XSS).
 */
public class CabecalhosDeSeguranca {

    static final String CSP = String.join("; ",
            "default-src 'self'",
            "script-src 'self'",
            "style-src 'self' 'unsafe-inline' https://fonts.googleapis.com",
            "font-src 'self' https://fonts.gstatic.com",
            "img-src 'self' data:",
            "connect-src 'self'",
            "object-src 'none'",
            "base-uri 'self'",
            "form-action 'self'",
            "frame-ancestors 'none'");

    public static void aplicar(Http.Response resposta) {
        resposta.setHeader("Content-Security-Policy", CSP);
        resposta.setHeader("X-Frame-Options", "DENY");
        resposta.setHeader("Referrer-Policy", "same-origin");
        resposta.setHeader("X-Content-Type-Options", "nosniff");
    }

    /** Para respostas da API: além dos cabeçalhos acima, nada de guardar dados de usuário em cache. */
    public static void aplicarApi(Http.Response resposta) {
        aplicar(resposta);
        resposta.setHeader("Cache-Control", "no-cache, no-store, max-age=0, must-revalidate");
        resposta.setHeader("Pragma", "no-cache");
        resposta.setHeader("Expires", "0");
    }
}
