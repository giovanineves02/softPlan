package com.example.Backend.dto;

import java.util.List;

// Resposta do POST /api/importacao: o que foi gravado no banco e se o Python recebeu os dados.
public record ResultadoImportacaoDTO(
        boolean sucesso,
        String mensagem,
        String nomeArquivo,
        int totalRegistros,
        int clientesCriados,
        int clientesAtualizados,
        int contratosCriados,
        int linhasIgnoradas,
        boolean etlEnviado,
        List<String> avisos) {
}
