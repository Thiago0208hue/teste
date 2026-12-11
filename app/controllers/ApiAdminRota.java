package controllers;

import api.RotaInexistente;

/** Última rota de /api/admin: exige ADMIN antes de dizer que a rota não existe (como o Spring Security fazia). */
public class ApiAdminRota extends ApiAdmin {

    public static void naoEncontrado(String caminho) {
        RotaInexistente.responder();
    }
}
