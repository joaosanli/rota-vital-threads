package br.com.rotavital.requisicoes.negocio.dominio;

import java.util.regex.Pattern;

/** Objeto de valor: identificador da requisicao no formato REQ-n. */
public record RequisicaoId(String valor) {

    private static final Pattern FORMATO = Pattern.compile("REQ-[1-9]\\d*");

    public RequisicaoId {
        if (valor == null || !FORMATO.matcher(valor).matches()) {
            throw new IllegalArgumentException("identificador de requisicao invalido: " + valor);
        }
    }

    public static RequisicaoId numero(long n) {
        return new RequisicaoId("REQ-" + n);
    }

    @Override
    public String toString() {
        return valor;
    }
}
