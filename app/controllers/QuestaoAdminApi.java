package controllers;

import api.Json;
import api.Parametros;
import api.QuestaoDtos.QuestaoAdminRequest;
import api.Respostas;
import services.QuestaoAdminService;

/** Cadastro de questões: só ADMIN (garantido por ApiAdmin). */
public class QuestaoAdminApi extends ApiAdmin {

    public static void criar() {
        QuestaoAdminRequest pedido = Json.lerCorpo(QuestaoAdminRequest.class);
        pedido.validar();
        Respostas.enviar(201, QuestaoAdminService.criar(pedido));
    }

    public static void desativar(String id) {
        QuestaoAdminService.desativar(Parametros.id(id));
        Respostas.semConteudo();
    }
}
