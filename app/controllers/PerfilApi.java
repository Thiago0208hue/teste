package controllers;

import api.Json;
import api.PerfilRequest;
import api.Respostas;
import seguranca.Sessao;
import services.PerfilService;

/** Perfil de estudo de quem está logado. */
public class PerfilApi extends ApiAutenticado {

    public static void obter() {
        Respostas.enviar(200, PerfilService.obter(Sessao.emailAtual()));
    }

    public static void atualizar() {
        PerfilRequest pedido = Json.lerCorpo(PerfilRequest.class);
        pedido.validar();
        Respostas.enviar(200, PerfilService.atualizar(Sessao.emailAtual(), pedido));
    }
}
