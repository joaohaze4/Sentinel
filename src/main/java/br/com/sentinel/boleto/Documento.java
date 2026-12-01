package br.com.sentinel.boleto;

import java.math.BigDecimal;

/**
 * Algo que pode ser pago: um {@link Boleto} bancário, uma
 * {@link ContaDeConsumo} (luz, água, telefone, impostos...) ou um {@link Pix} copia e cola.
 *
 * <p>{@code sealed} ("selada"): só essas três classes podem implementar esta interface.
 * Assim o compilador sabe que não existe outro tipo escondido.</p>
 */
public sealed interface Documento permits Boleto, ContaDeConsumo, Pix {

    Origem origem();

    String codigoDeBarras();

    String linhaDigitavel();

    BigDecimal valor();

    /** {@code true} quando o código não define valor. */
    default boolean semValor() {
        return valor().signum() == 0;
    }
}
