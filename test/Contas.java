import java.util.concurrent.Callable;

import models.Usuario;
import play.test.FunctionalTest;
import repositories.UsuarioRepository;

/** Cria "navegadores" já logados (estudante ou ADMIN) para os testes de API. */
public class Contas {

    static final String SENHA = "senha-segura-1";

    public static ClienteApi estudante() {
        return logar(Dados.novoEmail(), false);
    }

    public static ClienteApi admin() {
        return logar(Dados.novoEmail(), true);
    }

    private static ClienteApi logar(final String email, boolean admin) {
        ClienteApi c = new ClienteApi();
        confirmar(201, c.post("/api/auth/cadastro",
                "{\"nome\":\"Ana\",\"email\":\"" + email + "\",\"senha\":\"" + SENHA + "\"}"));
        if (admin) {
            Banco.transacao(new Callable<Object>() {
                public Object call() {
                    Usuario u = UsuarioRepository.findByEmail(email).get();
                    u.tornarAdmin();
                    UsuarioRepository.save(u);
                    return null;
                }
            });
        }
        confirmar(200, c.post("/api/auth/login", "{\"email\":\"" + email + "\",\"senha\":\"" + SENHA + "\"}"));
        return c;
    }

    private static void confirmar(int esperado, play.mvc.Http.Response r) {
        FunctionalTest.assertStatus(esperado, r);
    }
}
