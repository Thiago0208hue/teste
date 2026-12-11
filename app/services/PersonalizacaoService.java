package services;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import api.NegocioException;
import api.NotaCorteResponse;
import api.RecomendacaoResponse;
import calculos.CalculadoraPrioridades;
import calculos.DesempenhoArea;
import calculos.EntradaPrioridades;
import calculos.OrigemPeso;
import calculos.PesoArea;
import models.AreaEnem;
import models.Curso;
import models.Instituicao;
import models.NotaCorte;
import models.PerfilEstudo;
import models.PesoInstituicao;
import repositories.NotaCorteRepository;
import repositories.PerfilEstudoRepository;
import repositories.PesoInstituicaoRepository;

/** Reúne os dados do estudante (perfil, pesos, notas de corte) e pede o cálculo à calculadora. */
public class PersonalizacaoService {

    private static final CalculadoraPrioridades CALCULADORA = new CalculadoraPrioridades();

    /**
     * Fluxo: busca o perfil, resolve os pesos, acha a nota de corte, junta tudo e chama a calculadora.
     * Tudo que for estimativa (e não dado oficial) gera um aviso para o estudante, nunca é escondido.
     */
    public static RecomendacaoResponse recomendar(String email, Map<String, DesempenhoArea> desempenhoInformado) {
        PerfilEstudo perfil = PerfilEstudoRepository.findByUsuarioEmail(email)
                .orElseThrow(() -> new NegocioException(404, "Perfil não encontrado."));
        Curso curso = perfil.getCurso();
        if (curso == null) {
            throw new NegocioException(409, "Conclua o onboarding para receber recomendações.");
        }
        Instituicao instituicao = perfil.getInstituicao();
        List<String> avisos = new ArrayList<String>();

        Map<AreaEnem, PesoArea> pesos = resolverPesos(curso, instituicao, avisos);
        NotaCorteResponse corte = buscarNotaCorte(perfil, avisos);
        BigDecimal notaAlvo = perfil.getNotaPretendida() != null
                ? perfil.getNotaPretendida()
                : corte == null ? null : corte.nota();
        avisarNotaAbaixoDoCorte(perfil.getNotaPretendida(), corte, avisos);

        EntradaPrioridades entrada = new EntradaPrioridades(pesos, agruparDificuldades(perfil),
                perfil.getNivel(), perfil.getMinutosDiarios(), converterDesempenho(desempenhoInformado), notaAlvo);
        avisarTempo(perfil.getMinutosDiarios(), avisos);

        // Honestidade com os dados: se algum peso não é oficial, a tela precisa dizer isso.
        for (PesoArea p : pesos.values()) {
            if (p.origem() != OrigemPeso.INSTITUICAO_OFICIAL) {
                avisos.add("Parte dos pesos é estimativa do Nivora, não peso oficial de edital. Consulte sempre o edital da instituição.");
                break;
            }
        }
        return new RecomendacaoResponse(CALCULADORA.calcular(entrada), corte, perfil.getNotaPretendida(), avisos);
    }

    /** Peso da instituição (ano mais recente) quando existir; senão, a estimativa do curso. */
    private static Map<AreaEnem, PesoArea> resolverPesos(Curso curso, Instituicao instituicao, List<String> avisos) {
        Map<AreaEnem, PesoArea> pesos = new EnumMap<AreaEnem, PesoArea>(AreaEnem.class);
        for (AreaEnem area : AreaEnem.values()) {
            pesos.put(area, new PesoArea(curso.pesoDaArea(area), OrigemPeso.CURSO_ESTIMADO,
                    "estimativa do Nivora para " + curso.getNome()));
        }
        if (instituicao == null) {
            avisos.add("Nenhuma instituição escolhida: usando os pesos estimados do curso.");
            return pesos;
        }
        // Pode haver pesos de vários anos para a mesma área; vale o mais recente.
        Map<AreaEnem, PesoInstituicao> maisRecentes = new EnumMap<AreaEnem, PesoInstituicao>(AreaEnem.class);
        for (PesoInstituicao peso : PesoInstituicaoRepository.findByCursoIdAndInstituicaoId(curso.getId(), instituicao.getId())) {
            PesoInstituicao atual = maisRecentes.get(peso.getArea());
            if (atual == null || peso.getAno() > atual.getAno()) {
                maisRecentes.put(peso.getArea(), peso);
            }
        }
        if (maisRecentes.isEmpty()) {
            avisos.add("Ainda não há pesos de " + instituicao.getNome() + " para " + curso.getNome()
                    + " cadastrados; usando os pesos estimados do curso.");
        }
        for (Map.Entry<AreaEnem, PesoInstituicao> e : maisRecentes.entrySet()) {
            PesoInstituicao peso = e.getValue();
            pesos.put(e.getKey(), new PesoArea(
                    Math.max(0, Math.min(5, peso.getPeso().doubleValue())),
                    peso.isEstimado() ? OrigemPeso.INSTITUICAO_ESTIMADO : OrigemPeso.INSTITUICAO_OFICIAL,
                    instituicao.getNome() + " " + peso.getAno() + (peso.isEstimado() ? ", estimativa" : "")
                            + " (fonte: " + peso.getFonte() + ")"));
        }
        return pesos;
    }

