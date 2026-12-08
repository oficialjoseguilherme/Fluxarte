package br.labprog.fluxarte.service;

import br.labprog.fluxarte.dto.request.ObraAudiovisualRequest;
import br.labprog.fluxarte.dto.response.ObraAudiovisualResponse;
import br.labprog.fluxarte.dto.response.UsuarioResponse;
import br.labprog.fluxarte.exceptions.ConflitoException;
import br.labprog.fluxarte.exceptions.RecursoNaoEncontradoException;
import br.labprog.fluxarte.exceptions.RegraNegocioException;
import br.labprog.fluxarte.mapper.ObraAudiovisualMapper;
import br.labprog.fluxarte.mapper.UsuarioMapper;
import br.labprog.fluxarte.model.ObraAudiovisual;
import br.labprog.fluxarte.model.Usuario;
import br.labprog.fluxarte.model.enums.StatusObra;
import br.labprog.fluxarte.model.enums.TipoUsuario;
import br.labprog.fluxarte.model.enums.UnidadeFederativa;
import br.labprog.fluxarte.repository.ObraAudiovisualRepository;
import br.labprog.fluxarte.repository.UsuarioRepository;
import br.labprog.fluxarte.validation.UfValida;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AdminService {
    private static final int TAMANHO_PAGINA = 20;

    private final ObraAudiovisualRepository obras;
    private final UsuarioRepository usuarios;
    private final ObraAudiovisualMapper obraMapper;
    private final UsuarioMapper usuarioMapper;
    private final ObraAudiovisualService obraService;
    private final AuthService authService;

    public record ObraAdmin(ObraAudiovisualResponse obra, StatusObra status, boolean disponivel, String estadoOrigem) {}
    public record EdicaoObra(@NotNull @Valid ObraAudiovisualRequest obra, @UfValida String estadoOrigem) {}
    public record EdicaoUsuario(@NotBlank @Size(max = 255) String nome,
                                @NotBlank @Email @Size(max = 255) String email,
                                @Size(max = 255) String nomeExibicao,
                                @NotNull @Past LocalDate dataNascimento,
                                @UfValida String estado) {}

    @Transactional(readOnly = true)
    public Page<ObraAdmin> listarObras(String consulta, int pagina) {
        String termo = consulta.strip();
        var paginacao = PageRequest.of(pagina, TAMANHO_PAGINA, Sort.by("titulo", "id"));
        var resultados = termo.isEmpty() ? obras.findAll(paginacao)
                : obras.findByTituloContainingIgnoreCaseOrDiretorContainingIgnoreCase(termo, termo, paginacao);
        return resultados.map(this::resumoObra);
    }

    @Transactional(readOnly = true)
    public ObraAdmin buscarObra(long id) {
        return resumoObra(obraService.buscarEntidadePorId(id));
    }

    @Transactional
    public ObraAdmin editarObra(long id, EdicaoObra dados) {
        ObraAudiovisual obra = obraParaEdicao(id);
        obraService.atualizar(id, dados.obra());
        if (dados.obra().generos() != null) {
            obraService.substituirGeneros(obra, dados.obra().generos());
        }
        obra.setDisponivel(dados.obra().disponivel());
        obra.setEstadoOrigem(normalizarEstado(dados.estadoOrigem()));
        return resumoObra(obra);
    }

    @Transactional
    public ObraAdmin alterarAtividadeObra(long id, boolean ativo) {
        ObraAudiovisual obra = obraParaEdicao(id);
        obra.setStatus(ativo ? StatusObra.ATIVO : StatusObra.INATIVO);
        return resumoObra(obra);
    }

    @Transactional(readOnly = true)
    public Page<UsuarioResponse> listarUsuarios(String consulta, int pagina) {
        String termo = consulta.strip();
        var paginacao = PageRequest.of(pagina, TAMANHO_PAGINA, Sort.by("nome", "id"));
        var resultados = termo.isEmpty() ? usuarios.findAll(paginacao)
                : usuarios.findByNomeContainingIgnoreCaseOrEmailContainingIgnoreCase(termo, termo, paginacao);
        return resultados.map(usuarioMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public UsuarioResponse buscarUsuario(UUID id) {
        return usuarios.findById(id).map(usuarioMapper::toResponse)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado."));
    }

    @Transactional
    public UsuarioResponse editarUsuario(UUID id, EdicaoUsuario dados) {
        Usuario usuario = usuarioParaEdicao(id);
        String email = dados.email().strip().toLowerCase(Locale.ROOT);
        if (usuarios.findByEmail(email).filter(outro -> !outro.getId().equals(id)).isPresent()) {
            throw new ConflitoException("Esse e-mail já está em uso.");
        }
        usuario.setEmail(email);
        usuario.setNome(dados.nome().strip());
        usuario.setNomeExibicao(dados.nomeExibicao() == null || dados.nomeExibicao().isBlank()
                ? null : dados.nomeExibicao().strip());
        usuario.setDataNascimento(dados.dataNascimento());
        usuario.setEstado(normalizarEstado(dados.estado()));
        return usuarioMapper.toResponse(usuario);
    }

    @Transactional
    public UsuarioResponse alterarAtividadeUsuario(UUID id, boolean ativo) {
        Usuario usuario = usuarioParaEdicao(id);
        usuario.setAtivo(ativo);
        if (!ativo) authService.logoutTodasSessoes(id);
        return usuarioMapper.toResponse(usuario);
    }

    private ObraAudiovisual obraParaEdicao(long id) {
        return obras.buscarParaAtualizarFavoritos(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Obra não encontrada."));
    }

    private Usuario usuarioParaEdicao(UUID id) {
        Usuario usuario = usuarios.buscarParaAtualizarFavoritos(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado."));
        if (usuario.getTipoUsuario() == TipoUsuario.ADMIN) {
            throw new RegraNegocioException("Contas administrativas estão disponíveis apenas para consulta.");
        }
        return usuario;
    }

    private ObraAdmin resumoObra(ObraAudiovisual obra) {
        return new ObraAdmin(obraMapper.toResponse(obra), obra.getStatus(),
                Boolean.TRUE.equals(obra.getDisponivel()), obra.getEstadoOrigem());
    }

    private String normalizarEstado(String estado) {
        return estado == null || estado.isBlank() ? null : UnidadeFederativa.normalizarOuLancar(estado);
    }
}
