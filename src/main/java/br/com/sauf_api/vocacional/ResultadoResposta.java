package br.com.sauf_api.vocacional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

/** Igual ao ResultadoTeste do front: areaPrincipal, descricao, afinidades[], totalRespostas, concluidoEm. */
public record ResultadoResposta(
        AreaVocacional areaPrincipal,
        String descricao,
        List<AfinidadeArea> afinidades,
        int totalRespostas,
        OffsetDateTime concluidoEm) {

    public static ResultadoResposta de(ResultadoTesteVocacional resultado, String descricao) {
        List<AfinidadeArea> afinidades = List.of(
                new AfinidadeArea(AreaVocacional.TECNOLOGIA, resultado.getAfinidadeTecnologia()),
                new AfinidadeArea(AreaVocacional.SAUDE, resultado.getAfinidadeSaude()),
                new AfinidadeArea(AreaVocacional.EDUCACAO, resultado.getAfinidadeEducacao()));
        return new ResultadoResposta(
                resultado.getAreaPrincipal(),
                descricao,
                afinidades,
                resultado.getTotalRespostas(),
                resultado.getConcluidoEm().atOffset(ZoneOffset.UTC));
    }

    public record AfinidadeArea(AreaVocacional area, int percentual) {}
}
