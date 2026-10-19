package com.example.Backend.service;

import com.example.Backend.dto.PasswordChangeRequest;
import com.example.Backend.repository.ContaUsuarioRepository;
import java.nio.charset.StandardCharsets;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PasswordChangeService {

    private final ContaUsuarioRepository repository;
    private final PasswordEncoder passwordEncoder;

    public PasswordChangeService(ContaUsuarioRepository repository, PasswordEncoder passwordEncoder) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public void alterarSenha(PasswordChangeRequest request) {
        if (request.novaSenha().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "A nova senha não pode exceder 72 bytes em UTF-8.");
        }

        var usuario = repository.findByEmailIgnoreCase(request.email().trim())
                .orElseThrow(this::credenciaisInvalidas);

        if (request.senhaAnterior().getBytes(StandardCharsets.UTF_8).length > 72
                || !passwordEncoder.matches(request.senhaAnterior(), usuario.getSenha())) {
            throw credenciaisInvalidas();
        }

        usuario.setSenha(passwordEncoder.encode(request.novaSenha()));
        repository.save(usuario);
    }

    private ResponseStatusException credenciaisInvalidas() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "E-mail ou senha anterior inválidos.");
    }
}
