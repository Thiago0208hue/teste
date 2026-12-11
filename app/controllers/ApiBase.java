package controllers;

import javax.persistence.PersistenceException;

import api.NegocioException;
import api.Respostas;
import play.Logger;
import play.mvc.Before;
import play.mvc.Catch;
import play.mvc.Controller;
import seguranca.CabecalhosDeSeguranca;
import seguranca.Csrf;

/**
 * Base de todos os controllers da API. Aqui ficam as regras que valem para toda rota /api:
 * cabeçalhos de segurança (prioridade 1), verificação de CSRF (2) e conversão de erros em JSON.
 * As subclasses acrescentam o login (3, ApiAutenticado) e o papel ADMIN (4, ApiAdmin).
 */
public abstract class ApiBase extends Controller {

    @Before(priority = 1)
    static void cabecalhos() {
        CabecalhosDeSeguranca.aplicarApi(response);
    }

    /** Pedidos que alteram dados (POST, PUT, DELETE...) precisam devolver o token no cabeçalho X-XSRF-TOKEN. */
    @Before(priority = 2)
    static void verificarCsrf() {
        if (Csrf.exigeVerificacao(request.method) && !Csrf.valido(request)) {
            Csrf.publicar(); // entrega um token novo: um cookie velho se corrige sozinho na tentativa seguinte
            Respostas.erro(403, "Token CSRF inválido ou ausente. Tente novamente.");
        }
    }

    @Catch(value = NegocioException.class, priority = 1)
    static void aoViolarRegra(Throwable e) {
        Respostas.erro((NegocioException) e);
    }

    @Catch(value = PersistenceException.class, priority = 2)
    static void aoFalharNoBanco(Throwable e) {
        if (e.getCause() instanceof org.hibernate.exception.ConstraintViolationException) {
            Respostas.erro(409, "Dados já cadastrados ou inválidos.");
        }
        // outros erros de banco seguem para o tratador genérico
    }

    /** Último recurso: registra no log do servidor e devolve mensagem genérica, sem detalhes internos. */
    @Catch(value = Exception.class, priority = 3)
    static void aoFalharInesperadamente(Throwable e) {
        Logger.error(e, "Erro inesperado na API");
        Respostas.erro(500, "Erro interno. Tente novamente mais tarde.");
    }
}
