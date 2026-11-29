package br.com.sauf_api.curso;

import br.com.sauf_api.comum.EnumComValor;

/** Ordenações do catálogo de cursos (D-113). Empates sempre pelo nome. */
public enum OrdemCursos implements EnumComValor {
    /** Oferecidos em mais universidades primeiro, como os destaques da Home (D-111). */
    RELEVANCIA("relevancia"),
    NOME("nome"),
    NOME_DESC("nome-desc"),
    /** Maior média de nota de corte do Sisu primeiro; cursos sem nota vão por último. */
    NOTA_CORTE_DESC("nota-corte-desc"),
    /** Menor média de nota de corte do Sisu primeiro; cursos sem nota vão por último. */
    NOTA_CORTE_ASC("nota-corte-asc"),
    /** Menor duração mínima primeiro; cursos sem duração vão por último. */
    DURACAO("duracao");

    private final String valor;

    OrdemCursos(String valor) {
        this.valor = valor;
    }

    @Override
    public String valor() {
        return valor;
    }
}
