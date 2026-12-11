package controllers;

import api.Respostas;
import services.MetricasService;

/** Só ADMIN (garantido por ApiAdmin). Devolve apenas totais. */
public class MetricasApi extends ApiAdmin {

    public static void resumo() {
        Respostas.enviar(200, MetricasService.resumo());
    }
}
