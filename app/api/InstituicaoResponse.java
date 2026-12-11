package api;

import models.Instituicao;

public class InstituicaoResponse {

    private final String sigla;
    private final String nome;

    public InstituicaoResponse(String sigla, String nome) {
        this.sigla = sigla;
        this.nome = nome;
    }

    public static InstituicaoResponse de(Instituicao instituicao) {
        return new InstituicaoResponse(instituicao.getSigla(), instituicao.getNome());
    }

    public String sigla() { return sigla; }
    public String nome() { return nome; }
}
