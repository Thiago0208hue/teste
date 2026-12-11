package api;

import java.util.LinkedHashMap;
import java.util.Map;

public class LoginRequest {

    private String email;
    private String senha;

    public LoginRequest() {
    }

    public String getEmail() { return email; }
    public String getSenha() { return senha; }

    public void validar() {
        Map<String, String> campos = new LinkedHashMap<String, String>();
        if (email == null || email.trim().isEmpty()) campos.put("email", "Informe o e-mail.");
        else if (email.length() > 150) campos.put("email", "E-mail muito longo.");
        if (senha == null || senha.trim().isEmpty()) campos.put("senha", "Informe a senha.");
        else if (senha.length() > 128) campos.put("senha", "Senha muito longa.");
        Validacao.lancarSeHouver(campos);
    }
}
