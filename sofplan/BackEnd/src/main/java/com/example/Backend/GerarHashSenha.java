package com.example.Backend;

import java.io.Console;
import java.nio.charset.StandardCharsets;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

public class GerarHashSenha {

    public static void main(String[] args) {
        Console console = System.console();
        if (console == null) {
            System.err.println("Execute este programa em um Prompt de Comando interativo para ocultar a senha digitada.");
            System.exit(1);
            return;
        }

        char[] senha = console.readPassword("Nova senha (8 a 72 caracteres): ");
        char[] confirmacao = console.readPassword("Confirme a nova senha: ");

        if (senha == null || confirmacao == null) {
            System.err.println("Não foi possível ler a senha.");
            System.exit(1);
            return;
        }

        if (senha.length < 8 || new String(senha).getBytes(StandardCharsets.UTF_8).length > 72) {
            System.err.println("A senha precisa ter ao menos 8 caracteres e no máximo 72 bytes em UTF-8.");
            System.exit(1);
            return;
        }

        if (!java.util.Arrays.equals(senha, confirmacao)) {
            System.err.println("As senhas não coincidem.");
            System.exit(1);
            return;
        }

        String hash = new BCryptPasswordEncoder().encode(new String(senha));
        java.util.Arrays.fill(senha, '\0');
        java.util.Arrays.fill(confirmacao, '\0');
        console.printf("%nHash BCrypt para usar na query SQL:%n%s%n", hash);
    }
}
