package api;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import models.OrigemQuestao;
import models.TipoSimulado;

/** Entrada e saída do módulo de questões. Os nomes dos campos são os mesmos do projeto Spring. */
public final class QuestaoDtos {

    private QuestaoDtos() {
    }

    private static final Pattern LETRA_QUALQUER_CAIXA = Pattern.compile("[A-Ea-e]");
    private static final Pattern LETRA_MAIUSCULA = Pattern.compile("[A-E]");

    // ------------------------------ saída ------------------------------

    public static final class AlternativaResponse {
        private final String letra;
        private final String texto;

        public AlternativaResponse(String letra, String texto) {
            this.letra = letra;
            this.texto = texto;
        }

        public String letra() { return letra; }
        public String texto() { return texto; }
    }

    /** Questão SEM gabarito: o gabarito só sai depois de o estudante responder. */
    public static final class QuestaoResponse {
        private final Long id;
        private final String area;
        private final String disciplina;
        private final String assunto;
        private final String dificuldade;
        private final Integer ano;
        private final String origem;
        private final String fonte;
        private final String enunciado;
        private final List<AlternativaResponse> alternativas;

        public QuestaoResponse(Long id, String area, String disciplina, String assunto, String dificuldade, Integer ano,
                               String origem, String fonte, String enunciado, List<AlternativaResponse> alternativas) {
            this.id = id;
            this.area = area;
            this.disciplina = disciplina;
            this.assunto = assunto;
            this.dificuldade = dificuldade;
            this.ano = ano;
            this.origem = origem;
            this.fonte = fonte;
            this.enunciado = enunciado;
            this.alternativas = alternativas;
        }

        public Long id() { return id; }
        public String origem() { return origem; }
    }

    public static final class CatalogoResponse {
        private final String area;
        private final String disciplina;
        private final String assunto;
        private final Integer ano;
        private final long quantidade;

        public CatalogoResponse(String area, String disciplina, String assunto, Integer ano, long quantidade) {
            this.area = area;
            this.disciplina = disciplina;
            this.assunto = assunto;
            this.ano = ano;
            this.quantidade = quantidade;
        }
    }

    public static final class CorrecaoResponse {
        private final Long questaoId;
        private final String letraEscolhida;
        private final boolean acertou;
        private final String letraCorreta;
        private final String resolucao;

        public CorrecaoResponse(Long questaoId, String letraEscolhida, boolean acertou, String letraCorreta, String resolucao) {
            this.questaoId = questaoId;
            this.letraEscolhida = letraEscolhida;
            this.acertou = acertou;
            this.letraCorreta = letraCorreta;
            this.resolucao = resolucao;
        }

        public boolean acertou() { return acertou; }
        public String letraCorreta() { return letraCorreta; }
    }

    /** Questão já respondida, com gabarito (usada na revisão de erros). */
    public static final class RevisaoResponse {
        private final QuestaoResponse questao;
        private final String letraEscolhida;
        private final String letraCorreta;
        private final String resolucao;
        private final LocalDateTime respondidaEm;

        public RevisaoResponse(QuestaoResponse questao, String letraEscolhida, String letraCorreta, String resolucao,
                               LocalDateTime respondidaEm) {
            this.questao = questao;
            this.letraEscolhida = letraEscolhida;
            this.letraCorreta = letraCorreta;
            this.resolucao = resolucao;
            this.respondidaEm = respondidaEm;
        }
    }

    public static final class SimuladoResponse {
        private final Long id;
        private final String tipo;
        private final String area;
        private final LocalDateTime criadoEm;
        private final boolean finalizado;
        private final List<QuestaoResponse> questoes;
        private final List<String> respondidas;

        public SimuladoResponse(Long id, String tipo, String area, LocalDateTime criadoEm, boolean finalizado,
                                List<QuestaoResponse> questoes, List<String> respondidas) {
            this.id = id;
            this.tipo = tipo;
            this.area = area;
            this.criadoEm = criadoEm;
            this.finalizado = finalizado;
            this.questoes = questoes;
            this.respondidas = respondidas;
        }

        public Long id() { return id; }
        public List<QuestaoResponse> questoes() { return questoes; }
    }

    public static final class SimuladoResumo {
        private final Long id;
        private final String tipo;
        private final String area;
        private final LocalDateTime criadoEm;
        private final LocalDateTime finalizadoEm;
        private final int total;

        public SimuladoResumo(Long id, String tipo, String area, LocalDateTime criadoEm, LocalDateTime finalizadoEm, int total) {
            this.id = id;
            this.tipo = tipo;
            this.area = area;
            this.criadoEm = criadoEm;
            this.finalizadoEm = finalizadoEm;
            this.total = total;
        }
    }

    public static final class ItemResultado {
        private final Long questaoId;
        private final String assunto;
        private final String letraEscolhida;
        private final String letraCorreta;
        private final boolean acertou;
        private final String resolucao;

        public ItemResultado(Long questaoId, String assunto, String letraEscolhida, String letraCorreta, boolean acertou,
                             String resolucao) {
            this.questaoId = questaoId;
            this.assunto = assunto;
            this.letraEscolhida = letraEscolhida;
            this.letraCorreta = letraCorreta;
            this.acertou = acertou;
            this.resolucao = resolucao;
        }
    }

    public static final class ResultadoSimulado {
        private final Long id;
        private final int total;
        private final int acertos;
        private final int emBranco;
        private final List<ItemResultado> itens;

        public ResultadoSimulado(Long id, int total, int acertos, int emBranco, List<ItemResultado> itens) {
            this.id = id;
            this.total = total;
            this.acertos = acertos;
            this.emBranco = emBranco;
            this.itens = itens;
        }
    }

