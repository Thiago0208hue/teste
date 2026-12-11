package controllers;

import api.Respostas;
import services.CatalogoService;

/** Cursos e instituições cadastrados (exigem login, como o resto da API). */
public class CatalogoApi extends ApiAutenticado {

    public static void cursos() {
        Respostas.enviar(200, CatalogoService.cursos());
    }

    public static void instituicoes() {
        Respostas.enviar(200, CatalogoService.instituicoes());
    }
}