    /** Nota de corte mais recente da modalidade escolhida; sem correspondência, não usa nenhuma. */
    private static NotaCorteResponse buscarNotaCorte(PerfilEstudo perfil, List<String> avisos) {
        if (perfil.getInstituicao() == null || perfil.getModalidadeIngresso() == null) {
            return null;
        }
        NotaCorteResponse corte = null;
        // A lista vem do ano mais recente para o mais antigo: vale a primeira da modalidade escolhida.
        for (NotaCorte n : NotaCorteRepository.findByCursoIdAndInstituicaoIdOrderByAnoDesc(
                perfil.getCurso().getId(), perfil.getInstituicao().getId())) {
            if (n.getModalidade().equalsIgnoreCase(perfil.getModalidadeIngresso())) {
                corte = NotaCorteResponse.de(n);
                break;
            }
        }
        if (corte == null) {
            avisos.add("Não há nota de corte cadastrada para a modalidade \"" + perfil.getModalidadeIngresso()
                    + "\"; consulte o edital da instituição.");
        } else {
            avisos.add("Nota de corte de referência: " + corte.nota().toPlainString() + " (" + corte.ano() + ", "
                    + corte.modalidade() + ")" + (corte.estimado() ? ", estimativa" : "")
                    + " — fonte: " + corte.fonte() + ".");
        }
        return corte;
    }

    private static void avisarNotaAbaixoDoCorte(BigDecimal notaDesejada, NotaCorteResponse corte, List<String> avisos) {
        if (notaDesejada != null && corte != null && notaDesejada.compareTo(corte.nota()) < 0) {
            avisos.add("Sua nota desejada (" + notaDesejada.toPlainString()
                    + ") está abaixo da nota de corte de referência (" + corte.nota().toPlainString() + ").");
        }
    }

    private static void avisarTempo(Integer minutos, List<String> avisos) {
        int ajuste = CalculadoraPrioridades.ajusteTempo(minutos);
        if (ajuste > 0) {
            avisos.add("Com pouco tempo por dia, o Nivora destaca só o essencial como prioridade alta.");
        } else if (ajuste < 0) {
            avisos.add("Com bastante tempo por dia, o Nivora destaca mais áreas como prioridade.");
        }
    }

    static Map<AreaEnem, List<String>> agruparDificuldades(PerfilEstudo perfil) {
        Map<AreaEnem, List<String>> porArea = new EnumMap<AreaEnem, List<String>>(AreaEnem.class);
        List<String> ordenadas = new ArrayList<String>(perfil.getDificuldades());
        java.util.Collections.sort(ordenadas);
        for (String disciplina : ordenadas) {
            AreaEnem area = AreaEnem.daDisciplina(disciplina).orElse(null);
            if (area != null) {
                if (!porArea.containsKey(area)) {
                    porArea.put(area, new ArrayList<String>());
                }
                porArea.get(area).add(disciplina);
            }
        }
        return porArea;
    }

    private static Map<AreaEnem, DesempenhoArea> converterDesempenho(Map<String, DesempenhoArea> informado) {
        Map<AreaEnem, DesempenhoArea> convertido = new EnumMap<AreaEnem, DesempenhoArea>(AreaEnem.class);
        if (informado == null) {
            return convertido;
        }
        for (Map.Entry<String, DesempenhoArea> e : informado.entrySet()) {
            AreaEnem area;
            try {
                area = AreaEnem.valueOf(e.getKey().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ex) {
                throw new NegocioException(400, "Área desconhecida: " + e.getKey());
            }
            if (e.getValue().acertos() > e.getValue().respondidas()) {
                throw new NegocioException(400, "Acertos não podem superar as questões respondidas.");
            }
            convertido.put(area, e.getValue());
        }
        return convertido;
    }
}
