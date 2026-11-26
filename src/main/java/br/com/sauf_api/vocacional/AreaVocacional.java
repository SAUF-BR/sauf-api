package br.com.sauf_api.vocacional;

import br.com.sauf_api.comum.EnumComValor;

/** Áreas do teste vocacional (MVP: 3 áreas, D-111 vai expandir conforme o produto crescer). */
public enum AreaVocacional implements EnumComValor {
    TECNOLOGIA("tecnologia"),
    SAUDE("saude"),
    EDUCACAO("educacao");

    private final String valor;

    AreaVocacional(String valor) {
        this.valor = valor;
    }

    @Override
    public String valor() {
        return valor;
    }
}
