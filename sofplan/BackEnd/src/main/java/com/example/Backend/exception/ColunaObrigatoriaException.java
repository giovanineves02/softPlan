package com.example.Backend.exception;

import java.util.List;

// A planilha não tem uma coluna que o sistema precisa (ex.: "segmento"). Vira HTTP 422.
public class ColunaObrigatoriaException extends RuntimeException {

    private final List<String> colunasFaltando;

    public ColunaObrigatoriaException(List<String> colunasFaltando) {
        super("A planilha não tem a(s) coluna(s) obrigatória(s): " + String.join(", ", colunasFaltando) + ".");
        this.colunasFaltando = List.copyOf(colunasFaltando);
    }

    public List<String> getColunasFaltando() {
        return colunasFaltando;
    }
}
