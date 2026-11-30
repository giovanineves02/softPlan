package com.example.Backend.controller;

import com.example.Backend.dto.ClienteDTO;
import com.example.Backend.dto.ClienteRequest;
import com.example.Backend.service.ClienteService;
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

// Controller = porta HTTP. Só recebe o pedido e encaminha para o Service.
@RestController
@RequestMapping("/api/clientes")
public class ClienteController {

    private final ClienteService service;

    public ClienteController(ClienteService service) {
        this.service = service;
    }

    @GetMapping // GET /api/clientes -> 200 com a lista
    public List<ClienteDTO> listar() {
        return service.listar();
    }

    @GetMapping("/{id}") // GET /api/clientes/1 -> 200, ou 404 se não existir
    public ClienteDTO buscar(@PathVariable Long id) {
        return service.buscar(id);
    }

    @PostMapping // POST /api/clientes -> 201 Created (400 se inválido, 409 se o código já existe)
    @ResponseStatus(HttpStatus.CREATED)
    public ClienteDTO criar(@Valid @RequestBody ClienteRequest request) {
        return service.criar(request);
    }

    @PutMapping("/{id}") // PUT /api/clientes/1 -> 200
    public ClienteDTO atualizar(@PathVariable Long id, @Valid @RequestBody ClienteRequest request) {
        return service.atualizar(id, request);
    }

    @DeleteMapping("/{id}") // DELETE /api/clientes/1 -> 204 No Content
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluir(@PathVariable Long id) {
        service.excluir(id);
    }
}
