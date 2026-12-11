package controllers;

import api.Respostas;
import seguranca.Sessao;
import services.DesempenhoService;

public class DesempenhoApi extends ApiAutenticado {

    public static void resumo() {
        Respostas.enviar(200, DesempenhoService.resumo(Sessao.emailAtual()));
    }
}
