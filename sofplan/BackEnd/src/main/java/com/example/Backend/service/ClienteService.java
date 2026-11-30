package com.example.Backend.service;

import com.example.Backend.dto.ClienteDTO;
import com.example.Backend.dto.ClienteRequest;
import com.example.Backend.exception.ClienteDuplicadoException;
import com.example.Backend.model.Cliente;
import com.example.Backend.model.Consultor;
import com.example.Backend.model.NivelCliente;
import com.example.Backend.repository.ClienteRepository;
import com.example.Backend.repository.ConsultorRepository;
import com.example.Backend.repository.ContratoRepository;
import java.util.Comparator;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

// Service = cérebro do CRUD de clientes: aplica as regras e só depois chama o Repository.
@Service
public class ClienteService {

    private final ClienteRepository repository;
    private final ConsultorRepository consultorRepository;
    private final ContratoRepository contratoRepository;

    public ClienteService(ClienteRepository repository,
                          ConsultorRepository consultorRepository,
                          ContratoRepository contratoRepository) {
        this.repository = repository;
        this.consultorRepository = consultorRepository;
        this.contratoRepository = contratoRepository;
    }

    @Transactional(readOnly = true)
    public List<ClienteDTO> listar() {
        return repository.findAll().stream()
                .sorted(Comparator.comparing(Cliente::getCodigo, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))
                .map(ClienteDTO::de)
                .toList();
    }

    @Transactional(readOnly = true)
    public ClienteDTO buscar(Long id) {
        return ClienteDTO.de(obter(id));
    }

    @Transactional
    public ClienteDTO criar(ClienteRequest request) {
        String codigo = request.codigo().trim().toUpperCase();
        if (repository.existsByCodigoIgnoreCase(codigo)) { // regra: código CTI não pode repetir
            throw new ClienteDuplicadoException(codigo);
        }
        Cliente cliente = new Cliente();
        preencher(cliente, request, codigo);
        return ClienteDTO.de(repository.save(cliente)); // INSERT
    }

    @Transactional
    public ClienteDTO atualizar(Long id, ClienteRequest request) {
        Cliente cliente = obter(id);
        String codigo = request.codigo().trim().toUpperCase();
        repository.findByCodigoIgnoreCase(codigo)
                .filter(outro -> !outro.getId().equals(id))
                .ifPresent(outro -> {
                    throw new ClienteDuplicadoException(codigo);
                });
        preencher(cliente, request, codigo);
        return ClienteDTO.de(repository.save(cliente)); // id já existe: vira UPDATE
    }

    @Transactional
    public void excluir(Long id) {
        Cliente cliente = obter(id);
        if (contratoRepository.existsByCliente(cliente)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Este cliente possui contratos vinculados e não pode ser excluído.");
        }
        repository.delete(cliente); // DELETE
    }

    private Cliente obter(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cliente não encontrado."));
    }

    private void preencher(Cliente cliente, ClienteRequest request, String codigo) {
        cliente.setCodigo(codigo);
        cliente.setNome(request.nome().trim());
        cliente.setSegmento(request.segmento().trim());
        cliente.setNivel(NivelCliente.deTexto(request.nivel()));
        cliente.setFaturamentoAnual(request.faturamentoAnual());
        cliente.setConsultor(buscarConsultor(request.consultorId()));
    }

    private Consultor buscarConsultor(Long consultorId) {
        if (consultorId == null) {
            return null;
        }
        return consultorRepository.findById(consultorId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Consultor informado não existe."));
    }
}
