package api;

import java.util.Collections;
import java.util.Map;

/** Erro de regra de negócio, já com o status HTTP que deve ser devolvido (e, se houver, os campos inválidos). */
public class NegocioException extends RuntimeException {

    private final int status;
    private final Map<String, String> campos;

    public NegocioException(int status, String mensagem) {
        this(status, mensagem, Collections.<String, String>emptyMap());
    }

    public NegocioException(int status, String mensagem, Map<String, String> campos) {
        super(mensagem);
        this.status = status;
        this.campos = campos;
    }

    public int getStatus() { return status; }

    public Map<String, String> getCampos() { return campos; }
}
