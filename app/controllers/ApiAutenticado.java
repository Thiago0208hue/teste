package controllers;

import api.Respostas;
import play.mvc.Before;
import seguranca.Sessao;

/** Rotas que exigem login: sem sessão válida, 401. */
public abstract class ApiAutenticado extends ApiBase {

    @Before(priority = 3)
    static void exigirLogin() {
        if (!Sessao.usuario().isPresent()) {
            Respostas.erro(401, "Faça login para continuar.");
        }
    }
}
