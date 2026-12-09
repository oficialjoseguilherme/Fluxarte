package br.labprog.fluxarte.service;

import br.labprog.fluxarte.dto.request.DecisaoAprovacaoRequest;
import br.labprog.fluxarte.dto.request.SolicitacaoProdutorRequest;
import br.labprog.fluxarte.dto.response.ObraAudiovisualResponse;
import br.labprog.fluxarte.dto.response.SolicitacaoProdutorResponse;
import br.labprog.fluxarte.exceptions.ConflitoException;
import br.labprog.fluxarte.exceptions.RecursoNaoEncontradoException;
import br.labprog.fluxarte.exceptions.RegraNegocioException;
import br.labprog.fluxarte.model.ObraAudiovisual;
import br.labprog.fluxarte.model.SolicitacaoProdutor;
import br.labprog.fluxarte.model.Usuario;
import br.labprog.fluxarte.model.enums.StatusAprovacao;
import br.labprog.fluxarte.model.enums.StatusObra;
import br.labprog.fluxarte.model.enums.TipoUsuario;
import br.labprog.fluxarte.repository.ObraAudiovisualRepository;
import br.labprog.fluxarte.repository.SolicitacaoProdutorRepository;
import br.labprog.fluxarte.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AprovacaoService {

    private final SolicitacaoProdutorRepository solicitacaoProdutorRepository;
    private final UsuarioRepository usuarioRepository;
    private final ObraAudiovisualRepository obraRepository;
    private final ObraAudiovisualService obraService;

    @Transactional
    public SolicitacaoProdutorResponse solicitarVirarProdutor(UUID usuarioId, SolicitacaoProdutorRequest request) {
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuario nao encontrado"));

        if (usuario.getTipoUsuario() == TipoUsuario.PRODUTOR || usuario.getTipoUsuario() == TipoUsuario.ADMIN) {
            throw new RegraNegocioException("Usuario ja possui perfil de produtor ou administrador");
        }

        if (solicitacaoProdutorRepository.existsByUsuarioIdAndStatus(usuarioId, StatusAprovacao.PENDENTE)) {
            throw new ConflitoException("Ja existe uma solicitacao pendente para este usuario");
        }

        String justificativa = request != null && request.justificativa() != null
                ? request.justificativa().trim()
                : null;

        SolicitacaoProdutor solicitacao = SolicitacaoProdutor.builder()
                .usuario(usuario)
                .status(StatusAprovacao.PENDENTE)
                .justificativa(justificativa)
                .build();

        return toResponse(solicitacaoProdutorRepository.save(solicitacao));
    }

    @Transactional(readOnly = true)
    public SolicitacaoProdutorResponse buscarMinhaSolicitacao(UUID usuarioId) {
        SolicitacaoProdutor solicitacao = solicitacaoProdutorRepository
                .findFirstByUsuarioIdOrderBySolicitadoEmDesc(usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Nenhuma solicitacao encontrada para este usuario"));
        return toResponse(solicitacao);
    }

    @Transactional(readOnly = true)
    public List<SolicitacaoProdutorResponse> listarSolicitacoesProdutor(StatusAprovacao status) {
        StatusAprovacao filtro = status != null ? status : StatusAprovacao.PENDENTE;
        return solicitacaoProdutorRepository.findByStatusOrderBySolicitadoEmAsc(filtro).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public SolicitacaoProdutorResponse aprovarProdutor(Long solicitacaoId, UUID adminId) {
        SolicitacaoProdutor solicitacao = solicitacaoProdutorRepository.findById(solicitacaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Solicitacao de produtor nao encontrada"));

        if (solicitacao.getStatus() != StatusAprovacao.PENDENTE) {
            throw new RegraNegocioException("Solicitacao ja foi avaliada");
        }

        Usuario admin = buscarAdmin(adminId);
        Usuario solicitante = solicitacao.getUsuario();
        solicitante.setTipoUsuario(TipoUsuario.PRODUTOR);
        usuarioRepository.save(solicitante);

        solicitacao.setStatus(StatusAprovacao.APROVADO);
        solicitacao.setMotivoRejeicao(null);
        solicitacao.setAvaliadoPor(admin);
        solicitacao.setAvaliadoEm(LocalDateTime.now());

        return toResponse(solicitacaoProdutorRepository.save(solicitacao));
    }

    @Transactional
    public SolicitacaoProdutorResponse rejeitarProdutor(Long solicitacaoId, UUID adminId, DecisaoAprovacaoRequest request) {
        String motivo = validarMotivoRejeicao(request);

        SolicitacaoProdutor solicitacao = solicitacaoProdutorRepository.findById(solicitacaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Solicitacao de produtor nao encontrada"));

        if (solicitacao.getStatus() != StatusAprovacao.PENDENTE) {
            throw new RegraNegocioException("Solicitacao ja foi avaliada");
        }

        Usuario admin = buscarAdmin(adminId);
        solicitacao.setStatus(StatusAprovacao.REJEITADO);
        solicitacao.setMotivoRejeicao(motivo);
        solicitacao.setAvaliadoPor(admin);
        solicitacao.setAvaliadoEm(LocalDateTime.now());

        return toResponse(solicitacaoProdutorRepository.save(solicitacao));
    }

    @Transactional(readOnly = true)
    public List<ObraAudiovisualResponse> listarObrasPorStatusAprovacao(StatusAprovacao status) {
        StatusAprovacao filtro = status != null ? status : StatusAprovacao.PENDENTE;
        return obraService.enriquecerComAvaliacoes(obraRepository.findByStatusAprovacao(filtro));
    }

    @Transactional
    public ObraAudiovisualResponse aprovarObra(Long obraId, UUID adminId) {
        ObraAudiovisual obra = obraRepository.findById(obraId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Obra nao encontrada"));

        Usuario admin = buscarAdmin(adminId);
        LocalDateTime agora = LocalDateTime.now();

        if (obra.getStatusAprovacao() != StatusAprovacao.APROVADO || obra.getAvaliadoEm() == null) {
            obra.setAvaliadoEm(agora);
        }
        obra.setStatusAprovacao(StatusAprovacao.APROVADO);
        obra.setDisponivel(true);
        obra.setStatus(StatusObra.ATIVO);
        obra.setAvaliadoPor(admin);
        obra.setMotivoRejeicao(null);
        obra.setAtualizadoEm(agora);

        return obraService.enriquecerComAvaliacoes(obraRepository.save(obra));
    }

    @Transactional
    public ObraAudiovisualResponse rejeitarObra(Long obraId, UUID adminId, DecisaoAprovacaoRequest request) {
        String motivo = validarMotivoRejeicao(request);

        ObraAudiovisual obra = obraRepository.findById(obraId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Obra nao encontrada"));

        Usuario admin = buscarAdmin(adminId);
        LocalDateTime agora = LocalDateTime.now();

        obra.setStatusAprovacao(StatusAprovacao.REJEITADO);
        obra.setDisponivel(false);
        obra.setAvaliadoPor(admin);
        obra.setAvaliadoEm(agora);
        obra.setMotivoRejeicao(motivo);
        obra.setAtualizadoEm(agora);

        return obraService.enriquecerComAvaliacoes(obraRepository.save(obra));
    }

    private Usuario buscarAdmin(UUID adminId) {
        if (adminId == null) {
            return null;
        }
        return usuarioRepository.findById(adminId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Administrador nao encontrado"));
    }

    private String validarMotivoRejeicao(DecisaoAprovacaoRequest request) {
        if (request == null || request.motivoRejeicao() == null || request.motivoRejeicao().isBlank()) {
            throw new RegraNegocioException("Motivo da rejeicao e obrigatorio");
        }
        return request.motivoRejeicao().trim();
    }

    private SolicitacaoProdutorResponse toResponse(SolicitacaoProdutor solicitacao) {
        Usuario usuario = solicitacao.getUsuario();
        Usuario avaliadoPor = solicitacao.getAvaliadoPor();
        return new SolicitacaoProdutorResponse(
                solicitacao.getId(),
                usuario != null ? usuario.getId() : null,
                usuario != null ? usuario.getNome() : null,
                usuario != null ? usuario.getEmail() : null,
                solicitacao.getStatus(),
                solicitacao.getJustificativa(),
                solicitacao.getMotivoRejeicao(),
                solicitacao.getSolicitadoEm(),
                solicitacao.getAvaliadoEm(),
                avaliadoPor != null ? avaliadoPor.getId() : null
        );
    }
}
