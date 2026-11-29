
package br.com.sauf_api.curso;

import br.com.sauf_api.comum.DadosInvalidosException;
import br.com.sauf_api.comum.Pagina;
import br.com.sauf_api.oferta.FiltroOfertas;
import br.com.sauf_api.oferta.Grau;
import br.com.sauf_api.oferta.Modalidade;
import br.com.sauf_api.oferta.OfertaResposta;
import io.swagger.v3.oas.annotations.Parameter;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/cursos")
public class CursoController {

    private final CursoService service;

    static final int MAXIMO_DESTAQUES = 12;

    public CursoController(CursoService service) {
        this.service = service;
    }

    @GetMapping
    public Pagina<CursoResumo> listar(
            @RequestParam(required = false) String busca,
            @RequestParam(required = false) UUID area,
            @RequestParam(required = false) Modalidade modalidade,
            @RequestParam(required = false) Grau grau,
            @RequestParam(required = false) Integer duracaoSemestres,
            @RequestParam(required = false) BigDecimal notaCorteMax,
            @RequestParam(required = false) String uf,
            @RequestParam(required = false) String cidade,
            @Parameter(description = "Id da universidade: só cursos com oferta ativa nela; "
                    + "os números do card passam a ser os dessa universidade (D-115)")
                    @RequestParam(required = false) UUID universidade,
            @Parameter(description = "relevancia (padrão: em mais universidades primeiro, D-111), nome, nome-desc, "
                    + "nota-corte-desc, nota-corte-asc (sem nota por último) ou duracao (menor primeiro); "
                    + "empates pelo nome (D-113)")
                    @RequestParam(defaultValue = "relevancia") OrdemCursos ordem,
            @PageableDefault(size = 12) Pageable pageable) {

        var ofertas = new FiltroOfertas(modalidade, grau, duracaoSemestres, uf, cidade, universidade);

        return service.listar(
                new FiltroCursos(busca, area, ofertas, notaCorteMax),
                ordem,
                pageable
        );
    }

    /** Cursos em destaque da Home: os oferecidos em mais universidades, empate pelo nome (D-111). */
    @GetMapping("/destaques")
    public List<CursoResumo> destaques(@RequestParam(defaultValue = "3") int limite) {
        if (limite < 1 || limite > MAXIMO_DESTAQUES) {
            throw new DadosInvalidosException("limite", "Use um limite entre 1 e " + MAXIMO_DESTAQUES);
        }
        return service.destaques(limite);
    }

    @GetMapping("/{id}")
    public CursoResumo detalhar(
            @PathVariable UUID id,
            @RequestParam(required = false) String uf,
            @RequestParam(required = false) String cidade) {

        return service.detalhar(id, new FiltroOfertas(null, null, null, uf, cidade));
    }

    @GetMapping("/{id}/ofertas")
    public Pagina<OfertaResposta> ofertas(
            @PathVariable UUID id,
            @RequestParam(required = false) Modalidade modalidade,
            @RequestParam(required = false) Grau grau,
            @RequestParam(required = false) String uf,
            @RequestParam(required = false) String cidade,
            @PageableDefault(size = 20, sort = "nomeNoSite", direction = Sort.Direction.ASC) Pageable pageable) {

        return service.ofertas(id, new FiltroOfertas(modalidade, grau, null, uf, cidade), pageable);
    }
}
