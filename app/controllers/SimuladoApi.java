package controllers;

import api.Json;
import api.Parametros;
import api.QuestaoDtos.RespostaRequest;
import api.QuestaoDtos.SimuladoRequest;
import api.Respostas;
import seguranca.Sessao;
import services.SimuladoService;

public class SimuladoApi extends ApiAutenticado {

    public static void criar() {
        SimuladoRequest pedido = Json.lerCorpo(SimuladoRequest.class);
        pedido.validar();
        Respostas.enviar(201, SimuladoService.criar(Sessao.emailAtual(), pedido));
    }

    public static void historico() {
        Respostas.enviar(200, SimuladoService.historico(Sessao.emailAtual()));
    }

    public static void buscar(String id) {
        Respostas.enviar(200, SimuladoService.buscar(Sessao.emailAtual(), Parametros.id(id)));
    }

    public static void responder(String id, String questaoId) {
        Long simuladoId = Parametros.id(id);
        Long questao = Parametros.id(questaoId);
        RespostaRequest pedido = Json.lerCorpo(RespostaRequest.class);
        pedido.validar();
        SimuladoService.responder(Sessao.emailAtual(), simuladoId, questao, pedido.letra());
        Respostas.semConteudo();
    }

    public static void finalizar(String id) {
        Respostas.enviar(200, SimuladoService.finalizar(Sessao.emailAtual(), Parametros.id(id)));
    }
}
