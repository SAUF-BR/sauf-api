package br.com.sauf_api.vocacional;

import io.swagger.v3.oas.annotations.media.Schema;

public record SalvarRespostaRequest(
        @Schema(description = "ID da alternativa escolhida; null apaga a resposta anterior (pular pergunta)")
        String alternativaId) {}
