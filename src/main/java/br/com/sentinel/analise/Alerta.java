package br.com.sentinel.analise;

/**
 * Um sinal suspeito encontrado no documento.
 *
 * @param nivel   gravidade
 * @param titulo  frase curta (ex.: "Dígito do campo 2 não confere")
 * @param detalhe explicação em linguagem simples e o que fazer
 * @param trecho  qual pedaço da linha digitável tem o problema, contando a partir de 1
 *                (no boleto: campos 1 a 5; na conta de consumo: blocos 1 a 4).
 *                {@code null} quando o alerta não aponta para um pedaço específico.
 *                A interface web usa isso para pintar o pedaço errado.
 */
public record Alerta(Nivel nivel, String titulo, String detalhe, Integer trecho) {

    /** Alerta que não aponta para nenhum pedaço da linha. */
    public Alerta(Nivel nivel, String titulo, String detalhe) {
        this(nivel, titulo, detalhe, null);
    }
}
