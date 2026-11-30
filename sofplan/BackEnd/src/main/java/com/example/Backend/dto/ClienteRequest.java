package com.example.Backend.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

// DTO = "formulário" com os campos que o Front-end pode enviar, já validados pelo @Valid.
public record ClienteRequest(
        @NotBlank(message = "é obrigatório") @Size(max = 50, message = "deve ter no máximo 50 caracteres") String codigo,
        @NotBlank(message = "é obrigatório") @Size(max = 150, message = "deve ter no máximo 150 caracteres") String nome,
        @NotBlank(message = "é obrigatório") @Size(max = 100, message = "deve ter no máximo 100 caracteres") String segmento,
        @NotBlank(message = "é obrigatório") @Pattern(regexp = "(?i)[ABC]", message = "deve ser A, B ou C") String nivel,
        @DecimalMin(value = "0", message = "não pode ser negativo") BigDecimal faturamentoAnual,
        Long consultorId) {
}
