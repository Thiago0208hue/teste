package api;

import java.math.BigDecimal;
import java.util.Set;
import java.util.TreeSet;

import models.Nivel;
import models.PerfilEstudo;

public class PerfilResponse {

    private final String cursoCodigo;
    private final String cursoNome;
    private final String instituicaoSigla;
    private final String instituicaoNome;
    private final String formaIngresso;
    private final String modalidadeIngresso;
    private final String meta;
    private final BigDecimal notaPretendida;
    private final Nivel nivel;
    private final Integer minutosDiarios;
    private final Set<String> dificuldades;
    private final boolean onboardingConcluido;

    public PerfilResponse(String cursoCodigo, String cursoNome, String instituicaoSigla, String instituicaoNome,
                          String formaIngresso, String modalidadeIngresso, String meta, BigDecimal notaPretendida,
                          Nivel nivel, Integer minutosDiarios, Set<String> dificuldades, boolean onboardingConcluido) {
        this.cursoCodigo = cursoCodigo;
        this.cursoNome = cursoNome;
        this.instituicaoSigla = instituicaoSigla;
        this.instituicaoNome = instituicaoNome;
        this.formaIngresso = formaIngresso;
        this.modalidadeIngresso = modalidadeIngresso;
        this.meta = meta;
        this.notaPretendida = notaPretendida;
        this.nivel = nivel;
        this.minutosDiarios = minutosDiarios;
        this.dificuldades = dificuldades;
        this.onboardingConcluido = onboardingConcluido;
    }

    /** Curso e instituição são carregados sob demanda: chamar com o EntityManager da requisição aberto. */
    public static PerfilResponse de(PerfilEstudo p) {
        return new PerfilResponse(
                p.getCurso() == null ? null : p.getCurso().getCodigo(),
                p.getCurso() == null ? null : p.getCurso().getNome(),
                p.getInstituicao() == null ? null : p.getInstituicao().getSigla(),
                p.getInstituicao() == null ? null : p.getInstituicao().getNome(),
                p.getFormaIngresso(),
                p.getModalidadeIngresso(),
                p.getMeta(),
                p.getNotaPretendida(),
                p.getNivel(),
                p.getMinutosDiarios(),
                new TreeSet<String>(p.getDificuldades()),
                p.isOnboardingConcluido());
    }

    public String cursoCodigo() { return cursoCodigo; }
    public String cursoNome() { return cursoNome; }
    public String instituicaoSigla() { return instituicaoSigla; }
    public String instituicaoNome() { return instituicaoNome; }
    public String formaIngresso() { return formaIngresso; }
    public String modalidadeIngresso() { return modalidadeIngresso; }
    public String meta() { return meta; }
    public BigDecimal notaPretendida() { return notaPretendida; }
    public Nivel nivel() { return nivel; }
    public Integer minutosDiarios() { return minutosDiarios; }
    public Set<String> dificuldades() { return dificuldades; }
    public boolean onboardingConcluido() { return onboardingConcluido; }
}
