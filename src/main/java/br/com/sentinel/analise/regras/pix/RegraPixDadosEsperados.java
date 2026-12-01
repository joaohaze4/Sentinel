package br.com.sentinel.analise.regras.pix;

import br.com.sentinel.analise.Alerta;
import br.com.sentinel.analise.DadosEsperados;
import br.com.sentinel.analise.Nivel;
import br.com.sentinel.analise.Regra;
import br.com.sentinel.boleto.Pix;
import br.com.sentinel.relatorio.Formatador;

import java.text.Normalizer;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Compara o Pix com o que o usuário esperava: valor e, principalmente, QUEM recebe.
 *
 * <p>Este é o ponto forte do Pix em relação ao boleto: o nome do recebedor vem dentro
 * do código. Golpe comum: "a loja" manda um Pix que na verdade vai para uma pessoa física.</p>
 */
public class RegraPixDadosEsperados implements Regra<Pix> {

    /** Palavras que não ajudam a identificar ninguém ("LTDA", "DE", "SA"...). */
    private static final Set<String> IGNORAR = Set.of(
            "LTDA", "SA", "S", "A", "ME", "MEI", "EPP", "EIRELI", "CIA", "E",
            "DE", "DA", "DO", "DAS", "DOS", "COM", "BR");

    @Override
    public List<Alerta> avaliar(Pix pix, DadosEsperados esperado, LocalDate hoje) {
        List<Alerta> alertas = new ArrayList<>();

        if (esperado.valor() != null && !pix.semValor() && esperado.valor().compareTo(pix.valor()) != 0) {
            alertas.add(new Alerta(
                    Nivel.ALTO,
                    "Valor diferente do esperado",
                    "Você esperava pagar " + Formatador.moeda(esperado.valor())
                            + ", mas o Pix cobra " + Formatador.moeda(pix.valor()) + "."));
        }

        if (esperado.beneficiario() != null && pix.nome() != null
                && !nomeBate(esperado.beneficiario(), pix.nome())) {
            alertas.add(new Alerta(
                    Nivel.ALTO,
                    "Recebedor diferente do esperado",
                    "Você ia pagar para \"" + esperado.beneficiario() + "\", mas este Pix vai para \""
                            + pix.nome() + "\". É o golpe do Pix trocado: o dinheiro iria para outra pessoa."));
        }

        return alertas;
    }

    /**
     * {@code true} quando pelo menos uma palavra importante do nome esperado aparece no nome do Pix.
     *
     * <p>A comparação é tolerante de propósito: o Pix corta o nome em 25 letras e muita empresa
     * usa abreviação. Por isso também vale quando uma palavra é o começo da outra
     * ("COMERC" no Pix bate com "Comercial" esperado). Sem acento e sem diferença de maiúscula.</p>
     */
    public static boolean nomeBate(String esperado, String recebido) {
        List<String> importantes = palavras(esperado).stream()
                .filter(p -> p.length() >= 2 && !IGNORAR.contains(p))
                .toList();

        if (importantes.isEmpty()) {
            return true; // não dá para comparar ("Ltda", por exemplo): não acusa à toa
        }

        List<String> doPix = palavras(recebido);

        for (String e : importantes) {
            for (String r : doPix) {
                boolean igual = r.equals(e);
                boolean cortado = r.length() >= 3 && e.startsWith(r);   // Pix cortou o nome
                boolean abreviado = e.length() >= 3 && r.startsWith(e); // usuário abreviou
                if (igual || cortado || abreviado) {
                    return true;
                }
            }
        }
        return false;
    }

    /** "Água & Cia." → [AGUA, CIA] */
    private static List<String> palavras(String texto) {
        String limpo = Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toUpperCase(Locale.ROOT)
                .replaceAll("[^A-Z0-9]+", " ")
                .strip();
        return limpo.isEmpty() ? List.of() : Arrays.asList(limpo.split(" "));
    }
}
