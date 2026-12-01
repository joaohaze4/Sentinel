package br.com.sentinel.boleto;

/** Que tipo de chave o Pix usa. Descoberto pelo formato do texto da chave. */
public enum TipoChavePix {
    CPF("CPF"),
    CNPJ("CNPJ"),
    TELEFONE("telefone"),
    EMAIL("e-mail"),
    ALEATORIA("chave aleatória"),
    DESCONHECIDA("formato desconhecido");

    private final String descricao;

    TipoChavePix(String descricao) {
        this.descricao = descricao;
    }

    public String descricao() {
        return descricao;
    }

    /** "+5563999990000" → TELEFONE, "a@b.com" → EMAIL, 11 dígitos → CPF, etc. */
    public static TipoChavePix de(String chave) {
        if (chave == null || chave.isBlank()) {
            return DESCONHECIDA;
        }
        if (chave.matches("\\+55\\d{10,11}")) {
            return TELEFONE;
        }
        if (chave.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            return EMAIL;
        }
        if (chave.matches("\\d{11}")) {
            return CPF;
        }
        if (chave.matches("\\d{14}")) {
            return CNPJ;
        }
        if (chave.matches("(?i)[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")) {
            return ALEATORIA;
        }
        return DESCONHECIDA;
    }
}
