package api;

import java.util.LinkedHashMap;
import java.util.Map;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import play.mvc.Http;
import play.mvc.results.RenderJson;
import play.mvc.results.RenderText;

/**
 * Respostas JSON da API. Os métodos encerram a ação (lançam o resultado do Play), como o
 * renderJSON dos controllers. Campos nulos saem como null, igual ao Jackson do projeto Spring.
 */
public class Respostas {

    /** Datas saem como texto ISO-8601 ("2026-11-25T10:15:30"), igual ao Jackson do projeto Spring. */
    public static final Gson GSON = new GsonBuilder()
            .serializeNulls()
            .registerTypeAdapter(java.time.LocalDateTime.class, new com.google.gson.TypeAdapter<java.time.LocalDateTime>() {
                @Override
                public void write(com.google.gson.stream.JsonWriter out, java.time.LocalDateTime valor) throws java.io.IOException {
                    if (valor == null) {
                        out.nullValue();
                    } else {
                        out.value(java.time.format.DateTimeFormatter.ISO_LOCAL_DATE_TIME.format(valor));
                    }
                }

                @Override
                public java.time.LocalDateTime read(com.google.gson.stream.JsonReader in) throws java.io.IOException {
                    if (in.peek() == com.google.gson.stream.JsonToken.NULL) {
                        in.nextNull();
                        return null;
                    }
                    return java.time.LocalDateTime.parse(in.nextString());
                }
            })
            .create();

    public static void enviar(int status, Object corpo) {
        Http.Response.current().status = status;
        throw new RenderJson(GSON.toJson(corpo));
    }

    /** Formato de erro do Nivora: {"erro": "..."}. */
    public static void erro(int status, String mensagem) {
        enviar(status, corpoDeErro(mensagem, null));
    }

    public static void erro(NegocioException e) {
        enviar(e.getStatus(), corpoDeErro(e.getMessage(), e.getCampos()));
    }

    public static void semConteudo() {
        Http.Response.current().status = 204;
        throw new RenderText("");
    }

    static Map<String, Object> corpoDeErro(String mensagem, Map<String, String> campos) {
        Map<String, Object> corpo = new LinkedHashMap<String, Object>();
        corpo.put("erro", mensagem);
        if (campos != null && !campos.isEmpty()) {
            corpo.put("campos", campos);
        }
        return corpo;
    }
}
