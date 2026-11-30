package com.example.Backend.repository;

import com.example.Backend.model.Consultor;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

// Repository = ponte com o banco. O Spring Data JPA escreve o SQL a partir do nome do método.
public interface ConsultorRepository extends JpaRepository<Consultor, Long> {

	Optional<Consultor> findByEmailIgnoreCase(String email); // SELECT ... WHERE lower(email) = lower(?)

	boolean existsByEmailIgnoreCase(String email);

	Optional<Consultor> findFirstByNomeIgnoreCase(String nome); // usado na importação: liga o cliente ao consultor da planilha
}
