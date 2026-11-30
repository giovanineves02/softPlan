package com.example.Backend.model;

// Classificação do cliente na carteira da CTI (variável ordinal: A > B > C).
public enum NivelCliente {
    A, B, C;

    // Aceita "a", " B ", "nivel c"... e devolve o enum. Retorna null se não reconhecer.
    public static NivelCliente deTexto(String texto) {
        if (texto == null) {
            return null;
        }
        String limpo = texto.trim().toUpperCase();
        if (limpo.isEmpty()) {
            return null;
        }
        char ultima = limpo.charAt(limpo.length() - 1);
        return switch (ultima) {
            case 'A' -> A;
            case 'B' -> B;
            case 'C' -> C;
            default -> null;
        };
    }
}
