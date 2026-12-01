package br.com.sentinel.boleto;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static br.com.sentinel.Exemplos.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LeitorDePixTest {

    @Test
    void crcDoExemploOficialDoBancoCentral() {
        assertEquals("29B1", LeitorDePix.crc16("123456789")); // valor de referência do CRC16-CCITT
        Pix pix = LeitorDePix.ler(PIX_MANUAL_BCB);
        assertEquals("1D3D", pix.crcCalculado());
        assertTrue(pix.crcConfere());
        assertEquals("Fulano de Tal", pix.nome());
        assertEquals("BRASILIA", pix.cidade());
        assertEquals(TipoChavePix.ALEATORIA, pix.tipoChave());
        assertTrue(pix.semValor());
    }

    @Test
    void leTodosOsCampos() {
        Pix pix = LeitorDePix.ler(PIX_VALIDO);

        assertEquals("br.gov.bcb.pix", pix.gui());
        assertEquals("7d9f0335-8dcc-4054-9bf9-0c8b5a8e5b21", pix.chave());
        assertEquals("LOJA EXEMPLO LTDA", pix.nome());
        assertEquals("PALMAS", pix.cidade());
        assertEquals(new BigDecimal("250.00"), pix.valor());
        assertEquals("986", pix.moeda());
        assertEquals("BR", pix.pais());
        assertEquals("PEDIDO123", pix.txid());
        assertFalse(pix.dinamico());
        assertTrue(pix.crcConfere());
        assertEquals(Origem.PIX_COPIA_E_COLA, pix.origem());
    }

    @Test
    void valorMudadoAMaoQuebraOCrc() {
        Pix pix = LeitorDePix.ler(PIX_ALTERADO);
        assertEquals(new BigDecimal("950.00"), pix.valor());
        assertFalse(pix.crcConfere());
    }

    @Test
    void pixDinamicoTemUrlESemChave() {
        Pix pix = LeitorDePix.ler(PIX_DINAMICO);
        assertTrue(pix.dinamico());
        assertNull(pix.chave());
        assertEquals("pix.example.com/qr/v2/cobv/9d36b84f", pix.urlDinamica());
        assertTrue(pix.crcConfere());
    }

    @Test
    void aceitaQuebraDeLinhaEEspacosNasPontas() {
        String comQuebra = "  " + PIX_VALIDO.substring(0, 60) + "\r\n" + PIX_VALIDO.substring(60) + " \n";
        assertTrue(LeitorDePix.ler(comQuebra).crcConfere());
    }

    @Test
    void codigoCortadoERecusado() {
        EntradaInvalidaException e = assertThrows(EntradaInvalidaException.class,
                () -> LeitorDePix.ler(PIX_VALIDO.substring(0, 80)));
        assertTrue(e.getMessage().contains("incompleto"));
    }

    @Test
    void leitorDeDocumentoReconhecePix() {
        assertInstanceOf(Pix.class, LeitorDeDocumento.ler(PIX_VALIDO, HOJE));
        assertInstanceOf(Boleto.class, LeitorDeDocumento.ler(VALIDO_LINHA, HOJE));
    }

    @Test
    void tiposDeChave() {
        assertEquals(TipoChavePix.TELEFONE, TipoChavePix.de("+5563999990000"));
        assertEquals(TipoChavePix.EMAIL, TipoChavePix.de("pagamentos@example.com"));
        assertEquals(TipoChavePix.CPF, TipoChavePix.de("12345678909"));
        assertEquals(TipoChavePix.CNPJ, TipoChavePix.de("11222333000181"));
        assertEquals(TipoChavePix.ALEATORIA, TipoChavePix.de("7d9f0335-8dcc-4054-9bf9-0c8b5a8e5b21"));
        assertEquals(TipoChavePix.DESCONHECIDA, TipoChavePix.de("abc"));
    }
}
