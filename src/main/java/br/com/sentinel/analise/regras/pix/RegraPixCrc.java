package br.com.sentinel.analise.regras.pix;

import br.com.sentinel.analise.Alerta;
import br.com.sentinel.analise.DadosEsperados;
import br.com.sentinel.analise.Nivel;
import br.com.sentinel.analise.Regra;
import br.com.sentinel.boleto.Pix;

import java.time.LocalDate;
import java.util.List;

/**
 * Confere o CRC (os 4 últimos caracteres do código). Ele é o "dígito verificador" do Pix:
 * protege o código inteiro, inclusive o nome de quem recebe, a chave e o valor.
 *
 * <p>Golpe que esta regra pega: alguém pega um Pix verdadeiro e troca a chave
 * (ou o nome) à mão. Se não recalcular o CRC, o código deixa de bater.</p>
 */
public class RegraPixCrc implements Regra<Pix> {

    @Override
    public List<Alerta> avaliar(Pix pix, DadosEsperados esperado, LocalDate hoje) {
        if (pix.crcInformado() == null) {
            return List.of(new Alerta(
                    Nivel.ALTO,
                    "Código Pix sem conferência (CRC)",
                    "Todo Pix termina com um código de conferência de 4 caracteres, e este não tem. "
                            + "O código pode ter sido cortado ou montado à mão. Não pague por ele."));
        }

        if (pix.crcConfere()) {
            return List.of();
        }

        return List.of(new Alerta(
                Nivel.ALTO,
                "Código Pix alterado",
                "O código de conferência diz " + pix.crcInformado() + ", mas a conta dá " + pix.crcCalculado()
                        + ". Algo no código (nome, chave ou valor) foi mudado depois de gerado. "
                        + "Copie de novo direto da fonte; se continuar, não pague."));
    }
}
