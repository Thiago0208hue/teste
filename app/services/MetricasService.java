package services;

import java.time.LocalDateTime;

import api.MetricasResponse;
import repositories.PerfilEstudoRepository;
import repositories.RedacaoRepository;
import repositories.RespostaQuestaoRepository;
import repositories.SimuladoRepository;
import repositories.UsuarioRepository;

/**
 * Instrumentação de uso para a avaliação do TCC. Reaproveita o que o sistema já grava para funcionar
 * (respostas, simulados, redações) e devolve só totais. Não cria rastreamento novo nem guarda
 * dados extras sobre as pessoas.
 */
public class MetricasService {

    public static MetricasResponse resumo() {
        long respondidas = RespostaQuestaoRepository.count();
        LocalDateTime agora = LocalDateTime.now();
        return new MetricasResponse(UsuarioRepository.count(), PerfilEstudoRepository.countByOnboardingConcluidoTrue(),
                RespostaQuestaoRepository.estudantesAtivosDesde(agora.minusDays(7)), respondidas,
                percentual(RespostaQuestaoRepository.countByCorretaTrue(), respondidas),
                SimuladoRepository.countByFinalizadoEmIsNotNull(), RedacaoRepository.count(), agora);
    }

    static int percentual(long acertos, long total) {
        return total == 0 ? 0 : (int) Math.round(100.0 * acertos / total);
    }
}
