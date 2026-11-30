package com.example.Backend.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.List;

// Model = desenho da tabela "clientes". Cada atributo privado vira uma coluna.
@Entity
@Table(name = "clientes")
public class Cliente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) // o PostgreSQL gera o id (1, 2, 3...)
    private Long id;

    @Column(unique = true, length = 50) // código interno do cliente na CTI (ex.: CTI001); não pode repetir
    private String codigo;

    @Column(length = 150)
    private String nome;

    @Column(length = 100)
    private String segmento; // Indústria, Comércio, Serviços...

    @Enumerated(EnumType.STRING) // grava "A", "B" ou "C" no banco
    @Column(length = 1)
    private NivelCliente nivel;

    @Column(precision = 15, scale = 2)
    private BigDecimal faturamentoAnual;

    @ManyToOne // muitos clientes para 1 consultor
    @JoinColumn(name = "consultor_id")
    private Consultor consultor;

    @OneToMany(mappedBy = "cliente") // 1 cliente tem N contratos
    private List<Contrato> contratos;

    @OneToMany(mappedBy = "cliente") // 1 cliente tem N insights
    private List<Insight> insights;

    public Cliente() {
    }

    // Abstração: quem usa o Cliente só pergunta a faixa; a regra do cálculo fica escondida aqui dentro.
    public String calcularFaixaFaturamento() {
        if (faturamentoAnual == null) {
            return "Não informado";
        }
        if (faturamentoAnual.compareTo(new BigDecimal("360000")) <= 0) {
            return "Até R$ 360 mil";
        }
        if (faturamentoAnual.compareTo(new BigDecimal("4800000")) <= 0) {
            return "R$ 360 mil a R$ 4,8 milhões";
        }
        return "Acima de R$ 4,8 milhões";
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getSegmento() {
        return segmento;
    }

    public void setSegmento(String segmento) {
        this.segmento = segmento;
    }

    public NivelCliente getNivel() {
        return nivel;
    }

    public void setNivel(NivelCliente nivel) {
        this.nivel = nivel;
    }

    public BigDecimal getFaturamentoAnual() {
        return faturamentoAnual;
    }

    public void setFaturamentoAnual(BigDecimal faturamentoAnual) {
        this.faturamentoAnual = faturamentoAnual;
    }

    public Consultor getConsultor() {
        return consultor;
    }

    public void setConsultor(Consultor consultor) {
        this.consultor = consultor;
    }

    public List<Contrato> getContratos() {
        return contratos;
    }

    public void setContratos(List<Contrato> contratos) {
        this.contratos = contratos;
    }

    public List<Insight> getInsights() {
        return insights;
    }

    public void setInsights(List<Insight> insights) {
        this.insights = insights;
    }
}
