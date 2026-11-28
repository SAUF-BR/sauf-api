package br.com.sauf_api.vocacional;

import java.util.List;

/** Mesmo formato do types.ts do front (features/testeVocacional). */
public record PerguntaResposta(
        String id,
        int numero,
        String categoria,
        String enunciado,
        String instrucao,
        List<AlternativaResposta> alternativas) {

    public static PerguntaResposta de(CatalogoPerguntasVocacional.Pergunta p) {
        return new PerguntaResposta(
                p.id(), p.numero(), p.categoria(), p.enunciado(), p.instrucao(),
                p.alternativas().stream().map(AlternativaResposta::de).toList());
    }

    public record AlternativaResposta(String id, String letra, String texto, AreaVocacional area) {

        static AlternativaResposta de(CatalogoPerguntasVocacional.Alternativa a) {
            return new AlternativaResposta(a.id(), a.letra(), a.texto(), a.area());
        }
    }
}
