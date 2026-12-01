package br.com.sentinel.analise.regras.pix;

import br.com.sentinel.analise.Alerta;
import br.com.sentinel.analise.DadosEsperados;
import br.com.sentinel.analise.Nivel;
import br.com.sentinel.analise.Regra;
import br.com.sentinel.boleto.Pix;

import java.time.LocalDate;
import java.util.List;

/**
 * Pix dinâmico: o código só guarda um endereço; o nome e o valor finais vêm do servidor
 * do recebedor na hora do pagamento. Não é golpe por si só (lojas usam muito), mas o que
 * o Sentinel lê no código pode não ser exatamente o que o banco vai mostrar.
 */
public class RegraPixDinamico implements Regra<Pix> {

    @Override
    public List<Alerta> avaliar(Pix pix, DadosEsperados esperado, LocalDate hoje) {
        if (!pix.dinamico()) {
            return List.of();
        }

        return List.of(new Alerta(
                Nivel.BAIXO,
                "Pix dinâmico",
                "Os dados finais deste Pix vêm da internet na hora de pagar. "
                        + "Confira o nome e o valor que o app do banco mostrar antes de confirmar."));
    }
}
