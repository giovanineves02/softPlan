package com.example.Backend.repository;

import com.example.Backend.model.Cliente;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClienteRepository extends JpaRepository<Cliente, Long> {

    Optional<Cliente> findByCodigoIgnoreCase(String codigo); // SELECT * FROM clientes WHERE lower(codigo) = lower(?)

    boolean existsByCodigoIgnoreCase(String codigo);
}
