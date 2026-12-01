package br.com.sentinel.boleto;

import java.math.BigDecimal;

/**
 * Um código Pix "copia e cola" (o mesmo texto que vira o QR Code).
 *
 * <p>Diferente do boleto, o Pix traz o <b>nome de quem recebe</b> dentro do código.
 * É isso que deixa o Sentinel mostrar "esse dinheiro vai para FULANO" antes do pagamento.</p>
 *
 * <p>O código segue o padrão EMV (o mesmo dos cartões): uma sequência de campos
 * "ID + tamanho + valor". Ex.: {@code 5913LOJA EXEMPLO} = campo 59 (nome), 13 letras, "LOJA EXEMPLO".</p>
 *
 * @param payload      o código inteiro, como foi colado
 * @param formato      campo 00 (sempre "01" no Pix)
 * @param gui          identificador do arranjo; no Pix é "br.gov.bcb.pix"
 * @param chave        chave Pix de quem recebe ({@code null} no Pix dinâmico)
 * @param urlDinamica  endereço do Pix dinâmico ({@code null} no Pix estático)
 * @param moeda        campo 53 (986 = real)
 * @param valor        campo 54 ({@code ZERO} quando o código não define valor)
 * @param pais         campo 58 ("BR")
 * @param nome         campo 59: nome de quem recebe (até 25 letras)
 * @param cidade       campo 60: cidade de quem recebe
 * @param txid         identificador da cobrança, se houver
 * @param crcInformado os 4 caracteres de conferência no fim do código ({@code null} se faltar)
 * @param crcCalculado o CRC que o Sentinel calculou
 */
public record Pix(
        String payload,
        String formato,
        String gui,
        String chave,
        String urlDinamica,
        String moeda,
        BigDecimal valor,
        String pais,
        String nome,
        String cidade,
        String txid,
        String crcInformado,
        String crcCalculado) implements Documento {

    @Override
    public Origem origem() {
        return Origem.PIX_COPIA_E_COLA;
    }

    /** O Pix não tem código de barras: o "código" é o próprio texto copia e cola. */
    @Override
    public String codigoDeBarras() {
        return payload;
    }

    @Override
    public String linhaDigitavel() {
        return payload;
    }

    /** Pix dinâmico: nome e valor finais vêm do servidor do recebedor na hora de pagar. */
    public boolean dinamico() {
        return urlDinamica != null;
    }

    public boolean crcConfere() {
        return crcInformado != null && crcInformado.equalsIgnoreCase(crcCalculado);
    }

    public TipoChavePix tipoChave() {
        return TipoChavePix.de(chave);
    }
}
