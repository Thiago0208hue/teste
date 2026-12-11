package api;

import java.util.Map;
import java.util.regex.Pattern;

public class Validacao {

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+$");

    public static boolean emailValido(String email) {
        return email != null && EMAIL.matcher(email.trim()).matches();
    }

    public static void lancarSeHouver(Map<String, String> campos) {
        if (!campos.isEmpty()) {
            throw new NegocioException(400, "Dados inválidos.", campos);
        }
    }
}
