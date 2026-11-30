package com.example.Backend.exception;

// Já existe um cliente com o mesmo código CTI. Vira HTTP 409.
public class ClienteDuplicadoException extends RuntimeException {

    public ClienteDuplicadoException(String codigo) {
        super("Já existe um cliente com o código " + codigo + ".");
    }
}
