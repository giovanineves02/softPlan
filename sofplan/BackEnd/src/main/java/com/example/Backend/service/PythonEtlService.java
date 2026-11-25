package com.example.Backend.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class PythonEtlService {

    private static final Logger log = LoggerFactory.getLogger(PythonEtlService.class);

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final String etlUrl;
    private final String etlApiKey;

    public PythonEtlService(
            @Value("${etl.api.url:http://localhost:8000/etl}") String etlUrl,
            @Value("${etl.api.key:softplan-etl-key}") String etlApiKey) {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        this.objectMapper = new ObjectMapper();
        this.etlUrl = etlUrl;
        this.etlApiKey = etlApiKey;
    }

    public boolean enviarDadosParaPython(Long loteId, List<Map<String, Object>> linhasValidas) {
        try {
            Map<String, Object> payload = new HashMap<>();
            payload.put("loteId", loteId);
            payload.put("recebidas", linhasValidas == null ? 0 : linhasValidas.size());
            payload.put("linhas", linhasValidas == null ? List.of() : linhasValidas);

            String json = objectMapper.writeValueAsString(payload);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(etlUrl))
                    .header("Content-Type", "application/json")
                    .header("X-ETL-Key", etlApiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .timeout(Duration.ofSeconds(15))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            boolean sucesso = response.statusCode() >= 200 && response.statusCode() < 300;
            if (!sucesso) {
                log.warn("ETL Python respondeu HTTP {} para o lote {}.", response.statusCode(), loteId);
            }
            return sucesso;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            log.warn("Envio do lote {} ao ETL Python foi interrompido.", loteId);
            return false;
        } catch (Exception ex) {
            log.warn("Nao foi possivel enviar o lote {} ao ETL Python ({}): {}", loteId, etlUrl, ex.getMessage());
            return false;
        }
    }
}
