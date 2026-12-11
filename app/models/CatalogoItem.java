package models;

/** Resultado da consulta de catálogo de questões (área, disciplina, assunto, ano e quantidade). */
public class CatalogoItem {

    private final AreaEnem area;
    private final String disciplina;
    private final String assunto;
    private final Integer ano;
    private final Long quantidade;

    public CatalogoItem(AreaEnem area, String disciplina, String assunto, Integer ano, Long quantidade) {
        this.area = area;
        this.disciplina = disciplina;
        this.assunto = assunto;
        this.ano = ano;
        this.quantidade = quantidade;
    }

    public AreaEnem area() { return area; }
    public String disciplina() { return disciplina; }
    public String assunto() { return assunto; }
    public Integer ano() { return ano; }
    public Long quantidade() { return quantidade; }
}
