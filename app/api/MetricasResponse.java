package api;

import java.time.LocalDateTime;

/** Somente totais agregados: nenhum dado de pessoa. */
public final class MetricasResponse {
    private final long usuarios;
    private final long onboardingConcluido;
    private final long ativosUltimos7Dias;
    private final long questoesRespondidas;
    private final int percentualAcertoGeral;
    private final long simuladosFinalizados;
    private final long redacoes;
    private final LocalDateTime geradoEm;

    public MetricasResponse(long usuarios, long onboardingConcluido, long ativosUltimos7Dias, long questoesRespondidas,
                            int percentualAcertoGeral, long simuladosFinalizados, long redacoes, LocalDateTime geradoEm) {
        this.usuarios = usuarios;
        this.onboardingConcluido = onboardingConcluido;
        this.ativosUltimos7Dias = ativosUltimos7Dias;
        this.questoesRespondidas = questoesRespondidas;
        this.percentualAcertoGeral = percentualAcertoGeral;
        this.simuladosFinalizados = simuladosFinalizados;
        this.redacoes = redacoes;
        this.geradoEm = geradoEm;
    }
}
