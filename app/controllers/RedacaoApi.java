package controllers;

import api.Json;
import api.Parametros;
import api.RedacaoDtos.RedacaoRequest;
import api.Respostas;
import seguranca.Sessao;
import services.RedacaoService;

public class RedacaoApi extends ApiAutenticado {

    public static void temas() {
        Respostas.enviar(200, RedacaoService.temas());
    }

    public static void salvar() {
        RedacaoRequest pedido = Json.lerCorpo(RedacaoRequest.class);
        pedido.validar();
        Respostas.enviar(201, RedacaoService.salvar(Sessao.emailAtual(), pedido));
    }

    public static void historico() {
        Respostas.enviar(200, RedacaoService.historico(Sessao.emailAtual()));
    }

    public static void buscar(String id) {
        Respostas.enviar(200, RedacaoService.buscar(Sessao.emailAtual(), Parametros.id(id)));
    }
}
