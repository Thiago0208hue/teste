package services;

import api.NegocioException;
import api.PerfilRequest;
import api.PerfilResponse;
import models.PerfilEstudo;
import repositories.CursoRepository;
import repositories.InstituicaoRepository;
import repositories.PerfilEstudoRepository;

public class PerfilService {

    public static PerfilResponse obter(String email) {
        return PerfilResponse.de(buscar(email));
    }

    /**
     * Atualiza o perfil de QUEM ESTÁ LOGADO (o e-mail vem da sessão, não do pedido). Assim um estudante
     * nunca consegue alterar o perfil de outro, mesmo mexendo no JavaScript.
     */
    public static PerfilResponse atualizar(String email, PerfilRequest pedido) {
        PerfilEstudo perfil = buscar(email);
        perfil.setCurso(pedido.cursoCodigo() == null ? null : CursoRepository.findByCodigo(pedido.cursoCodigo())
                .orElseThrow(() -> new NegocioException(404, "Curso não encontrado.")));
        perfil.setInstituicao(pedido.instituicaoSigla() == null ? null : InstituicaoRepository.findBySigla(pedido.instituicaoSigla())
                .orElseThrow(() -> new NegocioException(404, "Instituição não encontrada.")));
        perfil.setFormaIngresso(pedido.formaIngresso());
        perfil.setModalidadeIngresso(pedido.modalidadeIngresso());
        perfil.setMeta(pedido.meta());
        perfil.setNotaPretendida(pedido.notaPretendida());
        perfil.setNivel(pedido.nivel());
        perfil.setMinutosDiarios(pedido.minutosDiarios());
        perfil.getDificuldades().clear();
        if (pedido.dificuldades() != null) {
            perfil.getDificuldades().addAll(pedido.dificuldades());
        }
        if (pedido.onboardingConcluido() != null) {
            perfil.setOnboardingConcluido(pedido.onboardingConcluido());
        }
        return PerfilResponse.de(perfil);
    }

    static PerfilEstudo buscar(String email) {
        return PerfilEstudoRepository.findByUsuarioEmail(email)
                .orElseThrow(() -> new NegocioException(404, "Perfil não encontrado."));
    }
}
