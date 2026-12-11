package api;

import java.math.BigDecimal;

import models.NotaCorte;

public class NotaCorteResponse {

    private final BigDecimal nota;
    private final Integer ano;
    private final String modalidade;
    private final String fonte;
    private final String link;
    private final boolean estimado;

    public NotaCorteResponse(BigDecimal nota, Integer ano, String modalidade, String fonte, String link, boolean estimado) {
        this.nota = nota;
        this.ano = ano;
        this.modalidade = modalidade;
        this.fonte = fonte;
        this.link = link;
        this.estimado = estimado;
    }

    public static NotaCorteResponse de(NotaCorte n) {
        return new NotaCorteResponse(n.getNota(), n.getAno(), n.getModalidade(), n.getFonte(), n.getLink(), n.isEstimado());
    }

    public BigDecimal nota() { return nota; }
    public Integer ano() { return ano; }
    public String modalidade() { return modalidade; }
    public String fonte() { return fonte; }
    public String link() { return link; }
    public boolean estimado() { return estimado; }
}
