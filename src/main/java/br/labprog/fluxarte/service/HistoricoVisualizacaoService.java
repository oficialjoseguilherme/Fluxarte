package br.labprog.fluxarte.service;

import br.labprog.fluxarte.dto.request.HistoricoVisualizacaoRequest;
import br.labprog.fluxarte.dto.response.HistoricoVisualizacaoResponse;
import br.labprog.fluxarte.exceptions.RegraNegocioException;
import br.labprog.fluxarte.mapper.HistoricoVisualizacaoMapper;
import br.labprog.fluxarte.model.HistoricoVisualizacao;
import br.labprog.fluxarte.model.MidiaStreaming;
import br.labprog.fluxarte.model.Usuario;
import br.labprog.fluxarte.repository.HistoricoVisualizacaoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class HistoricoVisualizacaoService {

    private final HistoricoVisualizacaoRepository historicoRepository;
    private final UsuarioService usuarioService;
    private final MidiaStreamingService midiaService;
    private final HistoricoVisualizacaoMapper historicoMapper;

    @Transactional
    public HistoricoVisualizacaoResponse registrar(UUID usuarioId, HistoricoVisualizacaoRequest request) {
        if (request == null) {
            throw new RegraNegocioException("Dados de historico sao obrigatorios");
        }
        Usuario usuario = usuarioService.buscarEntidadePorId(usuarioId);
        MidiaStreaming midia = midiaService.buscarEntidadePorId(request.midiaId());

        HistoricoVisualizacao historico = historicoMapper.toEntity(request);
        historico.setUsuario(usuario);
        historico.setObra(midia.getObra());
        historico.setMidia(midia);
        historico.setDataVisualizacao(LocalDateTime.now());

        return historicoMapper.toResponse(historicoRepository.save(historico));
    }

    @Transactional(readOnly = true)
    public List<HistoricoVisualizacaoResponse> listarPorUsuario(UUID usuarioId) {
        return historicoRepository.findByUsuarioIdOrderByDataVisualizacaoDescIdDesc(usuarioId).stream()
                .map(historicoMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<HistoricoVisualizacao> listarEntidadesPorUsuario(UUID usuarioId) {
        return historicoRepository.findByUsuarioIdOrderByDataVisualizacaoDescIdDesc(usuarioId);
    }
}