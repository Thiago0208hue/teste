package api;

import com.google.gson.JsonParseException;

import play.mvc.Http;
import play.mvc.Scope;

/** Leitura do corpo JSON das requisições. */
public class Json {

    public static <T> T lerCorpo(Class<T> tipo) {
        Http.Request request = Http.Request.current();
        if (!"application/json".equals(request.contentType)) {
            throw new NegocioException(415, "Envie o corpo como application/json.");
        }
        String texto = Scope.Params.current().get("body");
        if (texto == null || texto.trim().isEmpty()) {
            throw new NegocioException(400, "Corpo da requisição inválido.");
        }
        try {
            T objeto = Respostas.GSON.fromJson(texto, tipo);
            if (objeto == null) {
                throw new NegocioException(400, "Corpo da requisição inválido.");
            }
            return objeto;
        } catch (JsonParseException e) {
            throw new NegocioException(400, "Corpo da requisição inválido.");
        }
    }
}
