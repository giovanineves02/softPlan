package com.example.Backend.controller;

import com.example.Backend.dto.ImportacaoRequest;
import com.example.Backend.service.PythonEtlService;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/importacao")
public class ImportacaoController {

    private final PythonEtlService pythonEtlService;

    public ImportacaoController(PythonEtlService pythonEtlService) {
        this.pythonEtlService = pythonEtlService;
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> importar(@RequestBody ImportacaoRequest request) {
        if (request.dados() == null || request.dados().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of(
                    "sucesso", false,
                    "mensagem", "A importação deve conter pelo menos um registro."
            ));
        }

        boolean enviado = pythonEtlService.enviarDadosParaPython(System.currentTimeMillis(), request.dados());

        return ResponseEntity.status(HttpStatus.ACCEPTED).body(Map.of(
                "sucesso", true,
                "mensagem", enviado ? "Dados recebidos pelo backend e enviados ao Python." : "Dados recebidos pelo backend, mas o ETL Python não respondeu com sucesso.",
                "nomeArquivo", request.nomeArquivo() == null ? "" : request.nomeArquivo(),
                "totalRegistros", request.dados().size(),
                "etlEnviado", enviado
        ));
    }
}