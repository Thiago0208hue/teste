package services;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import api.CursoResponse;
import api.InstituicaoResponse;
import models.Curso;
import models.Instituicao;
import repositories.CursoRepository;
import repositories.InstituicaoRepository;

/** Listas de cursos e instituições, na ordem do cadastro (id). */
public class CatalogoService {

    public static List<CursoResponse> cursos() {
        List<Curso> todos = new ArrayList<Curso>(CursoRepository.findAll());
        Collections.sort(todos, new Comparator<Curso>() {
            public int compare(Curso a, Curso b) { return a.getId().compareTo(b.getId()); }
        });
        List<CursoResponse> saida = new ArrayList<CursoResponse>();
        for (Curso c : todos) saida.add(CursoResponse.de(c));
        return saida;
    }

    public static List<InstituicaoResponse> instituicoes() {
        List<Instituicao> todas = new ArrayList<Instituicao>(InstituicaoRepository.findAll());
        Collections.sort(todas, new Comparator<Instituicao>() {
            public int compare(Instituicao a, Instituicao b) { return a.getId().compareTo(b.getId()); }
        });
        List<InstituicaoResponse> saida = new ArrayList<InstituicaoResponse>();
        for (Instituicao i : todas) saida.add(InstituicaoResponse.de(i));
        return saida;
    }
}
