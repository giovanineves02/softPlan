package com.example.Backend.service;

import com.example.Backend.dto.ImportacaoRequest;
import com.example.Backend.dto.ResultadoImportacaoDTO;
import com.example.Backend.exception.ColunaObrigatoriaException;
import com.example.Backend.exception.ExcelInvalidoException;
import com.example.Backend.model.Cliente;
import com.example.Backend.model.Consultor;
import com.example.Backend.model.Contrato;
import com.example.Backend.model.NivelCliente;
import com.example.Backend.model.Servico;
import com.example.Backend.model.Telemetria;
import com.example.Backend.repository.ClienteRepository;
import com.example.Backend.repository.ConsultorRepository;
import com.example.Backend.repository.ContratoRepository;
import com.example.Backend.repository.ServicoRepository;
import com.example.Backend.repository.TelemetriaRepository;
import java.math.BigDecimal;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

// Regras da planilha ficam no Service (aula 7): o Controller só recebe o JSON e o Repository só grava.
// Fluxo: valida -> grava clientes/serviços/contratos no banco -> registra telemetria -> envia ao Python.
@Service
public class ImportacaoService {

    private static final Logger log = LoggerFactory.getLogger(ImportacaoService.class);
    private static final int MAX_AVISOS = 50;

    // Nomes aceitos para cada coluna (comparados sem acento, sem espaço e em minúsculas).
    private static final List<String> COLUNA_CODIGO = List.of("codigocliente", "codcliente", "clientecti", "codigocti", "codigo", "cliente");
    private static final List<String> COLUNA_NOME = List.of("nomecliente", "razaosocial", "nomeempresa", "empresa", "nome");
    private static final List<String> COLUNA_SEGMENTO = List.of("segmento", "segmentoatuacao", "setor");
    private static final List<String> COLUNA_NIVEL = List.of("nivelcliente", "nivel", "classificacao", "classe");
    private static final List<String> COLUNA_FATURAMENTO = List.of("faturamentoanual", "faixafaturamento", "faturamento", "receita");
    private static final List<String> COLUNA_CONSULTOR = List.of("consultor", "consultorresponsavel");
    private static final List<String> COLUNA_SERVICOS = List.of("servicoscontratados", "servicos", "servico");
    private static final List<String> COLUNA_DATA = List.of("datacontratacao", "datainicio", "data");

    private final ClienteRepository clienteRepository;
    private final ConsultorRepository consultorRepository;
    private final ServicoRepository servicoRepository;
    private final ContratoRepository contratoRepository;
    private final TelemetriaRepository telemetriaRepository;
    private final PythonEtlService pythonEtlService;
    private final TransactionTemplate transacao;

    public ImportacaoService(ClienteRepository clienteRepository,
                             ConsultorRepository consultorRepository,
                             ServicoRepository servicoRepository,
                             ContratoRepository contratoRepository,
                             TelemetriaRepository telemetriaRepository,
                             PythonEtlService pythonEtlService,
                             PlatformTransactionManager transactionManager) {
        this.clienteRepository = clienteRepository;
        this.consultorRepository = consultorRepository;
        this.servicoRepository = servicoRepository;
        this.contratoRepository = contratoRepository;
        this.telemetriaRepository = telemetriaRepository;
        this.pythonEtlService = pythonEtlService;
        this.transacao = new TransactionTemplate(transactionManager);
    }

