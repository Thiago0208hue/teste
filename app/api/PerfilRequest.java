package api;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import models.Nivel;

/**
 * Dados do onboarding enviados pelo estudante. Curso e instituição são identificados pelo código.
 * O nível chega como texto para que um valor desconhecido vire erro de campo (o Gson ignoraria em silêncio).
 */
public class PerfilRequest {

    private String cursoCodigo;
    private String instituicaoSigla;
    private String formaIngresso;
    private String modalidadeIngresso;
    private String meta;
    private BigDecimal notaPretendida;
    private String nivel;
    private Integer minutosDiarios;
    private Set<String> dificuldades;
    private Boolean onboardingConcluido;

    public PerfilRequest() {
    }

    public String cursoCodigo() { return cursoCodigo; }
    public String instituicaoSigla() { return instituicaoSigla; }
    public String formaIngresso() { return formaIngresso; }
    public String modalidadeIngresso() { return modalidadeIngresso; }
    public String meta() { return meta; }
    public BigDecimal notaPretendida() { return notaPretendida; }
    public Integer minutosDiarios() { return minutosDiarios; }
    public Set<String> dificuldades() { return dificuldades; }
    public Boolean onboardingConcluido() { return onboardingConcluido; }

    /** O nível já convertido; só chamar depois de validar(). */
    public Nivel nivel() {
        return nivel == null ? null : Nivel.valueOf(nivel);
    }

    public void validar() {
        Map<String, String> campos = new LinkedHashMap<String, String>();
        limite(campos, "cursoCodigo", cursoCodigo, 40);
        limite(campos, "instituicaoSigla", instituicaoSigla, 30);
        limite(campos, "formaIngresso", formaIngresso, 40);
        limite(campos, "modalidadeIngresso", modalidadeIngresso, 80);
        limite(campos, "meta", meta, 60);
        if (notaPretendida != null
                && (notaPretendida.compareTo(BigDecimal.ZERO) < 0 || notaPretendida.compareTo(new BigDecimal("1000")) > 0)) {
            campos.put("notaPretendida", "A nota deve ficar entre 0 e 1000.");
        }
        if (nivel != null) {
            try {
                Nivel.valueOf(nivel);
            } catch (IllegalArgumentException e) {
                campos.put("nivel", "Nível inválido.");
            }
        }
        if (minutosDiarios != null && (minutosDiarios < 15 || minutosDiarios > 720)) {
            campos.put("minutosDiarios", "O tempo diário deve ficar entre 15 e 720 minutos.");
        }
        if (dificuldades != null) {
            if (dificuldades.size() > 12) {
                campos.put("dificuldades", "No máximo 12 dificuldades.");
            } else {
                for (String d : dificuldades) {
                    if (d == null || d.length() > 40) {
                        campos.put("dificuldades", "Cada dificuldade pode ter até 40 caracteres.");
                        break;
                    }
                }
            }
        }
        Validacao.lancarSeHouver(campos);
    }

    private static void limite(Map<String, String> campos, String nome, String valor, int max) {
        if (valor != null && valor.length() > max) {
            campos.put(nome, "Texto muito longo (máximo " + max + " caracteres).");
        }
    }
}
