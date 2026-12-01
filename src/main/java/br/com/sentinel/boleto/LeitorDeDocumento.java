package br.com.sentinel.boleto;

import java.time.LocalDate;

/**
 * Porta de entrada única: descobre se o texto é um Pix copia e cola, um boleto bancário
 * ou uma conta de consumo e chama o leitor certo.
 * Pix sempre começa com 000201; contas de consumo sempre começam com 8.
 */
public final class LeitorDeDocumento {

    private LeitorDeDocumento() {
    }

    public static Documento ler(String entrada, LocalDate hoje) {
        if (LeitorDePix.pareceSerPix(entrada)) {
            return LeitorDePix.ler(entrada);
        }

        String digitos = LeitorDeBoleto.limpar(entrada);

        if (digitos.startsWith("8")) {
            return LeitorDeContaDeConsumo.ler(digitos);
        }
        return LeitorDeBoleto.ler(digitos, hoje);
    }
}