    public ResultadoImportacaoDTO importar(ImportacaoRequest request) {
        String arquivo = request.nomeArquivo() == null || request.nomeArquivo().isBlank() ? "planilha" : request.nomeArquivo().trim();

        Contagem contagem;
        try {
            List<Map<String, Object>> linhas = validarPlanilha(request.dados());
            Colunas colunas = identificarColunas(linhas);
            // Tudo dentro de uma transação: se algo falhar no meio, o banco desfaz a importação inteira.
            contagem = transacao.execute(status -> gravar(linhas, colunas));
            registrarTelemetria(new Telemetria("UPLOAD", arquivo, "SUCESSO", contagem.resumo()));
        } catch (RuntimeException erro) {
            registrarTelemetria(new Telemetria("UPLOAD", arquivo, "ERRO", erro.getMessage()));
            throw erro; // o GlobalExceptionHandler transforma em resposta HTTP clara
        }

        boolean enviado = pythonEtlService.enviarDadosParaPython(System.currentTimeMillis(), request.dados());
        registrarTelemetria(new Telemetria("PROCESSAMENTO", arquivo, enviado ? "SUCESSO" : "ERRO",
                enviado ? "Dados enviados ao ETL Python." : "O ETL Python não respondeu com sucesso."));

        String mensagem = "Planilha gravada no banco: " + contagem.resumo()
                + (enviado ? " Dados enviados ao Python." : " O ETL Python não respondeu; a análise pode ficar desatualizada.");
        return new ResultadoImportacaoDTO(true, mensagem, arquivo, request.dados().size(),
                contagem.clientesCriados, contagem.clientesAtualizados, contagem.contratosCriados,
                contagem.linhasIgnoradas, enviado, contagem.avisos);
    }

    // ---------- 1. Validação (lança ExcelInvalidoException / ColunaObrigatoriaException) ----------

    private List<Map<String, Object>> validarPlanilha(List<Map<String, Object>> dados) {
        if (dados == null || dados.isEmpty()) {
            throw new ExcelInvalidoException("A planilha está vazia ou não pôde ser lida. Envie um arquivo .xlsx ou .csv com pelo menos um registro.");
        }
        if (dados.stream().anyMatch(linha -> linha == null)) {
            throw new ExcelInvalidoException("A planilha contém linhas em formato inválido.");
        }
        return dados;
    }

    private Colunas identificarColunas(List<Map<String, Object>> linhas) {
        Set<String> nomes = new LinkedHashSet<>();
        linhas.forEach(linha -> nomes.addAll(linha.keySet()));
        Set<String> usadas = new HashSet<>();

        String codigo = encontrar(nomes, COLUNA_CODIGO, usadas);
        String segmento = encontrar(nomes, COLUNA_SEGMENTO, usadas);
        String nivel = encontrar(nomes, COLUNA_NIVEL, usadas);

        List<String> faltando = new ArrayList<>();
        if (codigo == null) faltando.add("código do cliente");
        if (segmento == null) faltando.add("segmento");
        if (nivel == null) faltando.add("nível do cliente (A/B/C)");
        if (!faltando.isEmpty()) {
            throw new ColunaObrigatoriaException(faltando);
        }

        return new Colunas(codigo,
                encontrar(nomes, COLUNA_NOME, usadas),
                segmento,
                nivel,
                encontrar(nomes, COLUNA_FATURAMENTO, usadas),
                encontrar(nomes, COLUNA_CONSULTOR, usadas),
                encontrar(nomes, COLUNA_SERVICOS, usadas),
                encontrar(nomes, COLUNA_DATA, usadas));
    }

    // Primeiro procura nome exato; depois, um nome de coluna que contenha o apelido (ex.: "Segmento de atuação").
    private String encontrar(Set<String> colunas, List<String> apelidos, Set<String> usadas) {
        for (String apelido : apelidos) {
            for (String coluna : colunas) {
                if (!usadas.contains(coluna) && chave(coluna).equals(apelido)) {
                    usadas.add(coluna);
                    return coluna;
                }
            }
        }
        for (String apelido : apelidos) {
            if (apelido.length() < 6) continue; // apelidos curtos só valem com nome exato
            for (String coluna : colunas) {
                if (!usadas.contains(coluna) && chave(coluna).contains(apelido)) {
                    usadas.add(coluna);
                    return coluna;
                }
            }
        }
        return null;
    }

    // ---------- 2. Gravação no banco ----------

