package com.example.Backend.controller;

import com.example.Backend.dto.ImportacaoRequest;
import com.example.Backend.dto.ResultadoImportacaoDTO;
import com.example.Backend.service.ImportacaoService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

// Recebe a planilha (já lida pelo Front-end) e entrega ao Service, onde ficam as regras de validação.
@RestController
@RequestMapping("/api/importacao")
public class ImportacaoController {

    private final ImportacaoService service;

    public ImportacaoController(ImportacaoService service) {
        this.service = service;
    }

    // 201 se gravou; 400 (ExcelInvalidoException) ou 422 (ColunaObrigatoriaException) se a planilha não serve.
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ResultadoImportacaoDTO importar(@RequestBody ImportacaoRequest request) {
        return service.importar(request);
    }
}
