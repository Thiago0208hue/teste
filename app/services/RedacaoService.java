package services;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import api.NegocioException;
import api.RedacaoDtos.RedacaoRequest;
import api.RedacaoDtos.RedacaoResponse;
import api.RedacaoDtos.RedacaoResumo;
import api.RedacaoDtos.TemaResponse;
import calculos.AnaliseEstrutural;
import calculos.ResultadoAnalise;
import models.Redacao;
import models.TemaRedacao;
import models.Usuario;
import repositories.RedacaoRepository;
import repositories.TemaRedacaoRepository;
import repositories.UsuarioRepository;

public class RedacaoService {

    /** Níveis de nota por competência na correção do ENEM. */
    static final Set<Integer> NIVEIS = Collections.unmodifiableSet(new HashSet<Integer>(Arrays.asList(0, 40, 80, 120, 160, 200)));

    private static final AnaliseEstrutural ANALISE = new AnaliseEstrutural();

    public static List<TemaResponse> temas() {
        List<TemaResponse> saida = new ArrayList<TemaResponse>();
        for (TemaRedacao t : TemaRedacaoRepository.findByAtivoTrueOrderById()) {
            saida.add(new TemaResponse(t.getId(), t.getTitulo(), t.getOrigem().getRotulo(), t.getAno(), t.getFonte()));
        }
        return saida;
    }

    /**
     * O Nivora NÃO corrige o conteúdo da redação: só conta palavras/parágrafos. A nota é uma autoavaliação
     * opcional do próprio estudante (5 competências de 0 a 200), não correção oficial.
     */
    public static RedacaoResponse salvar(String email, RedacaoRequest pedido) {
        Usuario usuario = usuario(email);
        int[] notas = validarNotas(pedido.competencias());
        ResultadoAnalise r = ANALISE.analisar(pedido.texto());
        if (r.palavras() == 0) {
            throw new NegocioException(400, "Escreva o texto da redação.");
        }
        Redacao redacao = RedacaoRepository.saveAndFlush(new Redacao(usuario, pedido.tema().trim(),
                pedido.texto().trim(), r.palavras(), r.paragrafos(), notas));
        return paraResponse(redacao, r.observacoes());
    }

    public static List<RedacaoResumo> historico(String email) {
        Usuario usuario = usuario(email);
        List<RedacaoResumo> saida = new ArrayList<RedacaoResumo>();
        for (Redacao r : RedacaoRepository.findTop20ByUsuarioIdOrderByIdDesc(usuario.getId())) {
            saida.add(new RedacaoResumo(r.getId(), r.getTema(), r.getPalavras(), r.total(), r.getCriadaEm()));
        }
        return saida;
    }

    public static RedacaoResponse buscar(String email, Long id) {
        Usuario usuario = usuario(email);
        Redacao r = RedacaoRepository.findByIdAndUsuarioId(id, usuario.getId())
                .orElseThrow(() -> new NegocioException(404, "Redação não encontrada."));
        return paraResponse(r, ANALISE.analisar(r.getTexto()).observacoes());
    }

    /** Devolve null se não houve autoavaliação; exige as cinco notas, todas em níveis válidos. */
    static int[] validarNotas(List<Integer> competencias) {
        if (competencias == null || competencias.isEmpty()) return null;
        if (competencias.size() != 5) {
            throw new NegocioException(400, "Informe as cinco competências ou nenhuma.");
        }
        int[] notas = new int[5];
        for (int i = 0; i < 5; i++) {
            Integer n = competencias.get(i);
            if (n == null || !NIVEIS.contains(n)) {
                throw new NegocioException(400, "Cada competência deve valer 0, 40, 80, 120, 160 ou 200.");
            }
            notas[i] = n;
        }
        return notas;
    }

    private static RedacaoResponse paraResponse(Redacao r, List<String> observacoes) {
        List<Integer> notas = r.temAutoavaliacao()
                ? Arrays.asList(r.getC1(), r.getC2(), r.getC3(), r.getC4(), r.getC5())
                : Collections.<Integer>emptyList();
        return new RedacaoResponse(r.getId(), r.getTema(), r.getTexto(), r.getPalavras(), r.getParagrafos(),
                notas, r.total(), observacoes, r.getCriadaEm());
    }

    private static Usuario usuario(String email) {
        return UsuarioRepository.findByEmail(email).orElseThrow(() -> new NegocioException(401, "Sessão inválida."));
    }
}