    private Contagem gravar(List<Map<String, Object>> linhas, Colunas colunas) {
        Contagem contagem = new Contagem();

        // Carrega o que já existe uma vez só, para não consultar o banco a cada linha.
        Map<String, Cliente> clientes = new HashMap<>();
        clienteRepository.findAll().forEach(c -> { if (c.getCodigo() != null) clientes.put(c.getCodigo().toUpperCase(), c); });
        Map<String, Servico> servicos = new HashMap<>();
        servicoRepository.findAll().forEach(s -> { if (s.getNome() != null) servicos.put(s.getNome().toLowerCase(Locale.ROOT), s); });
        Map<String, Consultor> consultores = new HashMap<>();
        consultorRepository.findAll().forEach(c -> { if (c.getNome() != null) consultores.put(c.getNome().trim().toLowerCase(Locale.ROOT), c); });
        Set<String> contratosExistentes = new HashSet<>();
        contratoRepository.findAll().forEach(c -> {
            if (c.getCliente() != null && c.getServico() != null) {
                contratosExistentes.add(c.getCliente().getId() + ":" + c.getServico().getId());
            }
        });
        Set<String> codigosDestaPlanilha = new HashSet<>();

        for (int i = 0; i < linhas.size(); i++) {
            Map<String, Object> linha = linhas.get(i);
            int numeroLinha = i + 2; // linha 1 da planilha é o cabeçalho

            String codigo = texto(linha.get(colunas.codigo)).toUpperCase();
            if (codigo.isEmpty()) {
                contagem.ignorar(numeroLinha, "sem código do cliente; linha ignorada.");
                continue;
            }
            if (codigo.length() > 50) {
                contagem.ignorar(numeroLinha, "código do cliente com mais de 50 caracteres; linha ignorada.");
                continue;
            }

            Cliente cliente = clientes.get(codigo);
            boolean novo = cliente == null;
            if (novo) {
                cliente = new Cliente();
                cliente.setCodigo(codigo);
            }
            if (!codigosDestaPlanilha.add(codigo)) {
                contagem.aviso(numeroLinha, "código " + codigo + " repetido na planilha; os dados foram somados ao mesmo cliente.");
            }

            String nome = texto(colunas.nome == null ? null : linha.get(colunas.nome));
            if (!nome.isEmpty()) cliente.setNome(limitar(nome, 150));
            else if (cliente.getNome() == null) cliente.setNome(codigo);

            String segmento = texto(linha.get(colunas.segmento));
            if (!segmento.isEmpty()) cliente.setSegmento(limitar(segmento, 100));
            else contagem.aviso(numeroLinha, "segmento vazio.");

            String nivelTexto = texto(linha.get(colunas.nivel));
            NivelCliente nivel = NivelCliente.deTexto(nivelTexto);
            if (nivel != null) cliente.setNivel(nivel);
            else contagem.aviso(numeroLinha, "nível \"" + nivelTexto + "\" não é A, B ou C.");

            if (colunas.faturamento != null) {
                BigDecimal faturamento = numero(linha.get(colunas.faturamento));
                if (faturamento != null) cliente.setFaturamentoAnual(faturamento);
            }

            if (colunas.consultor != null) {
                String nomeConsultor = texto(linha.get(colunas.consultor));
                Consultor consultor = consultores.get(nomeConsultor.toLowerCase(Locale.ROOT));
                if (consultor != null) cliente.setConsultor(consultor);
                else if (!nomeConsultor.isEmpty()) contagem.aviso(numeroLinha, "consultor \"" + nomeConsultor + "\" não está cadastrado; cliente salvo sem consultor.");
            }

            cliente = clienteRepository.save(cliente); // INSERT (novo) ou UPDATE (já existia)
            clientes.put(codigo, cliente);
            if (novo) contagem.clientesCriados++;
            else if (!contagem.atualizados.contains(codigo)) contagem.clientesAtualizados++;
            contagem.atualizados.add(codigo);

            if (colunas.servicos != null) {
                LocalDate dataInicio = data(colunas.data == null ? null : linha.get(colunas.data));
                for (String nomeServico : texto(linha.get(colunas.servicos)).split("[;,|/]")) {
                    nomeServico = limitar(nomeServico.trim(), 150);
                    if (nomeServico.isEmpty()) continue;
                    Servico servico = servicos.get(nomeServico.toLowerCase(Locale.ROOT));
                    if (servico == null) {
                        servico = new Servico();
                        servico.setNome(nomeServico);
                        servico = servicoRepository.save(servico);
                        servicos.put(nomeServico.toLowerCase(Locale.ROOT), servico);
                    }
                    if (contratosExistentes.add(cliente.getId() + ":" + servico.getId())) {
                        Contrato contrato = new Contrato();
                        contrato.setCliente(cliente);
                        contrato.setServico(servico);
                        contrato.setDataInicio(dataInicio);
                        contratoRepository.save(contrato);
                        contagem.contratosCriados++;
                    }
                }
            }
        }

        if (contagem.clientesCriados + contagem.clientesAtualizados == 0) {
            throw new ExcelInvalidoException("Nenhuma linha da planilha tem código de cliente preenchido.");
        }
        return contagem;
    }

