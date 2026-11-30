package com.example.Backend.exception;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

// @RestControllerAdvice: captura as exceções de TODOS os controllers e devolve um JSON claro para o Front-end,
// sempre no formato { status, erro, mensagem, dataHora } (e "campos" quando a validação reprova algum campo).
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ExcelInvalidoException.class)
    public ResponseEntity<Map<String, Object>> excelInvalido(ExcelInvalidoException e) {
        return resposta(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler(ColunaObrigatoriaException.class)
    public ResponseEntity<Map<String, Object>> colunaObrigatoria(ColunaObrigatoriaException e) {
        Map<String, Object> corpo = corpo(HttpStatus.UNPROCESSABLE_CONTENT, e.getMessage());
        corpo.put("colunasFaltando", e.getColunasFaltando());
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(corpo);
    }

    @ExceptionHandler(ClienteDuplicadoException.class)
    public ResponseEntity<Map<String, Object>> clienteDuplicado(ClienteDuplicadoException e) {
        return resposta(HttpStatus.CONFLICT, e.getMessage());
    }

    // O @Valid reprovou algum campo do JSON: devolve 400 com a mensagem de cada campo.
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> validacao(MethodArgumentNotValidException e) {
        Map<String, String> campos = new LinkedHashMap<>();
        e.getBindingResult().getFieldErrors()
                .forEach(erro -> campos.putIfAbsent(erro.getField(), erro.getDefaultMessage()));
        Map<String, Object> corpo = corpo(HttpStatus.BAD_REQUEST, "Verifique os campos: " + String.join("; ",
                campos.entrySet().stream().map(c -> c.getKey() + " " + c.getValue()).toList()) + ".");
        corpo.put("campos", campos);
        return ResponseEntity.badRequest().body(corpo);
    }

    // JSON quebrado ou com tipo errado (ex.: texto onde era número).
    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<Map<String, Object>> requisicaoInvalida(Exception e) {
        return resposta(HttpStatus.BAD_REQUEST, "Requisição inválida: confira o JSON e os tipos dos campos.");
    }

    // Erros que os services já lançam com status definido (404 não encontrado, 409 e-mail repetido, 401 login...).
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, Object>> statusDefinido(ResponseStatusException e) {
        HttpStatusCode status = e.getStatusCode();
        String mensagem = e.getReason() != null ? e.getReason() : "Não foi possível concluir a operação.";
        Map<String, Object> corpo = corpo(status, mensagem);
        return ResponseEntity.status(status).body(corpo);
    }

    // Regra do banco violada: ex. excluir consultor que ainda tem clientes, ou valor único repetido.
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> integridade(DataIntegrityViolationException e) {
        log.warn("Violação de integridade no banco: {}", e.getMostSpecificCause().getMessage());
        return resposta(HttpStatus.CONFLICT,
                "A operação viola uma regra do banco (registro repetido ou ainda vinculado a outros dados).");
    }

    private ResponseEntity<Map<String, Object>> resposta(HttpStatus status, String mensagem) {
        return ResponseEntity.status(status).body(corpo(status, mensagem));
    }

    private Map<String, Object> corpo(HttpStatusCode status, String mensagem) {
        Map<String, Object> corpo = new LinkedHashMap<>();
        corpo.put("status", status.value());
        corpo.put("erro", status instanceof HttpStatus http ? http.getReasonPhrase() : String.valueOf(status.value()));
        corpo.put("mensagem", mensagem);
        corpo.put("dataHora", LocalDateTime.now().toString());
        return corpo;
    }
}
