package api;

import java.util.List;

/** Saída do resumo de desempenho. Os nomes dos campos são os mesmos do projeto Spring. */
public final class DesempenhoDtos {

    private DesempenhoDtos() {
    }

    public static final class AreaDesempenho {
        private final String area;
        private final String rotulo;
        private final int respondidas;
        private final int acertos;
        private final int percentual;

        public AreaDesempenho(String area, String rotulo, int respondidas, int acertos, int percentual) {
            this.area = area;
            this.rotulo = rotulo;
            this.respondidas = respondidas;
            this.acertos = acertos;
            this.percentual = percentual;
        }

        public int respondidas() { return respondidas; }
        public int acertos() { return acertos; }
    }

    public static final class AssuntoDesempenho {
        private final String area;
        private final String assunto;
        private final int respondidas;
        private final int acertos;
        private final int percentual;

        public AssuntoDesempenho(String area, String assunto, int respondidas, int acertos, int percentual) {
            this.area = area;
            this.assunto = assunto;
            this.respondidas = respondidas;
            this.acertos = acertos;
            this.percentual = percentual;
        }

        public String assunto() { return assunto; }
        public int respondidas() { return respondidas; }
        public int acertos() { return acertos; }
    }

    public static final class DiaDesempenho {
        private final String data;
        private final int respondidas;
        private final int acertos;
        private final int percentual;

        public DiaDesempenho(String data, int respondidas, int acertos, int percentual) {
            this.data = data;
            this.respondidas = respondidas;
            this.acertos = acertos;
            this.percentual = percentual;
        }
    }

    public static final class Gamificacao {
        private final int xp;
        private final int nivel;
        private final int xpNoNivel;
        private final List<String> conquistas;

        public Gamificacao(int xp, int nivel, int xpNoNivel, List<String> conquistas) {
            this.xp = xp;
            this.nivel = nivel;
            this.xpNoNivel = xpNoNivel;
            this.conquistas = conquistas;
        }
    }

    public static final class DesempenhoResponse {
        private final int respondidas;
        private final int acertos;
        private final int percentual;
        private final int sequenciaDias;
        private final int redacoes;
        private final List<AreaDesempenho> porArea;
        private final List<AssuntoDesempenho> porAssunto;
        private final List<DiaDesempenho> ultimosDias;
        private final AssuntoDesempenho assuntoMaisFraco;
        private final Gamificacao gamificacao;

        public DesempenhoResponse(int respondidas, int acertos, int percentual, int sequenciaDias, int redacoes,
                                  List<AreaDesempenho> porArea, List<AssuntoDesempenho> porAssunto,
                                  List<DiaDesempenho> ultimosDias, AssuntoDesempenho assuntoMaisFraco,
                                  Gamificacao gamificacao) {
            this.respondidas = respondidas;
            this.acertos = acertos;
            this.percentual = percentual;
            this.sequenciaDias = sequenciaDias;
            this.redacoes = redacoes;
            this.porArea = porArea;
            this.porAssunto = porAssunto;
            this.ultimosDias = ultimosDias;
            this.assuntoMaisFraco = assuntoMaisFraco;
            this.gamificacao = gamificacao;
        }
    }
}
