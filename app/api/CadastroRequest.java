package api;

import java.nio.charset.Charset;
import java.util.LinkedHashMap;
import java.util.Map;

public class CadastroRequest {

    private String nome;
    private String email;
    private String senha;

    public CadastroRequest() {
    }

    public CadastroRequest(String nome, String email, String senha) {
        this.nome = nome;
        this.email = email;
        this.senha = senha;
    }

    public String getNome() { return nome; }
    public String getEmail() { return email; }
    public String getSenha() { return senha; }

    /** Lança 400 com a mensagem de cada campo inválido (a primeira de cada campo). */
    public void validar() {
        Map<String, String> campos = new LinkedHashMap<String, String>();
        if (vazio(nome)) campos.put("nome", "Informe o nome.");
        else if (nome.length() > 100) campos.put("nome", "Nome muito longo.");

        if (vazio(email)) campos.put("email", "Informe o e-mail.");
        else if (!Validacao.emailValido(email)) campos.put("email", "E-mail inválido.");
        else if (email.length() > 150) campos.put("email", "E-mail muito longo.");

        // Limite de 72 bytes (mantido do BCrypt do projeto Spring): evita senhas gigantes, que deixariam o hash caro demais
        if (vazio(senha)) campos.put("senha", "Informe a senha.");
        else if (senha.length() < 8 || senha.getBytes(Charset.forName("UTF-8")).length > 72) {
            campos.put("senha", "A senha deve ter de 8 a 72 caracteres.");
        }
        Validacao.lancarSeHouver(campos);
    }

    private static boolean vazio(String s) {
        return s == null || s.trim().isEmpty();
    }
}
