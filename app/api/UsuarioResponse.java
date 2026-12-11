package api;

import models.Usuario;

/** Dados públicos do usuário: nunca inclui a senha nem o hash. */
public class UsuarioResponse {

    private final Long id;
    private final String nome;
    private final String email;

    public UsuarioResponse(Long id, String nome, String email) {
        this.id = id;
        this.nome = nome;
        this.email = email;
    }

    public static UsuarioResponse de(Usuario usuario) {
        return new UsuarioResponse(usuario.getId(), usuario.getNome(), usuario.getEmail());
    }

    public Long id() { return id; }
    public String nome() { return nome; }
    public String email() { return email; }
}
