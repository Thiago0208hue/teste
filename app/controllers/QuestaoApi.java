package controllers;

import api.Json;
import api.Parametros;
import api.QuestaoDtos.PraticaRequest;
import api.QuestaoDtos.RespostaRequest;
import api.Respostas;
import seguranca.Sessao;
import services.QuestaoService;

/** Catálogo, prática e revisão de questões. */
public class QuestaoApi extends ApiAutenticado {

    public static void catalogo() {
        Respostas.enviar(200, QuestaoService.catalogo());
    }

    /** POST porque os filtros vêm no corpo; não altera nada. */
    public static void praticar() {
        PraticaRequest pedido = Json.lerCorpo(PraticaRequest.class);
        pedido.validar();
        Respostas.enviar(200, QuestaoService.praticar(Sessao.emailAtual(), pedido));
    }

    public static void responder(String id) {
        Long questaoId = Parametros.id(id);
        RespostaRequest pedido = Json.lerCorpo(RespostaRequest.class);
        pedido.validar();
        Respostas.enviar(200, QuestaoService.responder(Sessao.emailAtual(), questaoId, pedido.letra()));
    }

    public static void revisao() {
        Respostas.enviar(200, QuestaoService.revisao(Sessao.emailAtual()));
    }
}
