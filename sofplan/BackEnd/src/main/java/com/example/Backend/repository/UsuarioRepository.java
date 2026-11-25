package com.example.Backend.repository;

import com.example.Backend.model.Consultor;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UsuarioRepository extends JpaRepository<Consultor, Long> {

	Optional<Consultor> findByEmailIgnoreCase(String email);

	boolean existsByEmailIgnoreCase(String email);
}
