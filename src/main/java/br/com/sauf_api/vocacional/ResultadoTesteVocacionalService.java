package br.com.sauf_api.vocacional;

import br.com.sauf_api.comum.AcaoNaoPermitidaException;
import java.time.Clock;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Finaliza o teste calculando a afinidade por área. A afinidade é o percentual de respostas
 * que caíram em cada área (arredondado para inteiro). O maior valor vira a {@code areaPrincipal};
 * empate é desempatado pela ordem do enum (Tecnologia > Saúde > Educação).
 */
@Service
@Transactional(readOnly = true)
public class ResultadoTesteVocacionalService {

    private final RespostaTesteVocacionalRepository respostas;
    private final ResultadoTesteVocacionalRepository resultados;
    private final CatalogoPerguntasVocacional catalogo;
    private final Clock clock;

    public ResultadoTesteVocacionalService(
            RespostaTesteVocacionalRepository respostas,
            ResultadoTesteVocacionalRepository resultados,
            CatalogoPerguntasVocacional catalogo,
            Clock clock) {
        this.respostas = respostas;
        this.resultados = resultados;
        this.catalogo = catalogo;
        this.clock = clock;
    }

    public Optional<ResultadoTesteVocacional> buscar(UUID usuarioId) {
        return resultados.findByUsuarioId(usuarioId);
    }

    @Transactional
    public ResultadoTesteVocacional finalizar(UUID usuarioId) {
        List<RespostaTesteVocacional> doUsuario = respostas.findByIdUsuarioId(usuarioId);
        if (doUsuario.size() < catalogo.totalPerguntas()) {
            throw new AcaoNaoPermitidaException(
                    "Responda todas as " + catalogo.totalPerguntas() + " perguntas antes de finalizar");
        }

        Map<AreaVocacional, Integer> contagem = new EnumMap<>(AreaVocacional.class);
        for (AreaVocacional area : AreaVocacional.values()) {
            contagem.put(area, 0);
        }
        for (RespostaTesteVocacional r : doUsuario) {
            contagem.merge(r.getArea(), 1, Integer::sum);
        }

        int total = doUsuario.size();
        int tecnologia = percentual(contagem.get(AreaVocacional.TECNOLOGIA), total);
        int saude = percentual(contagem.get(AreaVocacional.SAUDE), total);
        int educacao = 100 - tecnologia - saude;
        AreaVocacional principal = contagem.entrySet().stream()
                .max(Comparator.comparingInt(Map.Entry<AreaVocacional, Integer>::getValue)
                        .thenComparing(e -> -e.getKey().ordinal()))
                .map(Map.Entry::getKey)
                .orElseThrow();

        resultados.deleteByUsuarioId(usuarioId);
        ResultadoTesteVocacional novo = new ResultadoTesteVocacional(
                usuarioId, principal, total, tecnologia, saude, educacao, clock.instant());
        return resultados.save(novo);
    }

    @Transactional
    public void apagar(UUID usuarioId) {
        resultados.deleteByUsuarioId(usuarioId);
    }

    public String descricao(AreaVocacional area) {
        return catalogo.descricao(area);
    }

    private static int percentual(int quantidade, int total) {
        return (int) Math.round((quantidade * 100.0) / total);
    }
}
