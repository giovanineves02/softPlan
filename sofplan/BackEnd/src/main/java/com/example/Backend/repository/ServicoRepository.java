package com.example.Backend.repository;

import com.example.Backend.model.Servico;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ServicoRepository extends JpaRepository<Servico, Long> {

    Optional<Servico> findFirstByNomeIgnoreCase(String nome);
}
