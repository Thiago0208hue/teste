package api;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

import models.AreaEnem;
import models.Curso;

/** Curso para o frontend. As chaves de pesos são as áreas em minúsculas (matematica, natureza...). */
public class CursoResponse {

    private final String codigo;
    private final String nome;
    private final boolean pesosEstimados;
    private final Map<String, Integer> pesos;

    public CursoResponse(String codigo, String nome, boolean pesosEstimados, Map<String, Integer> pesos) {
        this.codigo = codigo;
        this.nome = nome;
        this.pesosEstimados = pesosEstimados;
        this.pesos = pesos;
    }

    public static CursoResponse de(Curso curso) {
        Map<String, Integer> pesos = new LinkedHashMap<String, Integer>();
        for (AreaEnem area : AreaEnem.values()) {
            pesos.put(area.name().toLowerCase(Locale.ROOT), curso.pesoDaArea(area));
        }
        return new CursoResponse(curso.getCodigo(), curso.getNome(), curso.isPesosEstimados(), pesos);
    }

    public String codigo() { return codigo; }
    public String nome() { return nome; }
    public boolean pesosEstimados() { return pesosEstimados; }
    public Map<String, Integer> pesos() { return pesos; }
}
