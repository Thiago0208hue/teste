package services;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;
import java.util.TreeMap;
import java.util.Locale;
import java.util.Map;

import api.NegocioException;
import calculos.DesempenhoArea;
import api.DesempenhoDtos.AreaDesempenho;
import api.DesempenhoDtos.AssuntoDesempenho;
import api.DesempenhoDtos.DesempenhoResponse;
import api.DesempenhoDtos.DiaDesempenho;
import api.DesempenhoDtos.Gamificacao;
import calculos.AssuntoStats;
import calculos.CalculadoraProgresso;
import models.Usuario;
import repositories.RedacaoRepository;
import repositories.RespostaQuestaoRepository;
import repositories.UsuarioRepository;

public class DesempenhoService {

    /**
     * Desempenho por área, lido das respostas gravadas no banco. É por aqui que o que o estudante errou
     * hoje muda as prioridades e o plano de amanhã.
     */
    public static Map<String, DesempenhoArea> porArea(String email) {
        Usuario usuario = UsuarioRepository.findByEmail(email)
                .orElseThrow(() -> new NegocioException(404, "Usuário não encontrado."));
        Map<String, DesempenhoArea> mapa = new LinkedHashMap<String, DesempenhoArea>();
        for (RespostaQuestaoRepository.AreaAgregado a : RespostaQuestaoRepository.agregadoPorArea(usuario.getId())) {
            mapa.put(a.getArea().name().toLowerCase(Locale.ROOT),
                    new DesempenhoArea(a.getRespondidas().intValue(), a.getAcertos().intValue()));
        }
        return mapa;
    }

    private static final int JANELA_DIAS = 365;
    private static final int DIAS_EXIBIDOS = 14;
    private static final CalculadoraProgresso CALCULADORA = new CalculadoraProgresso();

    /** Lê as respostas gravadas e monta o desempenho do estudante; o servidor é a fonte da verdade. */
    public static DesempenhoResponse resumo(String email) {
        return resumo(email, LocalDate.now());
    }

    static DesempenhoResponse resumo(String email, LocalDate hoje) {
        Usuario usuario = UsuarioRepository.findByEmail(email)
                .orElseThrow(() -> new NegocioException(404, "Usuário não encontrado."));

        List<RespostaQuestaoRepository.AreaAgregado> brutasArea = RespostaQuestaoRepository.agregadoPorArea(usuario.getId());
        Collections.sort(brutasArea, new Comparator<RespostaQuestaoRepository.AreaAgregado>() {
            public int compare(RespostaQuestaoRepository.AreaAgregado a, RespostaQuestaoRepository.AreaAgregado b) {
                return a.getArea().ordinal() - b.getArea().ordinal();
            }
        });
        List<AreaDesempenho> areas = new ArrayList<AreaDesempenho>();
        for (RespostaQuestaoRepository.AreaAgregado a : brutasArea) {
            areas.add(new AreaDesempenho(a.getArea().name(), a.getArea().getRotulo(), a.getRespondidas().intValue(),
                    a.getAcertos().intValue(), percentual(a.getAcertos(), a.getRespondidas())));
        }

        List<RespostaQuestaoRepository.AssuntoAgregado> brutosAssunto = RespostaQuestaoRepository.agregadoPorAssunto(usuario.getId());
        Collections.sort(brutosAssunto, new Comparator<RespostaQuestaoRepository.AssuntoAgregado>() {
            public int compare(RespostaQuestaoRepository.AssuntoAgregado a, RespostaQuestaoRepository.AssuntoAgregado b) {
                int c = a.getArea().ordinal() - b.getArea().ordinal();
                return c != 0 ? c : a.getAssunto().compareTo(b.getAssunto());
            }
        });
        List<AssuntoDesempenho> assuntos = new ArrayList<AssuntoDesempenho>();
        for (RespostaQuestaoRepository.AssuntoAgregado a : brutosAssunto) {
            assuntos.add(new AssuntoDesempenho(a.getArea().name(), a.getAssunto(), a.getRespondidas().intValue(),
                    a.getAcertos().intValue(), percentual(a.getAcertos(), a.getRespondidas())));
        }

        int total = 0;
        int acertos = 0;
        for (AreaDesempenho a : areas) {
            total += a.respondidas();
            acertos += a.acertos();
        }

        // Agrupa as respostas por dia (janela de 1 ano) para a sequência de estudos e o gráfico de evolução.
        Map<LocalDate, int[]> porDia = new TreeMap<LocalDate, int[]>();
        for (RespostaQuestaoRepository.InstanteResposta r : RespostaQuestaoRepository.findByUsuarioIdAndRespondidaEmAfter(
                usuario.getId(), hoje.minusDays(JANELA_DIAS).atStartOfDay())) {
            LocalDate dia = r.getRespondidaEm().toLocalDate();
            int[] c = porDia.get(dia);
            if (c == null) {
                c = new int[2];
                porDia.put(dia, c);
            }
            c[0]++;
            if (r.getCorreta()) c[1]++;
        }
        Set<LocalDate> dias = new HashSet<LocalDate>(porDia.keySet());
        List<DiaDesempenho> ultimos = new ArrayList<DiaDesempenho>();
        LocalDate primeiroExibido = hoje.minusDays(DIAS_EXIBIDOS - 1);
        for (Map.Entry<LocalDate, int[]> e : porDia.entrySet()) {
            if (!e.getKey().isBefore(primeiroExibido)) {
                ultimos.add(new DiaDesempenho(e.getKey().toString(), e.getValue()[0], e.getValue()[1],
                        percentual(e.getValue()[1], e.getValue()[0])));
            }
        }

        // XP conta questões DIFERENTES acertadas: repetir a mesma questão não infla o XP.
        int qtdRedacoes = (int) RedacaoRepository.countByUsuarioId(usuario.getId());
        int xp = CALCULADORA.xp((int) RespostaQuestaoRepository.questoesDistintasAcertadas(usuario.getId()), qtdRedacoes);
        Gamificacao gam = new Gamificacao(xp, CALCULADORA.nivel(xp), CALCULADORA.xpNoNivel(xp),
                CALCULADORA.conquistas(xp, CALCULADORA.maiorSequencia(dias), total, qtdRedacoes));

        List<AssuntoStats> stats = new ArrayList<AssuntoStats>();
        for (AssuntoDesempenho a : assuntos) {
            stats.add(new AssuntoStats(a.assunto(), a.respondidas(), a.acertos()));
        }
        AssuntoDesempenho fraco = null;
        AssuntoStats f = CALCULADORA.assuntoMaisFraco(stats).orElse(null);
        if (f != null) {
            for (AssuntoDesempenho a : assuntos) {
                if (a.assunto().equals(f.assunto())) {
                    fraco = a;
                    break;
                }
            }
        }

        return new DesempenhoResponse(total, acertos, percentual(acertos, total),
                CALCULADORA.sequenciaAtual(dias, hoje), qtdRedacoes, areas, assuntos, ultimos, fraco, gam);
    }

    static int percentual(long acertos, long respondidas) {
        return respondidas == 0 ? 0 : (int) Math.round(100.0 * acertos / respondidas);
    }
}
