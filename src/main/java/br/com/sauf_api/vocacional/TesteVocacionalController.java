package br.com.sauf_api.vocacional;

import br.com.sauf_api.comum.UsuarioLogado;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/teste-vocacional")
public class TesteVocacionalController {

    private final CatalogoPerguntasVocacional catalogo;
    private final ProgressoTesteVocacionalService progresso;
    private final ResultadoTesteVocacionalService resultado;
    private final UsuarioLogado usuarioLogado;

    public TesteVocacionalController(
            CatalogoPerguntasVocacional catalogo,
            ProgressoTesteVocacionalService progresso,
            ResultadoTesteVocacionalService resultado,
            UsuarioLogado usuarioLogado) {
        this.catalogo = catalogo;
        this.progresso = progresso;
        this.resultado = resultado;
        this.usuarioLogado = usuarioLogado;
    }

    @GetMapping("/perguntas")
    public List<PerguntaResposta> perguntas() {
        return catalogo.perguntas().stream().map(PerguntaResposta::de).toList();
    }

    @GetMapping("/progresso")
    public ProgressoResposta progresso() {
        return ProgressoResposta.de(progresso.respostasDo(usuarioLogado.id()));
    }

    @PutMapping("/respostas/{perguntaId}")
    public ProgressoResposta salvarResposta(
            @PathVariable String perguntaId, @RequestBody SalvarRespostaRequest request) {
        UUID usuarioId = usuarioLogado.id();
        if (request.alternativaId() == null) {
            progresso.apagarResposta(usuarioId, perguntaId);
        } else {
            progresso.salvar(usuarioId, perguntaId, request.alternativaId());
        }
        return ProgressoResposta.de(progresso.respostasDo(usuarioId));
    }

    @DeleteMapping("/progresso")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void refazer() {
        UUID usuarioId = usuarioLogado.id();
        progresso.apagarRespostas(usuarioId);
        resultado.apagar(usuarioId);
    }

    @PostMapping("/resultado")
    public ResultadoResposta finalizar() {
        ResultadoTesteVocacional novo = resultado.finalizar(usuarioLogado.id());
        return ResultadoResposta.de(novo, resultado.descricao(novo.getAreaPrincipal()));
    }

    @GetMapping("/resultado")
    public ResponseEntity<ResultadoResposta> resultado() {
        return resultado.buscar(usuarioLogado.id())
                .map(r -> ResponseEntity.ok(ResultadoResposta.de(r, resultado.descricao(r.getAreaPrincipal()))))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
