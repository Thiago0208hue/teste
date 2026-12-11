package services;

import java.util.HashSet;
import java.util.Set;

import api.NegocioException;
import api.QuestaoDtos.AlternativaAdmin;
import api.QuestaoDtos.QuestaoAdminRequest;
import api.QuestaoDtos.QuestaoResponse;
import models.AreaEnem;
import models.OrigemQuestao;
import models.Questao;
import repositories.QuestaoRepository;

/** Cadastro de questões (somente ADMIN). Não inventa conteúdo: valida o que a pessoa cadastra. */
public class QuestaoAdminService {

    public static QuestaoResponse criar(QuestaoAdminRequest p) {
        AreaEnem area = QuestaoService.areaOuNull(p.area());
        if (area == null) throw new NegocioException(400, "Informe a área.");
        // Regra de honestidade dos dados: só pode se dizer "ENEM oficial" com ano e fonte informados.
        if (p.origem() == OrigemQuestao.ENEM_OFICIAL
                && (p.ano() == null || p.fonte() == null || p.fonte().trim().isEmpty())) {
            throw new NegocioException(400, "Questão oficial do ENEM exige ano e fonte (ex.: caderno e número da questão).");
        }
        int corretas = 0;
        Set<String> letras = new HashSet<String>();
        for (AlternativaAdmin a : p.alternativas()) {
            if (a.correta()) corretas++;
            if (!letras.add(a.letra())) {
                throw new NegocioException(400, "Letra de alternativa repetida: " + a.letra());
            }
        }
        if (corretas != 1) {
            throw new NegocioException(400, "Marque exatamente uma alternativa correta.");
        }
        Questao q = new Questao(area, p.disciplina(), p.assunto(), QuestaoService.dificuldadeOuNull(p.dificuldade()),
                p.ano(), p.origem(), p.fonte(), p.enunciado(), p.resolucao());
        for (AlternativaAdmin a : p.alternativas()) {
            q.adicionarAlternativa(a.letra(), a.texto(), a.correta());
        }
        QuestaoRepository.saveAndFlush(q);
        return QuestaoService.paraResponse(q);
    }

    /** Não apaga: desativa, para preservar o histórico de respostas dos estudantes. */
    public static void desativar(Long id) {
        Questao q = QuestaoRepository.findById(id).orElseThrow(() -> new NegocioException(404, "Questão não encontrada."));
        q.desativar();
    }
}
