package controllers;

import api.Respostas;
import play.mvc.Before;
import seguranca.Sessao;

/** Rotas /api/admin: além do login, exigem o papel ADMIN (lido do banco a cada requisição). */
public abstract class ApiAdmin extends ApiAutenticado {

    @Before(priority = 4)
    static void exigirAdmin() {
        if (!Sessao.ehAdmin()) {
            Respostas.erro(403, "Acesso negado.");
        }
    }
}
