package api;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class RedacaoDtos {

    private RedacaoDtos() {
    }

    public static final class TemaResponse {
        private final Long id;
        private final String titulo;
        private final String origem;
        private final Integer ano;
        private final String fonte;

        public TemaResponse(Long id, String titulo, String origem, Integer ano, String fonte) {
            this.id = id;
            this.titulo = titulo;
            this.origem = origem;
            this.ano = ano;
            this.fonte = fonte;
        }
    }

    /** Autoavaliação opcional: ou vêm as cinco notas, ou nenhuma. */
    public static final class RedacaoRequest {
        private String tema;
        private String texto;
        private List<Integer> competencias;

        public String tema() { return tema; }
        public String texto() { return texto; }
        public List<Integer> competencias() { return competencias; }

        public void validar() {
            Map<String, String> campos = new LinkedHashMap<String, String>();
            if (tema == null || tema.trim().isEmpty()) campos.put("tema", "Informe o tema.");
            else if (tema.length() > 300) campos.put("tema", "Tema muito longo.");
            if (texto == null || texto.trim().isEmpty()) campos.put("texto", "Escreva o texto da redação.");
            else if (texto.length() > 8000) campos.put("texto", "O texto pode ter no máximo 8000 caracteres.");
            Validacao.lancarSeHouver(campos);
        }
    }

    public static final class RedacaoResponse {
        private final Long id;
        private final String tema;
        private final String texto;
        private final int palavras;
        private final int paragrafos;
        private final List<Integer> competencias;
        private final Integer total;
        private final List<String> observacoes;
        private final LocalDateTime criadaEm;

        public RedacaoResponse(Long id, String tema, String texto, int palavras, int paragrafos,
                               List<Integer> competencias, Integer total, List<String> observacoes,
                               LocalDateTime criadaEm) {
            this.id = id;
            this.tema = tema;
            this.texto = texto;
            this.palavras = palavras;
            this.paragrafos = paragrafos;
            this.competencias = competencias;
            this.total = total;
            this.observacoes = observacoes;
            this.criadaEm = criadaEm;
        }

        public Long id() { return id; }
    }

    public static final class RedacaoResumo {
        private final Long id;
        private final String tema;
        private final int palavras;
        private final Integer total;
        private final LocalDateTime criadaEm;

        public RedacaoResumo(Long id, String tema, int palavras, Integer total, LocalDateTime criadaEm) {
            this.id = id;
            this.tema = tema;
            this.palavras = palavras;
            this.total = total;
            this.criadaEm = criadaEm;
        }
    }
}
