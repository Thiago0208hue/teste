package api;

import java.math.BigDecimal;
import java.util.List;

import calculos.PrioridadeArea;

public class RecomendacaoResponse {

    private final List<PrioridadeArea> prioridades;
    private final NotaCorteResponse notaCorte;
    private final BigDecimal notaDesejada;
    private final List<String> avisos;

    public RecomendacaoResponse(List<PrioridadeArea> prioridades, NotaCorteResponse notaCorte,
                                BigDecimal notaDesejada, List<String> avisos) {
        this.prioridades = prioridades;
        this.notaCorte = notaCorte;
        this.notaDesejada = notaDesejada;
        this.avisos = avisos;
    }

    public List<PrioridadeArea> prioridades() { return prioridades; }
    public NotaCorteResponse notaCorte() { return notaCorte; }
    public BigDecimal notaDesejada() { return notaDesejada; }
    public List<String> avisos() { return avisos; }
}
