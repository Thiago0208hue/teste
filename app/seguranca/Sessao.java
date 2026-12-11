package seguranca;

import java.util.Optional;

import models.Papel;
import models.Usuario;
import play.mvc.Http;
import play.mvc.Scope;
import repositories.UsuarioRepository;

/**
 * Quem está logado. A sessão do Play é um cookie assinado que guarda só o e-mail; o usuário e o papel
 * (ESTUDANTE ou ADMIN) são lidos do banco a cada requisição, nunca do navegador.
 */
public class Sessao {

    static final String CHAVE_EMAIL = "usuario";
    private static final String CHAVE_CACHE = "nivora.usuario";

    public static void entrar(Usuario usuario) {
        Scope.Session.current().put(CHAVE_EMAIL, usuario.getEmail());
        Csrf.renovar();
    }

    public static void sair() {
        Scope.Session.current().clear();
        Csrf.apagarCookie();
    }

    @SuppressWarnings("unchecked")
    public static Optional<Usuario> usuario() {
        Http.Request request = Http.Request.current();
        Object guardado = request.args.get(CHAVE_CACHE);
        if (guardado != null) {
            return (Optional<Usuario>) guardado;
        }
        String email = Scope.Session.current().get(CHAVE_EMAIL);
        Optional<Usuario> usuario = email == null ? Optional.<Usuario>empty() : UsuarioRepository.findByEmail(email);
        request.args.put(CHAVE_CACHE, usuario);
        return usuario;
    }

    /** E-mail de quem está logado. Só chamar em rotas que exigem login (o filtro já garantiu a sessão). */
    public static String emailAtual() {
        return usuario().get().getEmail();
    }

    public static boolean ehAdmin() {
        Optional<Usuario> usuario = usuario();
        return usuario.isPresent() && usuario.get().getPapel() == Papel.ADMIN;
    }
}
