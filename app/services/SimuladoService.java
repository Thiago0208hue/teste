package services;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import api.NegocioException;
import api.QuestaoDtos.ItemResultado;
import api.QuestaoDtos.QuestaoResponse;
import api.QuestaoDtos.ResultadoSimulado;
import api.QuestaoDtos.SimuladoRequest;
import api.QuestaoDtos.SimuladoResponse;
import api.QuestaoDtos.SimuladoResumo;
import calculos.SeletorDeQuestoes;
import models.AreaEnem;
import models.Questao;
import models.RespostaQuestao;
import models.Simulado;
import models.TipoSimulado;
import models.Usuario;
import repositories.QuestaoRepository;
import repositories.RespostaQuestaoRepository;
import repositories.SimuladoRepository;

public class SimuladoService {

    private static final SeletorDeQuestoes SELETOR = new SeletorDeQuestoes(new Random());

    /**
     * Simulado COMPLETO: divide as questões igualmente entre as áreas que têm questões cadastradas.
     * Simulado por ÁREA: usa só aquela área. Em ambos, o SeletorDeQuestoes evita repetição.
     */
    public static SimuladoResponse criar(String email, SimuladoRequest pedido) {
        Usuario usuario = QuestaoService.usuario(email);
        int total = pedido.quantidade() == null ? 10 : pedido.quantidade();
        AreaEnem area = null;
        List<Long> escolhidas = new ArrayList<Long>();

        if (pedido.tipo() == TipoSimulado.AREA) {
            area = QuestaoService.areaOuNull(pedido.area());
            if (area == null) throw new NegocioException(400, "Informe a área do simulado.");
            List<Long> ids = QuestaoRepository.idsAtivos(area, null, null, null, null);
            escolhidas.addAll(SELETOR.selecionar(ids, QuestaoService.usos(usuario.getId(), ids), total));
        } else {
            List<AreaEnem> comQuestoes = new ArrayList<AreaEnem>();
            Map<AreaEnem, List<Long>> porArea = new EnumMap<AreaEnem, List<Long>>(AreaEnem.class);
            for (AreaEnem a : AreaEnem.values()) {
                List<Long> ids = QuestaoRepository.idsAtivos(a, null, null, null, null);
                if (!ids.isEmpty()) {
                    comQuestoes.add(a);
                    porArea.put(a, ids);
                }
            }
            if (comQuestoes.isEmpty()) {
                throw new NegocioException(409, "Ainda não há questões cadastradas.");
            }
            // Divisão igual com sobra: 10 questões em 4 áreas = 3,3,2,2 (as primeiras áreas ganham o resto).
            int base = total / comQuestoes.size();
            int resto = total % comQuestoes.size();
            for (int i = 0; i < comQuestoes.size(); i++) {
                List<Long> ids = porArea.get(comQuestoes.get(i));
                int cota = base + (i < resto ? 1 : 0);
                escolhidas.addAll(SELETOR.selecionar(ids, QuestaoService.usos(usuario.getId(), ids), cota));
            }
            SELETOR.embaralhar(escolhidas);
        }
        if (escolhidas.isEmpty()) {
            throw new NegocioException(409, "Não há questões para esse simulado.");
        }
        Simulado s = new Simulado(usuario, pedido.tipo(), area);
        s.getQuestoes().addAll(escolhidas);
        SimuladoRepository.saveAndFlush(s);
        return paraResponse(s);
    }

    public static SimuladoResponse buscar(String email, Long id) {
        return paraResponse(doUsuario(QuestaoService.usuario(email), id));
    }

    public static List<SimuladoResumo> historico(String email) {
        Usuario usuario = QuestaoService.usuario(email);
        List<SimuladoResumo> saida = new ArrayList<SimuladoResumo>();
        for (Simulado s : SimuladoRepository.findTop20ByUsuarioIdOrderByIdDesc(usuario.getId())) {
            saida.add(new SimuladoResumo(s.getId(), s.getTipo().name(), s.getArea() == null ? null : s.getArea().name(),
                    s.getCriadoEm(), s.getFinalizadoEm(), s.getQuestoes().size()));
        }
        return saida;
    }

    /**
     * Dentro do simulado a resposta é gravada SEM revelar o gabarito (como numa prova de verdade).
     * Também barra: simulado já finalizado, questão de outro simulado e resposta repetida.
     */
    public static void responder(String email, Long simuladoId, Long questaoId, String letra) {
        Usuario usuario = QuestaoService.usuario(email);
        Simulado s = doUsuario(usuario, simuladoId);
        if (s.isFinalizado()) throw new NegocioException(409, "Simulado já finalizado.");
        if (!s.getQuestoes().contains(questaoId)) {
            throw new NegocioException(404, "Questão não pertence a este simulado.");
        }
        if (RespostaQuestaoRepository.existsBySimuladoIdAndQuestaoId(simuladoId, questaoId)) {
            throw new NegocioException(409, "Questão já respondida neste simulado.");
        }
        QuestaoService.registrar(usuario, QuestaoService.buscarAtiva(questaoId), s, letra);
    }

    /** Só ao finalizar o gabarito é revelado. Questão sem resposta conta como "em branco". */
    public static ResultadoSimulado finalizar(String email, Long simuladoId) {
        Usuario usuario = QuestaoService.usuario(email);
        Simulado s = doUsuario(usuario, simuladoId);
        s.finalizar();
        Map<Long, RespostaQuestao> dadas = new HashMap<Long, RespostaQuestao>();
        for (RespostaQuestao r : RespostaQuestaoRepository.findBySimuladoId(simuladoId)) {
            if (!dadas.containsKey(r.getQuestao().getId())) {
                dadas.put(r.getQuestao().getId(), r);
            }
        }
        List<ItemResultado> itens = new ArrayList<ItemResultado>();
        int acertos = 0;
        for (Long qid : s.getQuestoes()) {
            Questao q = QuestaoRepository.findById(qid).get();
            RespostaQuestao r = dadas.get(qid);
            boolean acertou = r != null && r.isCorreta();
            if (acertou) acertos++;
            itens.add(new ItemResultado(qid, q.getAssunto(), r == null ? null : r.getLetraEscolhida(),
                    q.getCorreta().getLetra(), acertou, q.getResolucao()));
        }
        int total = s.getQuestoes().size();
        return new ResultadoSimulado(s.getId(), total, acertos, total - dadas.size(), itens);
    }

    /** Busca pelo id E pelo dono: simulado de outra pessoa responde "não encontrado" (não vaza que existe). */
    private static Simulado doUsuario(Usuario usuario, Long id) {
        return SimuladoRepository.findByIdAndUsuarioId(id, usuario.getId())
                .orElseThrow(() -> new NegocioException(404, "Simulado não encontrado."));
    }

    private static SimuladoResponse paraResponse(Simulado s) {
        List<QuestaoResponse> lista = new ArrayList<QuestaoResponse>();
        for (Long id : s.getQuestoes()) {
            lista.add(QuestaoService.paraResponse(QuestaoRepository.findById(id).get()));
        }
        List<String> respondidas = new ArrayList<String>();
        if (s.getId() != null) {
            for (RespostaQuestao r : RespostaQuestaoRepository.findBySimuladoId(s.getId())) {
                respondidas.add(String.valueOf(r.getQuestao().getId()));
            }
        }
        return new SimuladoResponse(s.getId(), s.getTipo().name(), s.getArea() == null ? null : s.getArea().name(),
                s.getCriadoEm(), s.isFinalizado(), lista, respondidas);
    }
}
