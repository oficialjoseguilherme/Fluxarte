package br.labprog.fluxarte.controller;

import br.labprog.fluxarte.dto.response.EstadoResponse;
import br.labprog.fluxarte.model.enums.UnidadeFederativa;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/api/estados")
public class EstadoController {

    @GetMapping
    public ResponseEntity<List<EstadoResponse>> listar() {
        List<EstadoResponse> estados = Arrays.stream(UnidadeFederativa.values())
                .map(uf -> new EstadoResponse(uf.name(), uf.getNome()))
                .toList();
        return ResponseEntity.ok(estados);
    }
}
