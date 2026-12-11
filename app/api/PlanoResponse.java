package api;

import java.util.List;
import java.util.Map;

import calculos.DiaPlano;

public class PlanoResponse {

    private final int minutosPorDia;
    private final List<DiaPlano> dias;
    private final Map<String, Integer> minutosPorArea;
    private final List<String> avisos;

    public PlanoResponse(int minutosPorDia, List<DiaPlano> dias, Map<String, Integer> minutosPorArea, List<String> avisos) {
        this.minutosPorDia = minutosPorDia;
        this.dias = dias;
        this.minutosPorArea = minutosPorArea;
        this.avisos = avisos;
    }

    public int minutosPorDia() { return minutosPorDia; }
    public List<DiaPlano> dias() { return dias; }
    public Map<String, Integer> minutosPorArea() { return minutosPorArea; }
    public List<String> avisos() { return avisos; }
}
