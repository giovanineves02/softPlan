package com.example.Backend.service;

import com.example.Backend.model.Consultor;
import com.example.Backend.dto.ConsultorRequest;
import com.example.Backend.dto.ConsultorDTO;
import com.example.Backend.repository.ConsultorRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

// Service = cérebro: aplica as regras (e-mail único, senha com BCrypt) e só depois chama o Repository.
@Service
public class ConsultorService {

	private final ConsultorRepository repository;
	private final PasswordEncoder passwordEncoder;

	public ConsultorService(ConsultorRepository repository, PasswordEncoder passwordEncoder) {
		this.repository = repository;
		this.passwordEncoder = passwordEncoder;
	}

	public List<ConsultorDTO> listar() {
		return repository.findAll().stream().map(this::toDto).toList();
	}

	public ConsultorDTO buscar(Long id) {
		return toDto(obterConsultor(id));
	}

	@Transactional // se der erro no meio, o banco desfaz a alteração
	public ConsultorDTO criar(ConsultorRequest request) {
		String email = normalizarEmail(request.email());
		if (repository.existsByEmailIgnoreCase(email)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Este e-mail já está cadastrado.");
		}

		Consultor consultor = new Consultor();
		preencher(consultor, request, email);
		consultor.setSenha(passwordEncoder.encode(request.senha()));
		return toDto(repository.save(consultor));
	}

	@Transactional // se der erro no meio, o banco desfaz a alteração
	public ConsultorDTO atualizar(Long id, ConsultorRequest request) {
		Consultor consultor = obterConsultor(id);
		String email = normalizarEmail(request.email());
		repository.findByEmailIgnoreCase(email)
				.filter(existente -> !existente.getId().equals(id))
				.ifPresent(existente -> {
					throw new ResponseStatusException(HttpStatus.CONFLICT, "Este e-mail já está cadastrado.");
				});

		preencher(consultor, request, email);
		consultor.setSenha(passwordEncoder.encode(request.senha()));
		return toDto(repository.save(consultor));
	}

	@Transactional // se der erro no meio, o banco desfaz a alteração
	public void excluir(Long id) {
		repository.delete(obterConsultor(id));
	}

	public ConsultorDTO buscarPorEmail(String email) {
		Consultor consultor = repository.findByEmailIgnoreCase(normalizarEmail(email))
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Consultor não encontrado."));
		return toDto(consultor);
	}

	private Consultor obterConsultor(Long id) {
		return repository.findById(id)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Consultor não encontrado."));
	}

	private void preencher(Consultor consultor, ConsultorRequest request, String email) {
		consultor.setNome(request.nome().trim());
		consultor.setMatricula(request.matricula().trim());
		consultor.setEmail(email);
	}

	private String normalizarEmail(String email) {
		return email.trim().toLowerCase();
	}

	private ConsultorDTO toDto(Consultor consultor) {
		return new ConsultorDTO(consultor.getId(), consultor.getNome(), consultor.getMatricula(), consultor.getEmail());
	}
}
