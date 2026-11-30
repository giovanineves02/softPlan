package com.example.Backend.controller;

import com.example.Backend.dto.ConsultorDTO;
import com.example.Backend.dto.ConsultorRequest;
import com.example.Backend.service.ConsultorService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

// CRUD de consultores (aula 7). O Controller só encaminha; as regras ficam no ConsultorService.
@RestController
@RequestMapping("/api/consultores")
public class ConsultorController {

    private final ConsultorService service;

    public ConsultorController(ConsultorService service) {
        this.service = service;
    }

    @GetMapping
    public List<ConsultorDTO> listar() {
        return service.listar();
    }

    @GetMapping("/{id}")
    public ConsultorDTO buscar(@PathVariable Long id) {
        return service.buscar(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ConsultorDTO criar(@Valid @RequestBody ConsultorRequest request) {
        return service.criar(request);
    }

    @PutMapping("/{id}")
    public ConsultorDTO atualizar(@PathVariable Long id, @Valid @RequestBody ConsultorRequest request) {
        return service.atualizar(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluir(@PathVariable Long id) {
        service.excluir(id);
    }
}
