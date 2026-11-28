package br.com.sauf_api.vocacional;

import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Operações sobre as respostas que o usuário vai acumulando ao longo do teste. */
@Service
@Transactional(readOnly = true)
public class ProgressoTesteVocacionalService {

    private final RespostaTesteVocacionalRepository respostas;
    private final CatalogoPerguntasVocacional catalogo;
    private final Clock clock;

    public ProgressoTesteVocacionalService(
            RespostaTesteVocacionalRepository respostas,
            CatalogoPerguntasVocacional catalogo,
            Clock clock) {
        this.respostas = respostas;
        this.catalogo = catalogo;
        this.clock = clock;
    }

    public List<RespostaTesteVocacional> respostasDo(UUID usuarioId) {
        return respostas.findByIdUsuarioId(usuarioId);
    }

    @Transactional
    public RespostaTesteVocacional salvar(UUID usuarioId, String perguntaId, String alternativaId) {
        AreaVocacional area = catalogo.areaDaAlternativa(perguntaId, alternativaId);
        var instante = clock.instant();
        var identificador = new RespostaTesteVocacional.Id(usuarioId, perguntaId);
        Optional<RespostaTesteVocacional> existente = respostas.findById(identificador);
        if (existente.isPresent()) {
            RespostaTesteVocacional resposta = existente.get();
            resposta.substituir(alternativaId, area, instante);
            return resposta;
        }
        return respostas.save(new RespostaTesteVocacional(usuarioId, perguntaId, alternativaId, area, instante));
    }

    @Transactional
    public void apagarResposta(UUID usuarioId, String perguntaId) {
        catalogo.exigirPergunta(perguntaId);
        respostas.deleteById(new RespostaTesteVocacional.Id(usuarioId, perguntaId));
    }

    @Transactional
    public int apagarRespostas(UUID usuarioId) {
        return respostas.deleteByUsuarioId(usuarioId);
    }
}
