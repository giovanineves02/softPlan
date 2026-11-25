package com.example.Backend.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.Backend.model.Usuario;
import com.example.Backend.dto.PasswordChangeRequest;
import com.example.Backend.repository.ContaUsuarioRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class PasswordChangeServiceTests {

    @Mock
    private ContaUsuarioRepository repository;

    @Mock
    private PasswordEncoder passwordEncoder;

    private PasswordChangeService service;

    @BeforeEach
    void setUp() {
        service = new PasswordChangeService(repository, passwordEncoder);
    }

    @Test
    void updatesPasswordOnlyAfterMatchingPreviousPassword() {
        Usuario usuario = usuario();
        when(repository.findByEmailIgnoreCase("user@example.com")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("old-password", "stored-hash")).thenReturn(true);
        when(passwordEncoder.encode("new-password")).thenReturn("new-hash");

        service.alterarSenha(new PasswordChangeRequest("user@example.com", "old-password", "new-password"));

        verify(passwordEncoder).matches("old-password", "stored-hash");
        verify(passwordEncoder).encode("new-password");
        verify(repository).save(usuario);
    }

    @Test
    void rejectsIncorrectPreviousPasswordWithoutSaving() {
        Usuario usuario = usuario();
        when(repository.findByEmailIgnoreCase("user@example.com")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("wrong-password", "stored-hash")).thenReturn(false);

        assertThrows(ResponseStatusException.class, () -> service.alterarSenha(
                new PasswordChangeRequest("user@example.com", "wrong-password", "new-password")));

        verify(passwordEncoder, never()).encode(anyString());
        verify(repository, never()).save(any(Usuario.class));
    }

    @Test
    void rejectsUnknownEmailWithoutRevealingWhetherAccountExists() {
        when(repository.findByEmailIgnoreCase("missing@example.com")).thenReturn(Optional.empty());

        assertThrows(ResponseStatusException.class, () -> service.alterarSenha(
                new PasswordChangeRequest("missing@example.com", "old-password", "new-password")));

        verify(passwordEncoder, never()).matches(anyString(), anyString());
        verify(repository, never()).save(any(Usuario.class));
    }

    private Usuario usuario() {
        Usuario usuario = new Usuario();
        usuario.setEmail("user@example.com");
        usuario.setSenha("stored-hash");
        return usuario;
    }
}
