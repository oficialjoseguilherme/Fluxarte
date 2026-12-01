package br.labprog.fluxarte.validation;

import br.labprog.fluxarte.model.enums.UnidadeFederativa;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class UfValidaValidator implements ConstraintValidator<UfValida, String> {

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null || value.isBlank()) {
            return true;
        }
        return UnidadeFederativa.isValida(value);
    }
}
