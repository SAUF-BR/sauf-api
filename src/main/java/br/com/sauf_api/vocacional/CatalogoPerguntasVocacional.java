package br.com.sauf_api.vocacional;

import br.com.sauf_api.comum.DadosInvalidosException;
import br.com.sauf_api.comum.RecursoNaoEncontradoException;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/**
 * Perguntas do teste vocacional carregadas de {@code vocacional/perguntas.json} na subida (D-?).
 * O banco só guarda respostas e resultado; a definição do questionário vai junto com o código.
 */
@Component
public class CatalogoPerguntasVocacional {

    private final List<Pergunta> perguntas;
    private final Map<AreaVocacional, String> descricoes;
    private final Map<String, Pergunta> porId;
    private final Map<String, Alternativa> alternativasPorId;

    public CatalogoPerguntasVocacional(JsonMapper json) {
        try (InputStream entrada = new ClassPathResource("vocacional/perguntas.json").getInputStream()) {
            ConteudoJson conteudo = json.readValue(entrada, ConteudoJson.class);
            String instrucao = conteudo.instrucao();
            this.perguntas = conteudo.perguntas().stream()
                    .map(p -> new Pergunta(
                            p.id(), p.numero(), p.categoria(), p.enunciado(), instrucao, p.alternativas()))
                    .toList();
            this.descricoes = conteudo.descricoes();
            this.porId = perguntas.stream().collect(Collectors.toMap(Pergunta::id, Function.identity()));
            this.alternativasPorId = perguntas.stream()
                    .flatMap(p -> p.alternativas().stream())
                    .collect(Collectors.toMap(Alternativa::id, Function.identity()));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public List<Pergunta> perguntas() {
        return perguntas;
    }

    public int totalPerguntas() {
        return perguntas.size();
    }

    public String descricao(AreaVocacional area) {
        return descricoes.get(area);
    }

    /** A área da alternativa escolhida; usada para cachear na resposta e no cálculo do resultado. */
    public AreaVocacional areaDaAlternativa(String perguntaId, String alternativaId) {
        exigirPergunta(perguntaId);
        Alternativa alternativa = alternativasPorId.get(alternativaId);
        if (alternativa == null || !alternativa.id().startsWith(perguntaId + "-")) {
            throw new DadosInvalidosException(
                    "alternativaId", "alternativa " + alternativaId + " não pertence à pergunta " + perguntaId);
        }
        return alternativa.area();
    }

    public void exigirPergunta(String perguntaId) {
        if (!porId.containsKey(perguntaId)) {
            throw new RecursoNaoEncontradoException("Pergunta do teste vocacional não encontrada: " + perguntaId);
        }
    }

    public record Pergunta(
            String id, int numero, String categoria, String enunciado, String instrucao,
            List<Alternativa> alternativas) {}

    public record Alternativa(String id, String letra, String texto, AreaVocacional area) {}

    /** Estrutura do arquivo JSON; o {@code instrucao} é o mesmo para todas as perguntas. */
    private record ConteudoJson(
            String instrucao, Map<AreaVocacional, String> descricoes, List<PerguntaJson> perguntas) {}

    private record PerguntaJson(
            String id, int numero, String categoria, String enunciado, List<Alternativa> alternativas) {}
}
