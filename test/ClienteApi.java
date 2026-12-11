import java.util.HashMap;
import java.util.Map;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;

import play.mvc.Http;
import play.test.FunctionalTest;

/**
 * Faz o papel do navegador nos testes: guarda os cookies entre as chamadas e, como o api.js do
 * frontend, lê o cookie XSRF-TOKEN e devolve o valor no cabeçalho X-XSRF-TOKEN.
 */
public class ClienteApi {

    private final Map<String, Http.Cookie> cookies = new HashMap<String, Http.Cookie>();
    public boolean enviarCsrf = true;

    public Http.Response get(String url) {
        return enviar("GET", url, null, null);
    }

    public Http.Response post(String url, String json) {
        return enviar("POST", url, json, "application/json");
    }

    public Http.Response postTipo(String url, String corpo, String tipo) {
        return enviar("POST", url, corpo, tipo);
    }

    public Http.Response put(String url, String json) {
        return enviar("PUT", url, json, "application/json");
    }

    public Http.Response delete(String url) {
        return enviar("DELETE", url, null, null);
    }

    /** Envia com um token CSRF escolhido (para testar token errado). */
    public Http.Response postComToken(String url, String json, String token) {
        return enviarComToken("POST", url, json, "application/json", token);
    }

    private Http.Response enviar(String metodo, String url, String corpo, String tipo) {
        String token = null;
        if (enviarCsrf && !"GET".equals(metodo)) {
            if (!cookies.containsKey("XSRF-TOKEN")) {
                guardar(FunctionalTest.GET(preparar(null), "/api/auth/csrf"));
            }
            Http.Cookie c = cookies.get("XSRF-TOKEN");
            token = c == null ? null : c.value;
        }
        return enviarComToken(metodo, url, corpo, tipo, token);
    }

    private Http.Response enviarComToken(String metodo, String url, String corpo, String tipo, String token) {
        Http.Request request = preparar(token);
        Http.Response resposta;
        if ("GET".equals(metodo)) {
            resposta = FunctionalTest.GET(request, url);
        } else if ("DELETE".equals(metodo)) {
            resposta = FunctionalTest.DELETE(request, url);
        } else if ("PUT".equals(metodo)) {
            resposta = FunctionalTest.PUT(request, url, tipo, corpo == null ? "" : corpo);
        } else {
            resposta = FunctionalTest.POST(request, url, tipo == null ? "application/json" : tipo, corpo == null ? "" : corpo);
        }
        guardar(resposta);
        return resposta;
    }

    /**
     * O FunctionalTest guarda UM conjunto de cookies para todas as chamadas do teste, o que misturaria
     * "navegadores" diferentes. Zeramos esse conjunto antes de cada chamada para valer só o nosso.
     */
    private static void esquecerCookiesDoFunctionalTest() {
        try {
            java.lang.reflect.Field campo = FunctionalTest.class.getDeclaredField("savedCookies");
            campo.setAccessible(true);
            campo.set(null, null);
        } catch (Exception e) {
            throw new IllegalStateException("O FunctionalTest do Play mudou: ajuste o ClienteApi", e);
        }
    }

    private Http.Request preparar(String token) {
        esquecerCookiesDoFunctionalTest();
        Http.Request request = FunctionalTest.newRequest();
        request.cookies.putAll(cookies);
        if (token != null) {
            request.headers.put("x-xsrf-token", new Http.Header("x-xsrf-token", token));
        }
        return request;
    }

    private void guardar(Http.Response resposta) {
        for (Map.Entry<String, Http.Cookie> e : resposta.cookies.entrySet()) {
            Http.Cookie c = e.getValue();
            if (c.value == null || c.value.isEmpty() || (c.maxAge != null && c.maxAge == 0)) {
                cookies.remove(e.getKey());
            } else {
                cookies.put(e.getKey(), c);
            }
        }
    }

    public String cookie(String nome) {
        Http.Cookie c = cookies.get(nome);
        return c == null ? null : c.value;
    }

    public void apagarCookie(String nome) {
        cookies.remove(nome);
    }

    public Map<String, Http.Cookie> copiaDosCookies() {
        return new HashMap<String, Http.Cookie>(cookies);
    }

    public void restaurarCookies(Map<String, Http.Cookie> copia) {
        cookies.clear();
        cookies.putAll(copia);
    }

    public static JsonElement json(Http.Response resposta) {
        return new JsonParser().parse(FunctionalTest.getContent(resposta));
    }

    public static String campo(Http.Response resposta, String nome) {
        JsonElement e = json(resposta).getAsJsonObject().get(nome);
        return e == null || e.isJsonNull() ? null : e.getAsString();
    }
}
