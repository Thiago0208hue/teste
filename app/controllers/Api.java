package controllers;

import api.RotaInexistente;

/**
 * Última rota de /api: tudo que nenhuma rota atende vira JSON (404, ou 405 se a rota existe para
 * outro método). Exige login, como as demais rotas da API.
 */
public class Api extends ApiAutenticado {

    public static void naoEncontrado(String caminho) {
        RotaInexistente.responder();
    }
}