    // ------------------------------ entrada ------------------------------

    public static final class PraticaRequest {
        private String area;
        private String disciplina;
        private String assunto;
        private Integer ano;
        private String dificuldade;
        private Integer quantidade;

        public String area() { return area; }
        public String disciplina() { return disciplina; }
        public String assunto() { return assunto; }
        public Integer ano() { return ano; }
        public String dificuldade() { return dificuldade; }
        public Integer quantidade() { return quantidade; }

        public void validar() {
            Map<String, String> campos = new LinkedHashMap<String, String>();
            if (quantidade != null && (quantidade < 1 || quantidade > 50)) {
                campos.put("quantidade", "A quantidade deve ficar entre 1 e 50.");
            }
            Validacao.lancarSeHouver(campos);
        }
    }

    public static final class RespostaRequest {
        private String letra;

        public String letra() { return letra; }

        public void validar() {
            Map<String, String> campos = new LinkedHashMap<String, String>();
            if (letra == null || letra.trim().isEmpty()) {
                campos.put("letra", "Informe a alternativa.");
            } else if (!LETRA_QUALQUER_CAIXA.matcher(letra).matches()) {
                campos.put("letra", "A alternativa deve ser uma letra de A a E.");
            }
            Validacao.lancarSeHouver(campos);
        }
    }

    public static final class SimuladoRequest {
        private String tipo;
        private String area;
        private Integer quantidade;

        public String area() { return area; }
        public Integer quantidade() { return quantidade; }

        /** O tipo já convertido; só chamar depois de validar(). */
        public TipoSimulado tipo() { return TipoSimulado.valueOf(tipo); }

        public void validar() {
            Map<String, String> campos = new LinkedHashMap<String, String>();
            if (tipo == null || tipo.trim().isEmpty()) {
                campos.put("tipo", "Informe o tipo do simulado.");
            } else {
                try {
                    TipoSimulado.valueOf(tipo);
                } catch (IllegalArgumentException e) {
                    campos.put("tipo", "Tipo de simulado inválido.");
                }
            }
            if (quantidade != null && (quantidade < 1 || quantidade > 90)) {
                campos.put("quantidade", "A quantidade deve ficar entre 1 e 90.");
            }
            Validacao.lancarSeHouver(campos);
        }
    }

    public static final class AlternativaAdmin {
        private String letra;
        private String texto;
        private boolean correta;

        public String letra() { return letra; }
        public String texto() { return texto; }
        public boolean correta() { return correta; }
    }

    public static final class QuestaoAdminRequest {
        private String area;
        private String disciplina;
        private String assunto;
        private String dificuldade;
        private Integer ano;
        private String origem;
        private String fonte;
        private String enunciado;
        private String resolucao;
        private List<AlternativaAdmin> alternativas;

        public String area() { return area; }
        public String disciplina() { return disciplina; }
        public String assunto() { return assunto; }
        public String dificuldade() { return dificuldade; }
        public Integer ano() { return ano; }
        public String fonte() { return fonte; }
        public String enunciado() { return enunciado; }
        public String resolucao() { return resolucao; }
        public List<AlternativaAdmin> alternativas() { return alternativas; }

        /** A origem já convertida; só chamar depois de validar(). */
        public OrigemQuestao origem() { return OrigemQuestao.valueOf(origem); }

        public void validar() {
            Map<String, String> campos = new LinkedHashMap<String, String>();
            if (vazio(area)) campos.put("area", "Informe a área.");
            if (vazio(disciplina)) campos.put("disciplina", "Informe a disciplina.");
            else if (disciplina.length() > 40) campos.put("disciplina", "Disciplina muito longa.");
            if (vazio(assunto)) campos.put("assunto", "Informe o assunto.");
            else if (assunto.length() > 80) campos.put("assunto", "Assunto muito longo.");
            if (ano != null && (ano < 1998 || ano > 2100)) campos.put("ano", "Ano inválido.");
            if (vazio(origem)) {
                campos.put("origem", "Informe a origem da questão.");
            } else {
                try {
                    OrigemQuestao.valueOf(origem);
                } catch (IllegalArgumentException e) {
                    campos.put("origem", "Origem inválida.");
                }
            }
            if (fonte != null && fonte.length() > 200) campos.put("fonte", "Fonte muito longa.");
            if (vazio(enunciado)) campos.put("enunciado", "Informe o enunciado.");
            else if (enunciado.length() > 6000) campos.put("enunciado", "Enunciado muito longo.");
            if (resolucao != null && resolucao.length() > 3000) campos.put("resolucao", "Resolução muito longa.");
            if (alternativas == null || alternativas.size() < 2 || alternativas.size() > 5) {
                campos.put("alternativas", "Informe de 2 a 5 alternativas.");
            } else {
                for (int i = 0; i < alternativas.size(); i++) {
                    AlternativaAdmin a = alternativas.get(i);
                    if (a == null || vazio(a.letra) || !LETRA_MAIUSCULA.matcher(a.letra).matches()) {
                        campos.put("alternativas[" + i + "].letra", "A letra deve ser de A a E (maiúscula).");
                    }
                    if (a == null || vazio(a.texto)) {
                        campos.put("alternativas[" + i + "].texto", "Informe o texto da alternativa.");
                    } else if (a.texto.length() > 1000) {
                        campos.put("alternativas[" + i + "].texto", "Texto muito longo.");
                    }
                }
            }
            Validacao.lancarSeHouver(campos);
        }

        private static boolean vazio(String s) {
            return s == null || s.trim().isEmpty();
        }
    }
}
