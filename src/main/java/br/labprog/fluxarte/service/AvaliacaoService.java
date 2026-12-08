package br.labprog.fluxarte.service;

import br.labprog.fluxarte.dto.response.AvaliacaoResumoResponse;
import br.labprog.fluxarte.exceptions.RecursoNaoEncontradoException;
import br.labprog.fluxarte.exceptions.RegraNegocioException;
import br.labprog.fluxarte.model.Avaliacao;
import br.labprog.fluxarte.model.ObraAudiovisual;
import br.labprog.fluxarte.model.Usuario;
import br.labprog.fluxarte.repository.AvaliacaoRepository;
import br.labprog.fluxarte.repository.ObraAudiovisualRepository;
import br.labprog.fluxarte.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AvaliacaoService {

    private static final BigDecimal NOTA_MINIMA = new BigDecimal("0.5");
    private static final BigDecimal NOTA_MAXIMA = new BigDecimal("5.0");

    public record ResumoMediaObra(BigDecimal media, long total) {
    }

    private final AvaliacaoRepository avaliacaoRepository;
    private final ObraAudiovisualRepository obraRepository;
    private final UsuarioRepository usuarioRepository;

    @Transactional(readOnly = true)
    public AvaliacaoResumoResponse obterResumo(Long obraId, UUID usuarioId) {
        if (!obraRepository.existsById(obraId)) {
            throw new RecursoNaoEncontradoException("Obra não encontrada.");
        }
        return montarResumo(obraId, usuarioId);
    }

    @Transactional
    public AvaliacaoResumoResponse avaliar(UUID usuarioId, Long obraId, BigDecimal nota) {
        BigDecimal notaValidada = validarENormalizarNota(nota);

        ObraAudiovisual obra = obraRepository.findById(obraId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Obra não encontrada."));
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado."));

        Avaliacao avaliacao = avaliacaoRepository.findByUsuarioIdAndObraId(usuarioId, obraId)
                .map(existente -> {
                    existente.setNota(notaValidada);
                    return existente;
                })
                .orElseGet(() -> Avaliacao.builder()
                        .usuario(usuario)
                        .obra(obra)
                        .nota(notaValidada)
                        .build());

        avaliacaoRepository.saveAndFlush(avaliacao);
        return montarResumo(obraId, usuarioId);
    }

    @Transactional
    public AvaliacaoResumoResponse remover(UUID usuarioId, Long obraId) {
        if (!obraRepository.existsById(obraId)) {
            throw new RecursoNaoEncontradoException("Obra não encontrada.");
        }
        avaliacaoRepository.deleteByUsuarioIdAndObraId(usuarioId, obraId);
        avaliacaoRepository.flush();
        return montarResumo(obraId, usuarioId);
    }

    @Transactional(readOnly = true)
    public Map<Long, ResumoMediaObra> obterResumosEmLote(Collection<Long> obraIds) {
        if (obraIds == null || obraIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, ResumoMediaObra> resumos = new HashMap<>();
        for (AvaliacaoRepository.ResumoNotaObra item : avaliacaoRepository.obterResumosPorObraIds(obraIds)) {
            long total = item.getTotal() != null ? item.getTotal() : 0L;
            BigDecimal media = calcularMedia(item.getMedia(), total);
            resumos.put(item.getObraId(), new ResumoMediaObra(media, total));
        }
        return resumos;
    }

    private AvaliacaoResumoResponse montarResumo(Long obraId, UUID usuarioId) {
        var resumo = avaliacaoRepository.obterResumoPorObraId(obraId).orElse(null);
        long total = resumo != null && resumo.getTotal() != null ? resumo.getTotal() : 0L;
        BigDecimal media = resumo != null ? calcularMedia(resumo.getMedia(), total) : null;
        BigDecimal minhaNota = usuarioId != null
                ? avaliacaoRepository.findByUsuarioIdAndObraId(usuarioId, obraId)
                        .map(Avaliacao::getNota)
                        .orElse(null)
                : null;
        return new AvaliacaoResumoResponse(media, total, minhaNota);
    }

    private BigDecimal calcularMedia(Double mediaBruta, long total) {
        if (total == 0 || mediaBruta == null) {
            return null;
        }
        return BigDecimal.valueOf(mediaBruta).setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal validarENormalizarNota(BigDecimal nota) {
        if (nota == null) {
            throw new RegraNegocioException("A nota é obrigatória.");
        }
        if (nota.compareTo(NOTA_MINIMA) < 0 || nota.compareTo(NOTA_MAXIMA) > 0) {
            throw new RegraNegocioException("A nota deve estar entre 0.5 e 5.0.");
        }
        if (nota.multiply(BigDecimal.TWO).stripTrailingZeros().scale() > 0) {
            throw new RegraNegocioException("A nota deve ser múltiplo de 0.5.");
        }
        return nota.setScale(1, RoundingMode.UNNECESSARY);
    }
}
