package com.example.Backend.controller;

import com.example.Backend.dto.ContaUsuarioDTO;
import com.example.Backend.dto.LoginRequest;
import com.example.Backend.dto.PasswordChangeRequest;
import com.example.Backend.security.JwtService;
import com.example.Backend.service.ContaUsuarioService;
import com.example.Backend.service.PasswordChangeService;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

// Rotas de autenticação. Login e troca de senha são públicas; /me exige o token JWT.
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final ContaUsuarioService contaUsuarioService;
    private final PasswordChangeService passwordChangeService;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthController(ContaUsuarioService contaUsuarioService,
                          PasswordChangeService passwordChangeService,
                          AuthenticationManager authenticationManager,
                          JwtService jwtService) {
        this.contaUsuarioService = contaUsuarioService;
        this.passwordChangeService = passwordChangeService;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    // POST /api/auth/login -> 200 com { token, usuario }, ou 401 se e-mail/senha não conferem.
    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@Valid @RequestBody LoginRequest request) {
        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(request.email(), request.senha()));
        } catch (AuthenticationException exception) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuário ou senha inválidos.");
        }

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuário ou senha inválidos.");
        }

        String token = jwtService.generateToken(request.email());
        return ResponseEntity.ok(Map.of(
                "token", token,
                "usuario", contaUsuarioService.buscarPorEmail(request.email())
        ));
    }

    // POST /api/auth/password/change -> troca a senha conferindo a senha anterior.
    @PostMapping("/password/change")
    public ResponseEntity<Map<String, String>> alterarSenha(@Valid @RequestBody PasswordChangeRequest request) {
        passwordChangeService.alterarSenha(request);
        return ResponseEntity.ok(Map.of("mensagem", "Senha alterada com sucesso."));
    }

    // GET /api/auth/me -> rota protegida: devolve quem é o dono do token.
    @GetMapping("/me")
    public ContaUsuarioDTO me(Authentication authentication) {
        return contaUsuarioService.buscarPorEmail(authentication.getName());
    }
}
