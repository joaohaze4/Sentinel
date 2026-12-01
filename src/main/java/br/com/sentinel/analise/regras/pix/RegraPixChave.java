package br.com.sentinel.analise.regras.pix;

import br.com.sentinel.analise.Alerta;
import br.com.sentinel.analise.DadosEsperados;
import br.com.sentinel.analise.Nivel;
import br.com.sentinel.analise.Regra;
import br.com.sentinel.boleto.Pix;
import br.com.sentinel.boleto.TipoChavePix;

import java.time.LocalDate;
import java.util.List;

/**
 * Confere a chave Pix: CPF e CNPJ têm dígitos verificadores, então um número inventado
 * costuma não bater. Chave em formato que não é de nenhum tipo também é suspeita.
 */
public class RegraPixChave implements Regra<Pix> {

    @Override
    public List<Alerta> avaliar(Pix pix, DadosEsperados esperado, LocalDate hoje) {
        if (pix.chave() == null) {
            return List.of(); // Pix dinâmico (ou sem destino, que outra regra já avisa)
        }

        TipoChavePix tipo = pix.tipoChave();

        if (tipo == TipoChavePix.CPF && !cpfValido(pix.chave())) {
            return List.of(new Alerta(
                    Nivel.ALTO,
                    "Chave CPF inválida",
                    "A chave tem formato de CPF, mas os dígitos verificadores não batem. "
                            + "Nenhum banco aceitaria cadastrar esse CPF como chave."));
        }

        if (tipo == TipoChavePix.CNPJ && !cnpjValido(pix.chave())) {
            return List.of(new Alerta(
                    Nivel.ALTO,
                    "Chave CNPJ inválida",
                    "A chave tem formato de CNPJ, mas os dígitos verificadores não batem. "
                            + "Nenhum banco aceitaria cadastrar esse CNPJ como chave."));
        }

        if (tipo == TipoChavePix.DESCONHECIDA) {
            return List.of(new Alerta(
                    Nivel.MEDIO,
                    "Chave Pix em formato estranho",
                    "A chave não parece CPF, CNPJ, telefone (+55...), e-mail nem chave aleatória. "
                            + "Confira no app do banco para quem o dinheiro vai."));
        }

        return List.of();
    }

    static boolean cpfValido(String cpf) {
        if (cpf.chars().distinct().count() == 1) {
            return false; // 111.111.111-11 e parecidos passam na conta, mas não existem
        }
        return digito(cpf, 9, 10) == cpf.charAt(9) - '0'
                && digito(cpf, 10, 11) == cpf.charAt(10) - '0';
    }

    /** Dígito do CPF: soma os {@code tamanho} primeiros números com pesos decrescentes a partir de {@code pesoInicial}. */
    private static int digito(String cpf, int tamanho, int pesoInicial) {
        int soma = 0;
        for (int i = 0; i < tamanho; i++) {
            soma += (cpf.charAt(i) - '0') * (pesoInicial - i);
        }
        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
    }

    static boolean cnpjValido(String cnpj) {
        if (cnpj.chars().distinct().count() == 1) {
            return false;
        }
        int[] pesos1 = {5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};
        int[] pesos2 = {6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};
        return digitoCnpj(cnpj, pesos1) == cnpj.charAt(12) - '0'
                && digitoCnpj(cnpj, pesos2) == cnpj.charAt(13) - '0';
    }

    private static int digitoCnpj(String cnpj, int[] pesos) {
        int soma = 0;
        for (int i = 0; i < pesos.length; i++) {
            soma += (cnpj.charAt(i) - '0') * pesos[i];
        }
        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
    }
}
