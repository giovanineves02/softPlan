package com.example.Backend.dto;

import com.example.Backend.model.Cliente;
import java.math.BigDecimal;

// Resposta da API: só os campos que a tela precisa (sem expor a entidade inteira nem dados do consultor).
public record ClienteDTO(
        Long id,
        String codigo,
        String nome,
        String segmento,
        String nivel,
        BigDecimal faturamentoAnual,
        String faixaFaturamento,
        Long consultorId,
        String consultorNome) {

    public static ClienteDTO de(Cliente cliente) {
        return new ClienteDTO(
                cliente.getId(),
                cliente.getCodigo(),
                cliente.getNome(),
                cliente.getSegmento(),
                cliente.getNivel() == null ? null : cliente.getNivel().name(),
                cliente.getFaturamentoAnual(),
                cliente.calcularFaixaFaturamento(),
                cliente.getConsultor() == null ? null : cliente.getConsultor().getId(),
                cliente.getConsultor() == null ? null : cliente.getConsultor().getNome());
    }
}
