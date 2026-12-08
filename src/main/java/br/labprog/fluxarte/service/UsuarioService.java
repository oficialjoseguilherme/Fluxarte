package br.labprog.fluxarte.service;

import br.labprog.fluxarte.dto.request.UsuarioCadastroRequest;
import br.labprog.fluxarte.dto.response.UsuarioResponse;
import br.labprog.fluxarte.exceptions.ConflitoException;
import br.labprog.fluxarte.exceptions.RecursoNaoEncontradoException;
import br.labprog.fluxarte.exceptions.RegraNegocioException;
import br.labprog.fluxarte.mapper.UsuarioMapper;
import br.labprog.fluxarte.model.GeneroObra;
import br.labprog.fluxarte.model.ObraAudiovisual;
import br.labprog.fluxarte.model.SolicitacaoProdutor;
import br.labprog.fluxarte.model.Usuario;
import br.labprog.fluxarte.model.enums.NomeGenero;
import br.labprog.fluxarte.model.enums.StatusAprovacao;
import br.labprog.fluxarte.model.enums.TipoUsuario;
import br.labprog.fluxarte.model.enums.UnidadeFederativa;
import br.labprog.fluxarte.repository.GeneroObraRepository;
import br.labprog.fluxarte.repository.ObraAudiovisualRepository;
import br.labprog.fluxarte.repository.RecomendacaoRepository;
import br.labprog.fluxarte.repository.SolicitacaoProdutorRepository;
import br.labprog.fluxarte.repository.UsuarioRepository;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final UsuarioMapper usuarioMapper;
    private final GeneroObraRepository generoRepository;
    private final ObraAudiovisualRepository obraRepository;
    private final RecomendacaoRepository recomendacaoRepository;
    private final SolicitacaoProdutorRepository solicitacaoProdutorRepository;
    private final AuthService authService;

    @Transactional
    public UsuarioResponse cadastrar(UsuarioCadastroRequest request) {
        return cadastrar(request, TipoUsuario.ESPECTADOR);
    }

    private UsuarioResponse cadastrar(UsuarioCadastroRequest request, TipoUsuario tipoUsuario) {
        if (tipoUsuario != TipoUsuario.ESPECTADOR && tipoUsuario != TipoUsuario.PRODUTOR) {
            throw new RegraNegocioException("Selecione um tipo de perfil válido para o cadastro.");
        }
        if (request == null) {
            throw new RegraNegocioException("Dados de cadastro sao obrigatorios");
        }
        if (request.nome() == null || request.nome().isBlank()) {
            throw new RegraNegocioException("O nome não pode ser nulo ou em branco.");
        }
        if (request.email() == null || request.email().isBlank()) {
            throw new RegraNegocioException("O email não pode ser nulo ou em branco.");
        }
        if (request.senha() == null || request.senha().isBlank()) {
            throw new RegraNegocioException("A senha não pode ser nula ou em branco");
        }

        if (usuarioRepository.existsByEmail(request.email())) {
            throw new ConflitoException("Ja existe um usuario cadastrado com esse email");
        }

        Usuario usuario = usuarioMapper.toEntity(request);
        // Contas públicas iniciam sempre como ESPECTADOR; solicitação de PRODUTOR segue para a fila de aprovação.
        usuario.setTipoUsuario(TipoUsuario.ESPECTADOR);
        usuario.setSenhaHash(passwordEncoder.encode(request.senha()));

        Usuario salvo = usuarioRepository.save(usuario);
        if (tipoUsuario == TipoUsuario.PRODUTOR) {
            solicitacaoProdutorRepository.save(SolicitacaoProdutor.builder()
                    .usuario(salvo)
                    .status(StatusAprovacao.PENDENTE)
                    .justificativa("Solicitação criada no cadastro de usuário.")
                    .build());
        }
        return usuarioMapper.toResponse(salvo);
    }

    @Transactional
    public br.labprog.fluxarte.dto.auth.UsuarioResponse cadastrarAuth(
            String nome, String email, String senha, LocalDate dataNascimento, TipoUsuario tipoUsuario) {
        TipoUsuario perfil = tipoUsuario != null ? tipoUsuario : TipoUsuario.ESPECTADOR;
        UsuarioCadastroRequest request = new UsuarioCadastroRequest(
                nome, email, senha, dataNascimento, null, false
        );
        UsuarioResponse salvo = cadastrar(request, perfil);
        return new br.labprog.fluxarte.dto.auth.UsuarioResponse(
                salvo.id(), salvo.nome(), salvo.email(), salvo.nomeExibicao(), salvo.tipoUsuario()
        );
    }

    @Transactional(readOnly = true)
    public UsuarioResponse buscarPorId(UUID id) {
        return usuarioMapper.toResponse(buscarEntidadePorId(id));
    }

    @Transactional(readOnly = true)
    public Usuario buscarEntidadePorId(UUID id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuario nao encontrado"));
    }

    @Transactional
    public UsuarioResponse atualizarPerfil(UUID id, String nomeExibicao, Boolean aceitaConteudoAdulto, String estado) {
        Usuario usuario = buscarEntidadePorId(id);

        if (nomeExibicao != null && !nomeExibicao.isBlank()) {
            usuario.setNomeExibicao(nomeExibicao);
        }
        if (aceitaConteudoAdulto != null) {
            usuario.setAceitaConteudoAdulto(aceitaConteudoAdulto);
        }
        boolean estadoAlterado = false;
        if (estado != null) {
            String estadoNormalizado = UnidadeFederativa.normalizarOuLancar(estado);
            estadoAlterado = !Objects.equals(estadoNormalizado, usuario.getEstado());
            usuario.setEstado(estadoNormalizado);
        }

        Usuario salvo = usuarioRepository.save(usuario);
        if (estadoAlterado) {
            recomendacaoRepository.deleteByUsuarioId(id);
        }
        return usuarioMapper.toResponse(salvo);
    }

    @Transactional
    public UsuarioResponse atualizarPerfil(UUID id, String nomeExibicao, Boolean aceitaConteudoAdulto) {
        return atualizarPerfil(id, nomeExibicao, aceitaConteudoAdulto, null);
    }

    @Transactional
    public UsuarioResponse alterarEmail(UUID id, String email, String senhaAtual) {
        Usuario usuario = conferirSenhaAtual(id, senhaAtual);
        if (!usuario.getEmail().equals(email)) {
            if (usuarioRepository.existsByEmail(email)) {
                throw new ConflitoException("Este e-mail já está em uso.");
            }
            usuario.setEmail(email);
        }
        return usuarioMapper.toResponse(usuario);
    }

    @Transactional
    public void alterarSenha(UUID id, String senhaAtual, String novaSenha) {
        Usuario usuario = conferirSenhaAtual(id, senhaAtual);
        if (novaSenha.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new RegraNegocioException("A nova senha deve ter no máximo 72 bytes.");
        }
        usuario.setSenhaHash(passwordEncoder.encode(novaSenha));
        authService.logoutTodasSessoes(id);
    }

    private Usuario conferirSenhaAtual(UUID id, String senhaAtual) {
        Usuario usuario = usuarioRepository.buscarParaAtualizarFavoritos(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado."));
        if (senhaAtual.getBytes(StandardCharsets.UTF_8).length > 72
                || !passwordEncoder.matches(senhaAtual, usuario.getSenhaHash())) {
            throw new RegraNegocioException("A senha atual está incorreta.");
        }
        return usuario;
    }

    @Transactional
    public void concluirOnboarding(UUID id, String estado, Set<NomeGenero> generos, Set<Long> obraIds) {
        usuarioRepository.buscarParaAtualizarFavoritos(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuario nao encontrado"));

        atualizarPerfil(id, null, null, estado);
        atualizarGenerosPreferidos(id, generos);
        Set<Long> obrasSalvas = atualizarObrasInteresse(id, obraIds);
        if (!obrasSalvas.equals(obraIds)) {
            throw new RegraNegocioException("Uma das obras selecionadas não está mais disponível no catálogo.");
        }
        recomendacaoRepository.deleteByUsuarioId(id);
    }

    @Transactional
    public Set<Long> atualizarObrasInteresse(UUID id, Set<Long> obraIds) {
        if (obraIds == null) {
            throw new RegraNegocioException("A lista de obras de interesse não pode ser nula");
        }
        Usuario usuario = buscarEntidadePorId(id);
        usuario.getObrasInteresse().clear();
        for (Long obraId : obraIds) {
            obraRepository.findById(obraId).ifPresent(usuario.getObrasInteresse()::add);
        }
        Usuario salvo = usuarioRepository.save(usuario);
        recomendacaoRepository.deleteByUsuarioId(id);
        return salvo.getObrasInteresse().stream()
                .map(ObraAudiovisual::getId)
                .collect(Collectors.toSet());
    }

    @Transactional(readOnly = true)
    public Set<Long> listarObrasInteresse(UUID id) {
        Usuario usuario = buscarEntidadePorId(id);
        return usuario.getObrasInteresse().stream()
                .map(ObraAudiovisual::getId)
                .collect(Collectors.toSet());
    }

    @Transactional
    public void desativar(UUID id) {
        Usuario usuario = buscarEntidadePorId(id);
        usuario.setAtivo(false);
        usuarioRepository.save(usuario);
    }

    @Transactional(readOnly = true)
    public boolean autenticar(@NonNull String email, String senha) {
        return usuarioRepository.findByEmail(email)
                .filter(usuario -> Boolean.TRUE.equals(usuario.getAtivo()))
                .map(usuario -> passwordEncoder.matches(senha, usuario.getSenhaHash()))
                .orElse(false);
    }

    @Transactional
    public Set<NomeGenero> atualizarGenerosPreferidos(UUID id, Set<NomeGenero> nomesGeneros) {
        if (nomesGeneros == null) {
            throw new RegraNegocioException("A lista de gêneros preferidos não pode ser nula");
        }
        Usuario usuario = buscarEntidadePorId(id);
        usuario.getGenerosPreferidos().clear();
        for (NomeGenero nome : nomesGeneros) {
            generoRepository.findByNome(nome)
                    .ifPresent(usuario.getGenerosPreferidos()::add);
        }
        Usuario salvo = usuarioRepository.save(usuario);
        recomendacaoRepository.deleteByUsuarioId(id);
        return salvo.getGenerosPreferidos().stream()
                .map(GeneroObra::getNome)
                .collect(Collectors.toSet());
    }

    @Transactional(readOnly = true)
    public Set<NomeGenero> listarGenerosPreferidos(UUID id) {
        Usuario usuario = buscarEntidadePorId(id);
        return usuario.getGenerosPreferidos().stream()
                .map(GeneroObra::getNome)
                .collect(Collectors.toSet());
    }
}
