package com.example.Backend.controller;

import com.example.Backend.dto.ContaUsuarioDTO;
import com.example.Backend.dto.UsuarioRequest;
import com.example.Backend.service.ContaUsuarioService;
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

// CRUD das contas que fazem login no sistema (tabela usuarios). Todas as rotas exigem token.
@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final ContaUsuarioService service;

    public UsuarioController(ContaUsuarioService service) {
        this.service = service;
    }

    @GetMapping
    public List<ContaUsuarioDTO> listar() {
        return service.listar();
    }

    @GetMapping("/{id}")
    public ContaUsuarioDTO buscar(@PathVariable Long id) {
        return service.buscar(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ContaUsuarioDTO criar(@Valid @RequestBody UsuarioRequest request) {
        return service.criar(request);
    }

    @PutMapping("/{id}")
    public ContaUsuarioDTO atualizar(@PathVariable Long id, @Valid @RequestBody UsuarioRequest request) {
        return service.atualizar(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluir(@PathVariable Long id) {
        service.excluir(id);
    }
}
