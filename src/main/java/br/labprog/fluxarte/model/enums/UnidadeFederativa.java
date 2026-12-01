package br.labprog.fluxarte.model.enums;

import br.labprog.fluxarte.exceptions.RegraNegocioException;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Getter
@RequiredArgsConstructor
public enum UnidadeFederativa {
    AC("Acre", "NORTE"),
    AL("Alagoas", "NORDESTE"),
    AP("Amapá", "NORTE"),
    AM("Amazonas", "NORTE"),
    BA("Bahia", "NORDESTE"),
    CE("Ceará", "NORDESTE"),
    DF("Distrito Federal", "CENTRO_OESTE"),
    ES("Espírito Santo", "SUDESTE"),
    GO("Goiás", "CENTRO_OESTE"),
    MA("Maranhão", "NORDESTE"),
    MT("Mato Grosso", "CENTRO_OESTE"),
    MS("Mato Grosso do Sul", "CENTRO_OESTE"),
    MG("Minas Gerais", "SUDESTE"),
    PA("Pará", "NORTE"),
    PB("Paraíba", "NORDESTE"),
    PR("Paraná", "SUL"),
    PE("Pernambuco", "NORDESTE"),
    PI("Piauí", "NORDESTE"),
    RJ("Rio de Janeiro", "SUDESTE"),
    RN("Rio Grande do Norte", "NORDESTE"),
    RS("Rio Grande do Sul", "SUL"),
    RO("Rondônia", "NORTE"),
    RR("Roraima", "NORTE"),
    SC("Santa Catarina", "SUL"),
    SP("São Paulo", "SUDESTE"),
    SE("Sergipe", "NORDESTE"),
    TO("Tocantins", "NORTE");

    private final String nome;
    private final String regiao;

    private static final Map<String, UnidadeFederativa> POR_SIGLA = Arrays.stream(values())
            .collect(Collectors.toUnmodifiableMap(Enum::name, Function.identity()));

    public static Optional<UnidadeFederativa> buscarPorSigla(String sigla) {
        if (sigla == null || sigla.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(POR_SIGLA.get(sigla.trim().toUpperCase()));
    }

    public static boolean isValida(String sigla) {
        return buscarPorSigla(sigla).isPresent();
    }

    public static String normalizarOuLancar(String sigla) {
        if (sigla == null || sigla.isBlank()) {
            return null;
        }
        return buscarPorSigla(sigla)
                .map(Enum::name)
                .orElseThrow(() -> new RegraNegocioException("Sigla de estado (UF) inválida: " + sigla));
    }
}
