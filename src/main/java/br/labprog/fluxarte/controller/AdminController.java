package br.labprog.fluxarte.controller;

import br.labprog.fluxarte.dto.response.UsuarioResponse;
import br.labprog.fluxarte.service.AdminService;
import br.labprog.fluxarte.service.AdminService.EdicaoObra;
import br.labprog.fluxarte.service.AdminService.EdicaoUsuario;
import br.labprog.fluxarte.service.AdminService.ObraAdmin;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {
    private final AdminService admin;

    public record Atividade(@NotNull Boolean ativo) {}
    public record Resultados<T>(List<T> itens, int pagina, int totalPaginas) {
        static <T> Resultados<T> de(Page<T> page) {
            return new Resultados<>(page.getContent(), page.getNumber(), page.getTotalPages());
        }
    }

    @GetMapping("/obras")
    public Resultados<ObraAdmin> obras(@RequestParam(defaultValue = "") String q,
                                      @RequestParam(defaultValue = "0") @Min(0) int pagina) {
        return Resultados.de(admin.listarObras(q, pagina));
    }

    @GetMapping("/obras/{id}")
    public ObraAdmin obra(@PathVariable long id) {
        return admin.buscarObra(id);
    }

    @PutMapping("/obras/{id}")
    public ObraAdmin editarObra(@PathVariable long id, @RequestBody @Valid EdicaoObra dados) {
        return admin.editarObra(id, dados);
    }

    @PatchMapping("/obras/{id}/atividade")
    public ObraAdmin atividadeObra(@PathVariable long id, @RequestBody @Valid Atividade dados) {
        return admin.alterarAtividadeObra(id, dados.ativo());
    }

    @GetMapping("/usuarios")
    public Resultados<UsuarioResponse> usuarios(@RequestParam(defaultValue = "") String q,
                                               @RequestParam(defaultValue = "0") @Min(0) int pagina) {
        return Resultados.de(admin.listarUsuarios(q, pagina));
    }

    @GetMapping("/usuarios/{id}")
    public UsuarioResponse usuario(@PathVariable UUID id) {
        return admin.buscarUsuario(id);
    }

    @PutMapping("/usuarios/{id}")
    public UsuarioResponse editarUsuario(@PathVariable UUID id, @RequestBody @Valid EdicaoUsuario dados) {
        return admin.editarUsuario(id, dados);
    }

    @PatchMapping("/usuarios/{id}/atividade")
    public UsuarioResponse atividadeUsuario(@PathVariable UUID id, @RequestBody @Valid Atividade dados) {
        return admin.alterarAtividadeUsuario(id, dados.ativo());
    }
}
