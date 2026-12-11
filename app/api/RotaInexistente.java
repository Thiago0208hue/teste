package api;

import play.mvc.Http;
import play.mvc.Router;

/** Decide entre 404 (nenhuma rota atende) e 405 (a rota existe, mas para outro método). */
public class RotaInexistente {

    private static final String[] METODOS = {"GET", "POST", "PUT", "DELETE", "PATCH"};

    public static void responder() {
        Http.Request request = Http.Request.current();
        for (String metodo : METODOS) {
            if (metodo.equals(request.method)) {
                continue;
            }
            for (Router.Route rota : Router.routes) {
                if (rota.action != null && rota.action.contains("naoEncontrado")) {
                    continue; // as rotas "pega-tudo" não contam
                }
                if (rota.matches(metodo, request.path) != null) {
                    Respostas.erro(405, "Método não permitido.");
                }
            }
        }
        Respostas.erro(404, "Recurso não encontrado.");
    }
}
