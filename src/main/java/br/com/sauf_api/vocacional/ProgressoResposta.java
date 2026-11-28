package br.com.sauf_api.vocacional;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** {@code respostas} = perguntaId → alternativaId; {@code atualizadoEm} é o último save. */
public record ProgressoResposta(Map<String, String> respostas, OffsetDateTime atualizadoEm) {

    public static ProgressoResposta de(List<RespostaTesteVocacional> respostas) {
        if (respostas.isEmpty()) {
            return new ProgressoResposta(Map.of(), null);
        }
        Map<String, String> mapa = respostas.stream()
                .collect(Collectors.toMap(RespostaTesteVocacional::getPerguntaId, RespostaTesteVocacional::getAlternativaId));
        Instant maisRecente = respostas.stream()
                .map(RespostaTesteVocacional::getAtualizadaEm)
                .max(Instant::compareTo)
                .orElseThrow();
        return new ProgressoResposta(mapa, maisRecente.atOffset(ZoneOffset.UTC));
    }
}
