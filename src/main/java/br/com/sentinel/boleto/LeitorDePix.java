package br.com.sentinel.boleto;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Transforma o texto "Pix copia e cola" num {@link Pix}.
 *
 * <p>Assim como no boleto, o leitor só recusa o que nem parece Pix (estrutura quebrada).
 * CRC errado NÃO é recusado aqui: é sinal de código adulterado, e quem explica isso
 * ao usuário são as regras de análise.</p>
 */
public final class LeitorDePix {

    /** Todo Pix começa com o campo 00 (formato) valendo "01". */
    private static final String INICIO = "000201";

    /** O Banco Central limita o código a 512 caracteres. */
    private static final int TAMANHO_MAXIMO = 512;

    static final String GUI_PIX = "br.gov.bcb.pix";

    private LeitorDePix() {
    }

    /** Um campo EMV: ID de 2 dígitos, valor e onde ele começa no texto. */
    private record Campo(String id, String valor, int inicio) {
    }

    /** {@code true} quando o texto tem cara de Pix (e não de boleto). */
    public static boolean pareceSerPix(String entrada) {
        return entrada != null && entrada.strip().startsWith(INICIO);
    }

    public static Pix ler(String entrada) {
        // quebras de linha aparecem quando o código é copiado de PDF ou e-mail
        String payload = entrada == null ? "" : entrada.replaceAll("[\\r\\n]", "").strip();

        if (!payload.startsWith(INICIO)) {
            throw new EntradaInvalidaException("Isso não parece um código Pix copia e cola (ele começa com 000201).");
        }
        if (payload.length() > TAMANHO_MAXIMO) {
            throw new EntradaInvalidaException("O código Pix tem " + payload.length()
                    + " caracteres, e o máximo permitido é " + TAMANHO_MAXIMO + ".");
        }

        List<Campo> campos = campos(payload);

        // a conta (chave ou URL) fica num dos campos 26 a 51; o do Pix tem o subcampo 00 = br.gov.bcb.pix
        List<Campo> conta = List.of();
        String gui = null;
        for (Campo campo : campos) {
            int id = Integer.parseInt(campo.id());
            if (id < 26 || id > 51) {
                continue;
            }
            List<Campo> sub = campos(campo.valor());
            String guiDoCampo = valor(sub, "00");
            if (gui == null || GUI_PIX.equalsIgnoreCase(guiDoCampo)) {
                gui = guiDoCampo;
                conta = sub;
            }
            if (GUI_PIX.equalsIgnoreCase(guiDoCampo)) {
                break;
            }
        }

        String adicional = valor(campos, "62");
        String txid = adicional == null ? null : valor(campos(adicional), "05");

        // CRC: calculado sobre todo o texto até o "6304" (inclusive)
        Campo crc = campos.stream().filter(c -> c.id().equals("63")).findFirst().orElse(null);
        String crcCalculado = crc == null
                ? crc16(payload + "6304")
                : crc16(payload.substring(0, crc.inicio() + 4));

        return new Pix(
                payload,
                valor(campos, "00"),
                gui,
                vazioParaNulo(valor(conta, "01")),
                vazioParaNulo(valor(conta, "25")),
                valor(campos, "53"),
                lerValor(valor(campos, "54")),
                valor(campos, "58"),
                valor(campos, "59"),
                valor(campos, "60"),
                txid,
                crc == null ? null : crc.valor(),
                crcCalculado);
    }

    /** Separa o texto em campos "ID (2) + tamanho (2) + valor". */
    private static List<Campo> campos(String texto) {
        List<Campo> campos = new ArrayList<>();
        int i = 0;

        while (i < texto.length()) {
            if (i + 4 > texto.length()) {
                throw estruturaQuebrada();
            }
            String id = texto.substring(i, i + 2);
            String tamanho = texto.substring(i + 2, i + 4);

            if (!id.matches("\\d\\d") || !tamanho.matches("\\d\\d")) {
                throw estruturaQuebrada();
            }

            int fim = i + 4 + Integer.parseInt(tamanho);
            if (fim > texto.length()) {
                throw estruturaQuebrada();
            }

            campos.add(new Campo(id, texto.substring(i + 4, fim), i));
            i = fim;
        }
        return campos;
    }

    private static EntradaInvalidaException estruturaQuebrada() {
        return new EntradaInvalidaException("O código Pix está incompleto ou foi cortado no meio. "
                + "Copie de novo o código inteiro.");
    }

    private static String valor(List<Campo> campos, String id) {
        return campos.stream().filter(c -> c.id().equals(id)).map(Campo::valor).findFirst().orElse(null);
    }

    private static String vazioParaNulo(String texto) {
        return texto == null || texto.isBlank() ? null : texto;
    }

    private static BigDecimal lerValor(String texto) {
        if (texto == null) {
            return BigDecimal.ZERO;
        }
        if (!texto.matches("\\d{1,10}(\\.\\d{1,2})?")) {
            throw new EntradaInvalidaException("O valor dentro do código Pix está num formato inválido.");
        }
        return new BigDecimal(texto).setScale(2);
    }

    /**
     * CRC16-CCITT (polinômio 0x1021, começa em 0xFFFF): é o "dígito verificador" do Pix.
     * Se alguém muda uma letra do código (o nome, o valor ou a chave), o CRC deixa de bater.
     */
    static String crc16(String texto) {
        int crc = 0xFFFF;

        for (byte b : texto.getBytes(StandardCharsets.UTF_8)) {
            crc ^= (b & 0xFF) << 8;
            for (int bit = 0; bit < 8; bit++) {
                crc = (crc & 0x8000) != 0 ? (crc << 1) ^ 0x1021 : crc << 1;
                crc &= 0xFFFF;
            }
        }
        return String.format("%04X", crc);
    }
}
