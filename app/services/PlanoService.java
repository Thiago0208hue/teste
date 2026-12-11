package services;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import api.NegocioException;
import api.PlanoResponse;
import api.RecomendacaoResponse;
import calculos.DesempenhoArea;
import calculos.GeradorPlanoSemanal;
import calculos.PlanoSemanal;
import models.AreaEnem;
import models.PerfilEstudo;
import repositories.PerfilEstudoRepository;

public class PlanoService {

    private static final int MINUTOS_PADRAO = 120;
    private static final GeradorPlanoSemanal GERADOR = new GeradorPlanoSemanal();

    /** Gera o plano na hora, então ele acompanha o desempenho: mudou o desempenho, mudou o plano. */
    public static PlanoResponse gerarSemana(String email, Map<String, DesempenhoArea> desempenho) {
        RecomendacaoResponse recomendacao = PersonalizacaoService.recomendar(email, desempenho);
        PerfilEstudo perfil = PerfilEstudoRepository.findByUsuarioEmail(email)
                .orElseThrow(() -> new NegocioException(404, "Perfil não encontrado."));
        int minutos = perfil.getMinutosDiarios() != null ? perfil.getMinutosDiarios() : MINUTOS_PADRAO;
        PlanoSemanal plano = GERADOR.gerar(recomendacao.prioridades(), minutos, agruparFoco(perfil));
        return new PlanoResponse(minutos, plano.dias(), plano.minutosPorArea(), recomendacao.avisos());
    }

    private static Map<String, List<String>> agruparFoco(PerfilEstudo perfil) {
        Map<String, List<String>> foco = new HashMap<String, List<String>>();
        List<String> ordenadas = new ArrayList<String>(perfil.getDificuldades());
        Collections.sort(ordenadas);
        for (String disciplina : ordenadas) {
            AreaEnem area = AreaEnem.daDisciplina(disciplina).orElse(null);
            if (area != null) {
                String chave = area.name().toLowerCase(Locale.ROOT);
                if (!foco.containsKey(chave)) {
                    foco.put(chave, new ArrayList<String>());
                }
                foco.get(chave).add(disciplina);
            }
        }
        return foco;
    }
}
