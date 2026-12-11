package controllers;

import java.util.LinkedHashMap;
import java.util.Map;

import api.CadastroRequest;
import api.Json;
import api.LoginRequest;
import api.Respostas;
import models.Usuario;
import seguranca.Csrf;
import seguranca.Estado;
import seguranca.Sessao;
import services.UsuarioService;

/** Cadastro, login, logout e dados de quem está logado. Cadastro, login e CSRF são públicos. */
public class AuthApi extends ApiBase {

    /** Entrega o token CSRF (e grava o cookie XSRF-TOKEN). O frontend chama antes do primeiro POST. */
    public static void csrf() {
        Csrf.publicar();
        Map<String, String> corpo = new LinkedHashMap<String, String>();
        corpo.put("token", Csrf.token());
        Respostas.enviar(200, corpo);
    }

    public static void cadastro() {
        CadastroRequest pedido = Json.lerCorpo(CadastroRequest.class);
        pedido.validar();
        Respostas.enviar(201, UsuarioService.cadastrar(pedido));
    }

    public static void login() {
        LoginRequest pedido = Json.lerCorpo(LoginRequest.class);
        pedido.validar();
        String email = UsuarioService.normalizarEmail(pedido.getEmail());
        // A chave junta e-mail e IP: barra tentativas em massa sem deixar um atacante trancar a conta de outra pessoa de qualquer lugar
        String chave = email + "|" + request.remoteAddress;
        if (Estado.LIMITADOR.bloqueado(chave)) {
            Respostas.erro(429, "Muitas tentativas de login. Aguarde alguns minutos e tente novamente.");
        }
        Usuario usuario;
        try {
            usuario = UsuarioService.autenticar(email, pedido.getSenha());
        } catch (api.NegocioException e) {
            Estado.LIMITADOR.registrarFalha(chave);
            throw e;
        }
        Estado.LIMITADOR.limpar(chave);
        Sessao.entrar(usuario);
        Respostas.enviar(200, api.UsuarioResponse.de(usuario));
    }

    /** Encerra a sessão neste navegador. Funciona mesmo sem login (sempre 204). */
    public static void logout() {
        Sessao.sair();
        Respostas.semConteudo();
    }

    /** Dados de quem está logado; 401 se não houver sessão. */
    public static void me() {
        if (!Sessao.usuario().isPresent()) {
            Sessao.sair();
            Respostas.erro(401, "Faça login para continuar.");
        }
        Respostas.enviar(200, api.UsuarioResponse.de(Sessao.usuario().get()));
    }
}
