package br.com.sentinel.analise;

import br.com.sentinel.boleto.LeitorDeDocumento;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static br.com.sentinel.Exemplos.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AnalisePixTest {

    private final AnalisadorDeRisco analisador = new AnalisadorDeRisco();

    private Resultado analisar(String codigo, DadosEsperados esperado) {
        return analisador.analisar(LeitorDeDocumento.ler(codigo, HOJE), esperado, HOJE);
    }

    private Resultado analisar(String codigo) {
        return analisar(codigo, DadosEsperados.nenhum());
    }

    private static DadosEsperados recebedor(String nome) {
        return new DadosEsperados(null, null, null, null, null, nome);
    }

    private boolean temAlerta(Resultado r, String trecho) {
        return r.alertas().stream().anyMatch(a -> a.titulo().contains(trecho));
    }

    @Test
    void pixValidoSemAlertas() {
        assertEquals(Classificacao.SEM_ALERTAS, analisar(PIX_VALIDO).classificacao());
    }

    @Test
    void pixComValorMudadoEAltoRisco() {
        Resultado r = analisar(PIX_ALTERADO);
        assertEquals(Classificacao.ALTO_RISCO, r.classificacao());
        assertTrue(temAlerta(r, "Código Pix alterado"));
    }

    @Test
    void pegaPixTrocadoPeloNome() {
        Resultado r = analisar(PIX_TROCADO, recebedor("Loja Exemplo"));
        assertEquals(Classificacao.ALTO_RISCO, r.classificacao());
        assertTrue(temAlerta(r, "Recebedor diferente do esperado"));
    }

    @Test
    void nomeCertoNaoAcusa() {
        assertEquals(Classificacao.SEM_ALERTAS, analisar(PIX_VALIDO, recebedor("loja exemplo")).classificacao());
        assertEquals(Classificacao.SEM_ALERTAS, analisar(PIX_VALIDO, recebedor("Lója Exemplo Ltda.")).classificacao());
    }

    @Test
    void comparacaoDeNomeTolerante() {
        // o Pix corta o nome em 25 letras
        assertTrue(br.com.sentinel.analise.regras.pix.RegraPixDadosEsperados
                .nomeBate("Comercial Andrade", "COMERC ANDRADE"));
        // só "Ltda" não identifica ninguém: não acusa
        assertTrue(br.com.sentinel.analise.regras.pix.RegraPixDadosEsperados.nomeBate("Ltda", "QUALQUER UM"));
        assertFalse(br.com.sentinel.analise.regras.pix.RegraPixDadosEsperados
                .nomeBate("Enel Distribuição", "MARCOS P SOUZA"));
    }

    @Test
    void valorDiferenteDoEsperado() {
        Resultado r = analisar(PIX_VALIDO, new DadosEsperados(new BigDecimal("199.90"), null, null));
        assertTrue(temAlerta(r, "Valor diferente do esperado"));
    }

    @Test
    void pixDinamicoEBaixoRisco() {
        Resultado r = analisar(PIX_DINAMICO);
        assertTrue(temAlerta(r, "Pix dinâmico"));
        assertTrue(temAlerta(r, "Sem valor no código"));
        assertEquals(Classificacao.BAIXO_RISCO, r.classificacao());
    }

    @Test
    void cpfComDigitoErrado() {
        Resultado r = analisar(PIX_CPF_INVALIDO);
        assertTrue(temAlerta(r, "Chave CPF inválida"));
        assertEquals(Classificacao.ALTO_RISCO, r.classificacao());
    }

    @Test
    void camposDeBoletoSaoIgnoradosNoPix() {
        Resultado r = analisar(PIX_VALIDO, new DadosEsperados(null, "341", HOJE));
        assertEquals(1, r.observacoes().size());
        assertTrue(r.observacoes().get(0).contains("banco, vencimento"));
    }

    @Test
    void recebedorNoBoletoViraObservacao() {
        Resultado r = analisar(VALIDO_LINHA, recebedor("Loja Exemplo"));
        assertEquals(Classificacao.SEM_ALERTAS, r.classificacao());
        assertTrue(r.observacoes().get(0).contains("não foi conferido"));
    }

    @Test
    void alertasDoBoletoApontamOCampo() {
        Resultado r = analisar(ADULTERADO_LINHA);
        assertTrue(r.alertas().stream().anyMatch(a -> Integer.valueOf(2).equals(a.trecho())));
        assertTrue(r.alertas().stream().anyMatch(a -> Integer.valueOf(4).equals(a.trecho())));
    }
}
