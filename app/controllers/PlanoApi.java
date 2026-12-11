package controllers;

import api.Respostas;
import seguranca.Sessao;
import services.DesempenhoService;
import services.PlanoService;

public class PlanoApi extends ApiAutenticado {

    /** O desempenho vem do banco; nada é alterado no servidor (POST só por convenção de "gerar"). */
    public static void semanal() {
        String email = Sessao.emailAtual();
        Respostas.enviar(200, PlanoService.gerarSemana(email, DesempenhoService.porArea(email)));
    }
}
