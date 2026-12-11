package api;

/** Leitura de parâmetros da rota. */
public class Parametros {

    /** Id numérico da rota; texto que não seja número vira 400 (e não 404). */
    public static Long id(String texto) {
        try {
            long valor = Long.parseLong(texto);
            if (valor < 1) {
                throw new NegocioException(400, "Parâmetro inválido.");
            }
            return valor;
        } catch (NumberFormatException e) {
            throw new NegocioException(400, "Parâmetro inválido.");
        }
    }
}
