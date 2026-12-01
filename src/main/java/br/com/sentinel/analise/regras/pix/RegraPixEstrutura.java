package br.com.sentinel.analise.regras.pix;

import br.com.sentinel.analise.Alerta;
import br.com.sentinel.analise.DadosEsperados;
import br.com.sentinel.analise.Nivel;
import br.com.sentinel.analise.Regra;
import br.com.sentinel.boleto.Pix;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Confere os campos obrigatórios do Pix: arranjo do Banco Central, moeda real,
 * país e se existe um destino (chave ou endereço do Pix dinâmico).
 */
public class RegraPixEstrutura implements Regra<Pix> {

    private static final String GUI_PIX = "br.gov.bcb.pix";

    @Override
    public List<Alerta> avaliar(Pix pix, DadosEsperados esperado, LocalDate hoje) {
        List<Alerta> alertas = new ArrayList<>();

        if (!GUI_PIX.equalsIgnoreCase(pix.gui())) {
            alertas.add(new Alerta(
                    Nivel.ALTO,
                    "Não é um Pix do Banco Central",
                    "Todo Pix traz a marca \"br.gov.bcb.pix\", e este código não traz. "
                            + "Pode ser outro tipo de pagamento disfarçado de Pix."));
        } else if (pix.chave() == null && pix.urlDinamica() == null) {
            alertas.add(new Alerta(
                    Nivel.ALTO,
                    "Pix sem destino",
                    "O código não tem chave Pix nem endereço de cobrança. Não dá para saber para onde o dinheiro vai."));
        }

        if (!"986".equals(pix.moeda())) {
            alertas.add(new Alerta(
                    Nivel.ALTO,
                    "Moeda diferente de real",
                    "Pix é sempre em real (código 986), mas este código diz "
                            + (pix.moeda() == null ? "nenhuma moeda" : pix.moeda()) + "."));
        }

        if (pix.pais() != null && !"BR".equalsIgnoreCase(pix.pais())) {
            alertas.add(new Alerta(
                    Nivel.MEDIO,
                    "País diferente do Brasil",
                    "O código diz que o recebedor está em \"" + pix.pais() + "\". Pix é um sistema brasileiro."));
        }

        if (pix.nome() == null || pix.nome().isBlank()) {
            alertas.add(new Alerta(
                    Nivel.ALTO,
                    "Pix sem nome do recebedor",
                    "Todo Pix precisa dizer o nome de quem recebe, e este não diz."));
        }

        return alertas;
    }
}
