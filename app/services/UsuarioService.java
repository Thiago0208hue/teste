package services;

import java.util.Locale;
import java.util.Optional;

import api.CadastroRequest;
import api.NegocioException;
import api.UsuarioResponse;
import models.PerfilEstudo;
import models.Usuario;
import repositories.Dao;
import repositories.PerfilEstudoRepository;
import repositories.UsuarioRepository;
import seguranca.Senhas;

public class UsuarioService {

    /**
     * O e-mail é normalizado (sem espaços, minúsculo) para "Ana@x.com" e "ana@x.com" não virarem duas
     * contas. A senha vira hash PBKDF2 antes de ir ao banco. Todo usuário nasce com um perfil de estudo
     * vazio, que o onboarding preenche depois.
     */
    public static UsuarioResponse cadastrar(CadastroRequest pedido) {
        String email = normalizarEmail(pedido.getEmail());
        if (UsuarioRepository.existsByEmail(email)) {
            throw new NegocioException(409, "E-mail já cadastrado.");
        }
        Usuario usuario = Dao.salvarEEnviar(new Usuario(pedido.getNome().trim(), email, Senhas.hash(pedido.getSenha())));
        PerfilEstudoRepository.save(new PerfilEstudo(usuario));
        return UsuarioResponse.de(usuario);
    }

    public static UsuarioResponse buscarPorEmail(String email) {
        return UsuarioRepository.findByEmail(email)
                .map(UsuarioResponse::de)
                .orElseThrow(() -> new NegocioException(404, "Usuário não encontrado."));
    }

    public static String normalizarEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    /**
     * Confere e-mail e senha. Falha de senha e e-mail inexistente dão o mesmo erro (mesma mensagem e
     * tempo parecido), para ninguém descobrir quais e-mails têm conta.
     */
    public static Usuario autenticar(String email, String senha) {
        Optional<Usuario> usuario = UsuarioRepository.findByEmail(email);
        if (!usuario.isPresent()) {
            Senhas.gastarTempo(senha);
            throw new NegocioException(401, "E-mail ou senha inválidos.");
        }
        if (!Senhas.confere(senha, usuario.get().getSenhaHash())) {
            throw new NegocioException(401, "E-mail ou senha inválidos.");
        }
        return usuario.get();
    }
}
