package services;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import api.NegocioException;
import api.QuestaoDtos.AlternativaResponse;
import api.QuestaoDtos.CatalogoResponse;
import api.QuestaoDtos.CorrecaoResponse;
import api.QuestaoDtos.PraticaRequest;
import api.QuestaoDtos.QuestaoResponse;
import api.QuestaoDtos.RevisaoResponse;
import calculos.SeletorDeQuestoes;
import calculos.Uso;
import models.Alternativa;
import models.AreaEnem;
import models.CatalogoItem;
import models.Dificuldade;
import models.Questao;
import models.RespostaQuestao;
import models.Simulado;
import models.Usuario;
import repositories.QuestaoRepository;
import repositories.RespostaQuestaoRepository;
import repositories.SimuladoRepository;
import repositories.UsuarioRepository;

public class QuestaoService {

    static final int LIMITE_PADRAO = 10;
    static final int LIMITE_REVISAO = 30;

    private static final SeletorDeQuestoes SELETOR = new SeletorDeQuestoes(new Random());

    public static List<CatalogoResponse> catalogo() {
        List<CatalogoResponse> saida = new ArrayList<CatalogoResponse>();
        for (CatalogoItem c : QuestaoRepository.catalogo()) {
            saida.add(new CatalogoResponse(c.area().name(), c.disciplina(), c.assunto(), c.ano(), c.quantidade()));
        }
        return saida;
    }

    /**
     * Sorteia questões que atendem aos filtros e ainda não foram "gastas" pelo estudante.
     * O QuestaoResponse não leva o gabarito: ele só aparece depois que a pessoa responde.
     */
    public static List<QuestaoResponse> praticar(String email, PraticaRequest p) {
        Usuario usuario = usuario(email);
        int quantidade = p.quantidade() == null ? LIMITE_PADRAO : p.quantidade();
        List<Long> ids = QuestaoRepository.idsAtivos(areaOuNull(p.area()), vazioParaNull(p.disciplina()),
                vazioParaNull(p.assunto()), p.ano(), dificuldadeOuNull(p.dificuldade()));
        List<Long> escolhidas = SELETOR.selecionar(ids, usos(usuario.getId(), ids), quantidade);
        List<QuestaoResponse> saida = new ArrayList<QuestaoResponse>();
        for (Long id : escolhidas) {
            saida.add(paraResponse(QuestaoRepository.findById(id).get()));
        }
        return saida;
    }

    public static CorrecaoResponse responder(String email, Long questaoId, String letra) {
        Usuario usuario = usuario(email);
        Questao questao = buscarAtiva(questaoId);
        // Correção da versão Spring: a prática devolve o gabarito na hora. Se a questão estiver num simulado
        // ainda aberto do estudante, isso revelaria a resposta de uma prova em andamento; por isso é barrado.
        if (SimuladoRepository.existeAbertoComQuestao(usuario.getId(), questaoId)) {
            throw new NegocioException(409, "Esta questão está em um simulado em andamento. Responda por ele.");
        }
        return registrar(usuario, questao, null, letra);
    }

    /** Questões em que a resposta mais recente do estudante foi errada. */
    public static List<RevisaoResponse> revisao(String email) {
        Usuario usuario = usuario(email);
        List<RevisaoResponse> saida = new ArrayList<RevisaoResponse>();
        for (Long id : RespostaQuestaoRepository.idsComUltimoErro(usuario.getId(), LIMITE_REVISAO)) {
            Questao q = QuestaoRepository.findById(id).get();
            RespostaQuestao r = RespostaQuestaoRepository.findFirstByUsuarioIdAndQuestaoIdOrderByIdDesc(usuario.getId(), id).get();
            saida.add(new RevisaoResponse(paraResponse(q), r.getLetraEscolhida(), q.getCorreta().getLetra(),
                    q.getResolucao(), r.getRespondidaEm()));
        }
        return saida;
    }

    // ---- usado também pelo SimuladoService ----

    /**
     * Único ponto que grava uma resposta (prática ou simulado). Tudo que o sistema "sabe" do desempenho do
     * estudante nasce daqui: ninguém informa acertos pelo navegador. Valida antes de gravar.
     */
    static CorrecaoResponse registrar(Usuario usuario, Questao questao, Simulado simulado, String letraInformada) {
        String letra = letraInformada.toUpperCase();
        Alternativa escolhida = questao.alternativaDaLetra(letra).orElse(null);
        if (escolhida == null) {
            throw new NegocioException(400, "Alternativa inexistente.");
        }
        boolean acertou = escolhida.isCorreta();
        RespostaQuestaoRepository.save(new RespostaQuestao(usuario, questao, simulado, letra, acertou));
        return new CorrecaoResponse(questao.getId(), letra, acertou, questao.getCorreta().getLetra(), questao.getResolucao());
    }

    /** Quantas vezes e quando o estudante respondeu cada questão (só as que já respondeu). */
    static Map<Long, Uso> usos(Long usuarioId, List<Long> ids) {
        Map<Long, Uso> mapa = new HashMap<Long, Uso>();
        if (ids.isEmpty()) return mapa;
        for (RespostaQuestaoRepository.UsoProjecao u : RespostaQuestaoRepository.usoDasQuestoes(usuarioId, ids)) {
            mapa.put(u.getQuestaoId(), new Uso(u.getVezes().intValue(), u.getUltima()));
        }
        return mapa;
    }

    static Questao buscarAtiva(Long id) {
        Questao q = QuestaoRepository.findById(id).orElse(null);
        if (q == null || !q.isAtiva()) {
            throw new NegocioException(404, "Questão não encontrada.");
        }
        return q;
    }

    static Usuario usuario(String email) {
        return UsuarioRepository.findByEmail(email).orElseThrow(() -> new NegocioException(401, "Sessão inválida."));
    }

    public static QuestaoResponse paraResponse(Questao q) {
        List<AlternativaResponse> alternativas = new ArrayList<AlternativaResponse>();
        for (Alternativa a : q.getAlternativas()) {
            alternativas.add(new AlternativaResponse(a.getLetra(), a.getTexto()));
        }
        return new QuestaoResponse(q.getId(), q.getArea().name(), q.getDisciplina(), q.getAssunto(),
                q.getDificuldade() == null ? null : q.getDificuldade().name(), q.getAno(),
                q.getOrigem().getRotulo(), q.getFonte(), q.getEnunciado(), alternativas);
    }

    static AreaEnem areaOuNull(String chave) {
        if (chave == null || chave.trim().isEmpty()) return null;
        AreaEnem area = AreaEnem.daChave(chave).orElse(null);
        if (area == null) throw new NegocioException(400, "Área inválida.");
        return area;
    }

    static Dificuldade dificuldadeOuNull(String valor) {
        if (valor == null || valor.trim().isEmpty()) return null;
        try {
            return Dificuldade.valueOf(valor.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new NegocioException(400, "Dificuldade inválida.");
        }
    }

    static String vazioParaNull(String s) {
        return s == null || s.trim().isEmpty() ? null : s;
    }
}
