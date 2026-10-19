package com.example.Backend.controller;

import com.example.Backend.dto.ConsultorRequest;
import com.example.Backend.dto.ContaUsuarioDTO;
import com.example.Backend.dto.LoginRequest;
import com.example.Backend.dto.PasswordChangeRequest;
import com.example.Backend.dto.UsuarioRequest;
import com.example.Backend.dto.UsuarioDTO;
import com.example.Backend.security.JwtService;
import com.example.Backend.service.ContaUsuarioService;
import com.example.Backend.service.PasswordChangeService;
import com.example.Backend.service.UsuarioService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
public class UsuarioController {

	private final UsuarioService service;
	private final ContaUsuarioService contaUsuarioService;
	private final PasswordChangeService passwordChangeService;
	private final AuthenticationManager authenticationManager;
	private final JwtService jwtService;

	public UsuarioController(
			UsuarioService service,
			ContaUsuarioService contaUsuarioService,
			PasswordChangeService passwordChangeService,
			AuthenticationManager authenticationManager,
			JwtService jwtService) {
		this.service = service;
		this.contaUsuarioService = contaUsuarioService;
		this.passwordChangeService = passwordChangeService;
		this.authenticationManager = authenticationManager;
		this.jwtService = jwtService;
	}

	@PostMapping("/auth/login")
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

	@PostMapping("/auth/password/change")
	public ResponseEntity<Map<String, String>> alterarSenha(@Valid @RequestBody PasswordChangeRequest request) {
		passwordChangeService.alterarSenha(request);
		return ResponseEntity.ok(Map.of("mensagem", "Senha alterada com sucesso."));
	}

	@GetMapping("/usuarios")
	public List<ContaUsuarioDTO> listarUsuarios() {
		return contaUsuarioService.listar();
	}

	@GetMapping("/usuarios/{id}")
	public ContaUsuarioDTO buscarUsuario(@PathVariable Long id) {
		return contaUsuarioService.buscar(id);
	}

	@PostMapping("/usuarios")
	@ResponseStatus(HttpStatus.CREATED)
	public ContaUsuarioDTO criarUsuario(@Valid @RequestBody UsuarioRequest request) {
		return contaUsuarioService.criar(request);
	}

	@PutMapping("/usuarios/{id}")
	public ContaUsuarioDTO atualizarUsuario(@PathVariable Long id, @Valid @RequestBody UsuarioRequest request) {
		return contaUsuarioService.atualizar(id, request);
	}

	@DeleteMapping("/usuarios/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void excluirUsuario(@PathVariable Long id) {
		contaUsuarioService.excluir(id);
	}

	@GetMapping("/consultores")
	public List<UsuarioDTO> listar() {
		return service.listar();
	}

	@GetMapping("/consultores/{id}")
	public UsuarioDTO buscar(@PathVariable Long id) {
		return service.buscar(id);
	}

	@PostMapping("/consultores")
	@ResponseStatus(HttpStatus.CREATED)
	public UsuarioDTO criar(@Valid @RequestBody ConsultorRequest request) {
		return service.criar(request);
	}

	@PutMapping("/consultores/{id}")
	public UsuarioDTO atualizar(@PathVariable Long id, @Valid @RequestBody ConsultorRequest request) {
		return service.atualizar(id, request);
	}

	@DeleteMapping("/consultores/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void excluir(@PathVariable Long id) {
		service.excluir(id);
	}
}
