package br.labprog.fluxarte.service;

import br.labprog.fluxarte.dto.request.ObraAudiovisualRequest;
import br.labprog.fluxarte.dto.response.CinematecaResponse;
import br.labprog.fluxarte.dto.response.ObraAudiovisualResponse;
import br.labprog.fluxarte.exceptions.RecursoNaoEncontradoException;
import br.labprog.fluxarte.exceptions.RegraNegocioException;
import br.labprog.fluxarte.mapper.ObraAudiovisualMapper;
import br.labprog.fluxarte.model.GeneroObra;
import br.labprog.fluxarte.model.ObraAudiovisual;
import br.labprog.fluxarte.model.ProgramacaoCinemateca;
import br.labprog.fluxarte.model.Usuario;
import br.labprog.fluxarte.model.enums.NomeGenero;
import br.labprog.fluxarte.model.enums.StatusAprovacao;
import br.labprog.fluxarte.model.enums.StatusObra;
import br.labprog.fluxarte.model.enums.TipoUsuario;
import br.labprog.fluxarte.repository.DadosCinematecaRepository;
import br.labprog.fluxarte.repository.GeneroObraRepository;
import br.labprog.fluxarte.repository.ObraAudiovisualRepository;
import br.labprog.fluxarte.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ObraAudiovisualService {

    private final ObraAudiovisualRepository obraRepository;
    private final GeneroObraRepository generoRepository;
    private final ObraAudiovisualMapper obraMapper;
    private final DadosCinematecaRepository cinematecaRepository;
    private final UsuarioRepository usuarioRepository;
    private final AvaliacaoService avaliacaoService;

    @Transactional
    public ObraAudiovisualResponse cadastrar(ObraAudiovisualRequest request) {
        return cadastrar(request, null);
    }

    @Transactional
    public ObraAudiovisualResponse cadastrar(ObraAudiovisualRequest request, UUID autorId) {
        if (request == null) {
            throw new RegraNegocioException("Dados da obra sao obrigatorios");
        }

        LocalDateTime agora = LocalDateTime.now();
        ObraAudiovisual obra = obraMapper.toEntity(request);
        obra.setCriadoEm(agora);
        obra.setAtualizadoEm(agora);

        if (autorId != null) {
            Usuario autor = usuarioRepository.findById(autorId)
                    .orElseThrow(() -> new RecursoNaoEncontradoException("Usuario nao encontrado"));
            if (autor.getTipoUsuario() == TipoUsuario.PRODUTOR) {
                obra.setProdutor(autor);
                obra.setStatusAprovacao(StatusAprovacao.PENDENTE);
                obra.setDisponivel(false);
            } else {
                obra.setStatusAprovacao(StatusAprovacao.APROVADO);
                obra.setAvaliadoPor(autor);
                obra.setAvaliadoEm(agora);
            }
        } else {
            obra.setStatusAprovacao(StatusAprovacao.APROVADO);
        }

        ObraAudiovisual salva = obraRepository.save(obra);
        return enriquecerComAvaliacoes(salva);
    }

    @Transactional
    public ObraAudiovisualResponse atualizar(Long id, ObraAudiovisualRequest request) {
        if (request == null) {
            throw new RegraNegocioException("Dados da obra sao obrigatorios");
        }

        ObraAudiovisual obra = buscarEntidadePorId(id);
        obraMapper.updateEntityFromRequest(request, obra);
        obra.setAtualizadoEm(LocalDateTime.now());

        ObraAudiovisual salva = obraRepository.save(obra);
        return enriquecerComAvaliacoes(salva);
    }

    @Transactional(readOnly = true)
    public ObraAudiovisualResponse buscarPorId(Long id) {
        ObraAudiovisual obra = buscarEntidadePorId(id);
        ObraAudiovisualResponse resumo = enriquecerComAvaliacoes(obra);
        return cinematecaRepository.findById(id).map(dados -> {
            LocalDateTime agora = LocalDateTime.now(ZoneId.of("America/Sao_Paulo"));
            var programacao = dados.getProgramacao().stream()
                    .filter(item -> "PUBLICO".equals(item.getStatusPublicacaoOrigem())
                            && "PUBLICO".equals(item.getEvento().getStatusPublicacaoOrigem()))
                    .sorted(Comparator.comparing(ProgramacaoCinemateca::getTipo)
                            .thenComparing(ProgramacaoCinemateca::getPosicao, Comparator.nullsLast(Integer::compareTo))
                            .thenComparing(ProgramacaoCinemateca::getIdExterno))
                    .map(item -> programacaoPublica(item, agora)).toList();
            var videos = obra.getMidias().stream()
                    .filter(midia -> midia.getPlayerExternoUrl() != null)
                    .map(midia -> new CinematecaResponse.Video(midia.getTipoMidia().name(), midia.getPlayerExternoUrl()))
                    .distinct().toList();
            return resumo.comCinemateca(new CinematecaResponse(obra.getIdExterno(), obra.getOrigem(),
                    dados.getUf(), obra.getDuracaoSegundos(), dados.getStatusPublicacaoOrigem(),
                    dados.getExibirEmCinemateca(), dados.getPosicao(), dados.getImagemFile(),
                    dados.getTags(), dados.getRotulos(), dados.getFichaTecnica(), dados.getLinkVotacao(),
                    dados.getInicioVotacao(), dados.getFimVotacao(), programacao, videos));
        }).orElse(resumo);
    }

    private CinematecaResponse.Programacao programacaoPublica(ProgramacaoCinemateca item, LocalDateTime agora) {
        var evento = item.getEvento();
        Boolean dentroHorario = "SESSAO".equals(item.getTipo())
                ? item.getInicio() != null && item.getFim() != null
                    && !agora.isBefore(item.getInicio()) && !agora.isAfter(item.getFim())
                : null;
        return new CinematecaResponse.Programacao(item.getIdExterno(), item.getTipo(), item.getTitulo(),
                item.getStatusPublicacaoOrigem(), evento.getIdExterno(), evento.getNome(), evento.getAno(),
                evento.getStatusPublicacaoOrigem(), item.getCompetitiva(), item.getParalela(), item.getPosicao(),
                item.getDescricao(), item.getTags(), item.getInicio(), item.getFim(), dentroHorario);
    }

    @Transactional(readOnly = true)
    public ObraAudiovisual buscarEntidadePorId(Long id) {
        return obraRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Obra nao encontrada"));
    }

    @Transactional(readOnly = true)
    public List<ObraAudiovisualResponse> listarTodas() {
        return enriquecerComAvaliacoes(obraRepository.findByStatusAprovacao(StatusAprovacao.APROVADO));
    }

    @Transactional(readOnly = true)
    public List<ObraAudiovisualResponse> listarDisponiveis() {
        return enriquecerComAvaliacoes(obraRepository.findExibiveis(LocalDateTime.now(), StatusObra.ATIVO));
    }

    @Transactional(readOnly = true)
    public List<ObraAudiovisualResponse> buscarPorTitulo(String titulo) {
        return enriquecerComAvaliacoes(
                obraRepository.findByTituloContainingIgnoreCaseAndStatusAprovacao(titulo, StatusAprovacao.APROVADO));
    }

    @Transactional(readOnly = true)
    public List<ObraAudiovisualResponse> buscarPorDiretor(String diretor) {
        return enriquecerComAvaliacoes(
                obraRepository.findByDiretorContainingIgnoreCaseAndStatusAprovacao(diretor, StatusAprovacao.APROVADO));
    }

    @Transactional(readOnly = true)
    public List<ObraAudiovisual> listarExibiveis() {
        return obraRepository.findExibiveis(LocalDateTime.now(), StatusObra.ATIVO);
    }

    @Transactional
    public ObraAudiovisualResponse alterarStatus(Long id, StatusObra novoStatus) {
        if (novoStatus == null) {
            throw new RegraNegocioException("Status da obra e obrigatorio");
        }

        ObraAudiovisual obra = buscarEntidadePorId(id);
        obra.setStatus(novoStatus);
        obra.setAtualizadoEm(LocalDateTime.now());

        return enriquecerComAvaliacoes(obraRepository.save(obra));
    }

    @Transactional
    public ObraAudiovisualResponse alterarDisponibilidade(Long id, boolean disponivel) {
        ObraAudiovisual obra = buscarEntidadePorId(id);
        obra.setDisponivel(disponivel);
        obra.setAtualizadoEm(LocalDateTime.now());

        return enriquecerComAvaliacoes(obraRepository.save(obra));
    }

    @Transactional
    public ObraAudiovisualResponse adicionarGenero(Long obraId, NomeGenero nome) {
        if (nome == null) {
            throw new RegraNegocioException("Nome do genero e obrigatorio");
        }

        ObraAudiovisual obra = buscarEntidadePorId(obraId);
        GeneroObra genero = buscarOuCriarGenero(nome);
        obra.getGeneros().add(genero);
        obra.setAtualizadoEm(LocalDateTime.now());

        return enriquecerComAvaliacoes(obraRepository.save(obra));
    }

    private GeneroObra buscarOuCriarGenero(NomeGenero nome) {
        return generoRepository.findByNome(nome)
                .orElseGet(() -> generoRepository.save(GeneroObra.builder().nome(nome).build()));
    }

    @Transactional
    public ObraAudiovisualResponse removerGenero(Long obraId, NomeGenero nome) {
        if (nome == null) {
            throw new RegraNegocioException("Nome do genero e obrigatorio");
        }

        ObraAudiovisual obra = buscarEntidadePorId(obraId);
        obra.getGeneros().removeIf(genero -> genero.getNome() == nome);
        obra.setAtualizadoEm(LocalDateTime.now());

        return enriquecerComAvaliacoes(obraRepository.save(obra));
    }

    @Transactional
    public void excluir(Long id) {
        ObraAudiovisual obra = obraRepository.buscarParaAtualizarFavoritos(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Obra não encontrada."));
        obraRepository.excluirVinculosDeFavoritos(id);
        obraRepository.delete(obra);
    }

    public List<ObraAudiovisualResponse> enriquecerComAvaliacoes(List<ObraAudiovisual> obras) {
        if (obras.isEmpty()) {
            return List.of();
        }
        List<Long> ids = obras.stream()
                .map(ObraAudiovisual::getId)
                .filter(Objects::nonNull)
                .toList();
        Map<Long, AvaliacaoService.ResumoMediaObra> resumos = ids.isEmpty()
                ? Map.of()
                : avaliacaoService.obterResumosEmLote(ids);
        return obras.stream()
                .map(obra -> aplicarResumoAvaliacao(obraMapper.toResponse(obra), resumos.get(obra.getId())))
                .toList();
    }

    public ObraAudiovisualResponse enriquecerComAvaliacoes(ObraAudiovisual obra) {
        ObraAudiovisualResponse response = obraMapper.toResponse(obra);
        if (obra.getId() == null) {
            return response.comAvaliacoes(null, 0L);
        }
        Map<Long, AvaliacaoService.ResumoMediaObra> resumos = avaliacaoService.obterResumosEmLote(List.of(obra.getId()));
        return aplicarResumoAvaliacao(response, resumos.get(obra.getId()));
    }

    private ObraAudiovisualResponse aplicarResumoAvaliacao(ObraAudiovisualResponse response,
                                                           AvaliacaoService.ResumoMediaObra resumo) {
        if (resumo == null) {
            return response.comAvaliacoes(null, 0L);
        }
        return response.comAvaliacoes(resumo.media(), resumo.total());
    }
}
