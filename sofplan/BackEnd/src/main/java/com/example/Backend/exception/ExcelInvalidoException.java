package com.example.Backend.exception;

// Planilha vazia, corrompida ou fora do formato esperado. Vira HTTP 400.
public class ExcelInvalidoException extends RuntimeException {

    public ExcelInvalidoException(String mensagem) {
        super(mensagem);
    }
}
