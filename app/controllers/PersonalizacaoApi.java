package controllers;

import api.Respostas;
import seguranca.Sessao;
import services.DesempenhoService;
import services.PersonalizacaoService;

public class PersonalizacaoApi extends ApiAutenticado {

    /** O desempenho vem do banco (respostas gravadas); qualquer desempenho enviado pelo navegador é ignorado. */
    public static void prioridades() {
        String email = Sessao.emailAtual();
        Respostas.enviar(200, PersonalizacaoService.recomendar(email, DesempenhoService.porArea(email)));
    }
}
