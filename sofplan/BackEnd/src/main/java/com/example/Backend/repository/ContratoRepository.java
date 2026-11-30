package com.example.Backend.repository;

import com.example.Backend.model.Cliente;
import com.example.Backend.model.Contrato;
import com.example.Backend.model.Servico;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ContratoRepository extends JpaRepository<Contrato, Long> {

    boolean existsByClienteAndServico(Cliente cliente, Servico servico); // evita contrato repetido ao importar a mesma planilha de novo

    boolean existsByCliente(Cliente cliente);
}
