package com.example.Backend.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.Backend.repository.ClienteRepository;
import com.example.Backend.repository.ContratoRepository;
import com.example.Backend.repository.ServicoRepository;
import com.example.Backend.repository.TelemetriaRepository;
import com.example.Backend.service.PythonEtlService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

// Sobe a aplicação inteira com um banco H2 em memória (não precisa do Azure) e testa a API de verdade.
@SpringBootTest(properties = {
        "spring.config.import=",
        "spring.datasource.url=jdbc:h2:mem:testes;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "jwt.secret=segredo-de-teste-com-mais-de-32-caracteres-123456"
})
@AutoConfigureMockMvc
class ClienteImportacaoApiTests {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ClienteRepository clienteRepository;

    @Autowired
    private ContratoRepository contratoRepository;

    @Autowired
    private ServicoRepository servicoRepository;

    @Autowired
    private TelemetriaRepository telemetriaRepository;

    @MockitoBean
    private PythonEtlService pythonEtlService; // não chama o Python de verdade no teste

    @BeforeEach
    void limparBanco() {
        contratoRepository.deleteAll();
        servicoRepository.deleteAll();
        clienteRepository.deleteAll();
        telemetriaRepository.deleteAll();
        when(pythonEtlService.enviarDadosParaPython(anyLong(), any())).thenReturn(true);
    }

    @Test
    void semTokenAApiDeClientesResponde401() throws Exception {
        mvc.perform(get("/api/clientes")).andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser
    void crudCompletoDeClientes() throws Exception {
        String json = """
                {"codigo": "cti001", "nome": "Metalúrgica Horizonte", "segmento": "Indústria",
                 "nivel": "a", "faturamentoAnual": 1850000}
                """;
        String resposta = mvc.perform(post("/api/clientes").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigo").value("CTI001"))
                .andExpect(jsonPath("$.nivel").value("A"))
                .andExpect(jsonPath("$.faixaFaturamento").value("R$ 360 mil a R$ 4,8 milhões"))
                .andReturn().getResponse().getContentAsString();
        long id = Long.parseLong(resposta.replaceAll(".*\"id\":(\\d+).*", "$1"));

        // mesmo código de novo -> ClienteDuplicadoException -> 409
        mvc.perform(post("/api/clientes").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensagem").value("Já existe um cliente com o código CTI001."));

        mvc.perform(get("/api/clientes")).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));

        mvc.perform(put("/api/clientes/" + id).contentType(MediaType.APPLICATION_JSON).content(json.replace("\"a\"", "\"B\"")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nivel").value("B"));

        mvc.perform(delete("/api/clientes/" + id)).andExpect(status().isNoContent());
        mvc.perform(get("/api/clientes/" + id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensagem").value("Cliente não encontrado."));
    }

    @Test
    @WithMockUser
    void validacaoDosCamposResponde400ComOsCampos() throws Exception {
        mvc.perform(post("/api/clientes").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\": \"\", \"nome\": \"X\", \"segmento\": \"Y\", \"nivel\": \"Z\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.codigo").value("é obrigatório"))
                .andExpect(jsonPath("$.campos.nivel").value("deve ser A, B ou C"));
    }

    @Test
    @WithMockUser
    void importacaoGravaClientesServicosEContratos() throws Exception {
        String planilha = """
                {"nomeArquivo": "clientes.xlsx", "dados": [
                  {"codigoCliente": "CTI001", "nomeCliente": "Metalúrgica Horizonte", "segmento": "Indústria",
                   "nivelCliente": "A", "faturamentoAnual": 1850000, "servicosContratados": "Internet Dedicada;Firewall",
                   "dataContratacao": "2025-01-15"},
                  {"codigoCliente": "CTI002", "nomeCliente": "Nova Distribuidora", "segmento": "Comércio",
                   "nivelCliente": "b", "faturamentoAnual": "1.320.000,00", "servicosContratados": "Firewall",
                   "dataContratacao": "10/02/2025"},
                  {"codigoCliente": "", "nomeCliente": "Sem código", "segmento": "Serviços", "nivelCliente": "C"}
                ]}
                """;
        mvc.perform(post("/api/importacao").contentType(MediaType.APPLICATION_JSON).content(planilha))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.clientesCriados").value(2))
                .andExpect(jsonPath("$.contratosCriados").value(3))
                .andExpect(jsonPath("$.linhasIgnoradas").value(1))
                .andExpect(jsonPath("$.etlEnviado").value(true));

        // importar a mesma planilha de novo atualiza, não duplica
        mvc.perform(post("/api/importacao").contentType(MediaType.APPLICATION_JSON).content(planilha))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.clientesCriados").value(0))
                .andExpect(jsonPath("$.clientesAtualizados").value(2))
                .andExpect(jsonPath("$.contratosCriados").value(0));

        org.assertj.core.api.Assertions.assertThat(clienteRepository.count()).isEqualTo(2);
        org.assertj.core.api.Assertions.assertThat(servicoRepository.count()).isEqualTo(2);
        org.assertj.core.api.Assertions.assertThat(telemetriaRepository.count()).isEqualTo(4); // 2 uploads + 2 processamentos
    }

    @Test
    @WithMockUser
    void planilhaSemColunaObrigatoriaResponde422() throws Exception {
        mvc.perform(post("/api/importacao").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nomeArquivo\": \"x.xlsx\", \"dados\": [{\"codigoCliente\": \"CTI001\", \"cidade\": \"Campinas\"}]}"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.colunasFaltando[0]").value("segmento"));
        org.assertj.core.api.Assertions.assertThat(clienteRepository.count()).isZero();
        org.assertj.core.api.Assertions.assertThat(telemetriaRepository.findAll().get(0).getStatus()).isEqualTo("ERRO");
    }

    @Test
    @WithMockUser
    void planilhaVaziaResponde400() throws Exception {
        mvc.perform(post("/api/importacao").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nomeArquivo\": \"x.xlsx\", \"dados\": []}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erro").value("Bad Request"));
    }
}