    private void registrarTelemetria(Telemetria telemetria) {
        try {
            telemetria.setMensagem(limitar(telemetria.getMensagem() == null ? "" : telemetria.getMensagem(), 2000));
            telemetriaRepository.save(telemetria);
        } catch (RuntimeException e) {
            log.warn("Não foi possível registrar a telemetria: {}", e.getMessage());
        }
    }

    // ---------- Conversões de valores da planilha ----------

    private static String chave(String texto) {
        return Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]", "");
    }

    private static String texto(Object valor) {
        if (valor == null) return "";
        if (valor instanceof Number numero && numero.doubleValue() == Math.rint(numero.doubleValue())) {
            return String.valueOf(numero.longValue()); // 101.0 -> "101"
        }
        return String.valueOf(valor).trim().replaceAll("\\s+", " ");
    }

    private static String limitar(String texto, int maximo) {
        return texto.length() <= maximo ? texto : texto.substring(0, maximo);
    }

    // Aceita 1850000, "1.850.000,00", "R$ 1850000", "1850000.50". Faixas como "1M-5M" ficam sem valor.
    static BigDecimal numero(Object valor) {
        if (valor == null) return null;
        if (valor instanceof Number numero) return new BigDecimal(numero.toString());
        String texto = String.valueOf(valor).replace("R$", "").replace(" ", "").trim();
        if (texto.isEmpty()) return null;
        if (texto.contains(",")) {
            texto = texto.replace(".", "").replace(",", ".");
        } else if (texto.chars().filter(c -> c == '.').count() > 1) {
            texto = texto.replace(".", "");
        }
        try {
            BigDecimal resultado = new BigDecimal(texto);
            return resultado.signum() < 0 ? null : resultado;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // Aceita "2025-01-15", "15/01/2025" ou o número serial de data do Excel (ex.: 45672).
    static LocalDate data(Object valor) {
        if (valor == null) return null;
        if (valor instanceof Number numero) {
            long dias = numero.longValue();
            return dias > 0 && dias < 100000 ? LocalDate.of(1899, 12, 30).plusDays(dias) : null;
        }
        String texto = String.valueOf(valor).trim();
        if (texto.isEmpty()) return null;
        for (DateTimeFormatter formato : List.of(DateTimeFormatter.ISO_LOCAL_DATE, DateTimeFormatter.ofPattern("dd/MM/yyyy"))) {
            try {
                return LocalDate.parse(texto.length() > 10 ? texto.substring(0, 10) : texto, formato);
            } catch (DateTimeParseException ignorado) {
                // tenta o próximo formato
            }
        }
        return null;
    }

    // ---------- Classes de apoio ----------

    private record Colunas(String codigo, String nome, String segmento, String nivel,
                           String faturamento, String consultor, String servicos, String data) {
    }

    private static class Contagem {
        int clientesCriados;
        int clientesAtualizados;
        int contratosCriados;
        int linhasIgnoradas;
        final Set<String> atualizados = new HashSet<>();
        final List<String> avisos = new ArrayList<>();

        void ignorar(int linha, String motivo) {
            linhasIgnoradas++;
            aviso(linha, motivo);
        }

        void aviso(int linha, String mensagem) {
            if (avisos.size() < MAX_AVISOS) {
                avisos.add("Linha " + linha + ": " + mensagem);
            }
        }

        String resumo() {
            return clientesCriados + " cliente(s) novo(s), " + clientesAtualizados + " atualizado(s), "
                    + contratosCriados + " contrato(s) novo(s), " + linhasIgnoradas + " linha(s) ignorada(s).";
        }
    }
}
