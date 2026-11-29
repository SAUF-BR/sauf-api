package br.com.sauf_api.curso;

import br.com.sauf_api.comum.Pagina;
import br.com.sauf_api.comum.RecursoNaoEncontradoException;
import br.com.sauf_api.imagem.ImagensCatalogo;
import br.com.sauf_api.instituicao.InstituicaoRepository;
import br.com.sauf_api.oferta.EstatisticasOfertas;
import br.com.sauf_api.oferta.FiltroOfertas;
import br.com.sauf_api.oferta.OfertaCursoRepository;
import br.com.sauf_api.oferta.OfertaEspecificacoes;
import br.com.sauf_api.oferta.OfertaResposta;
import br.com.sauf_api.sisu.NotasSisu;
import java.math.BigDecimal;
import java.text.Collator;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CursoService {

    private static final EstatisticasOfertas.PorCurso SEM_OFERTAS =
            new EstatisticasOfertas.PorCurso(0, Set.of(), Set.of(), null, null);

    private final CursoRepository cursos;
    private final OfertaCursoRepository ofertas;
    private final EstatisticasOfertas estatisticas;
    private final NotasSisu sisu;
    private final ImagensCatalogo imagens;
    private final InstituicaoRepository instituicoes;

    public CursoService(
            CursoRepository cursos,
            OfertaCursoRepository ofertas,
            EstatisticasOfertas estatisticas,
            NotasSisu sisu,
            ImagensCatalogo imagens,
            InstituicaoRepository instituicoes) {
        this.cursos = cursos;
        this.ofertas = ofertas;
        this.estatisticas = estatisticas;
        this.sisu = sisu;
        this.imagens = imagens;
        this.instituicoes = instituicoes;
    }

    /**
     * Catálogo com filtros e ordenação (D-113). Ordem por nome (ou um `sort` explícito, mantido
     * por compatibilidade) pagina no banco. Relevância, nota de corte e duração dependem de números
     * calculados das ofertas: os candidatos do filtro (o catálogo tem poucas centenas de cursos)
     * são calculados em lote, sem N+1, ordenados e paginados aqui.
     */
    public Pagina<CursoResumo> listar(FiltroCursos filtro, OrdemCursos ordem, Pageable pageable) {
        UUID universidade = filtro.ofertas().instituicaoId();
        if (universidade != null && instituicoes.findByIdAndAtivaTrue(universidade).isEmpty()) {
            throw new RecursoNaoEncontradoException("Universidade", universidade);
        }
        var imagensAreas = imagens.urlsAreas();
        boolean ordemNoBanco = pageable.getSort().isSorted() || ordem == OrdemCursos.NOME || ordem == OrdemCursos.NOME_DESC;

        if (filtro.notaCorteMax() == null && ordemNoBanco) {
            Sort sort = pageable.getSort().isSorted()
                    ? pageable.getSort()
                    : Sort.by(ordem == OrdemCursos.NOME_DESC ? Sort.Direction.DESC : Sort.Direction.ASC, "nome");
            var pagina = cursos.findAll(
                    filtro.especificacao(), PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort));
            var ids = pagina.map(Curso::getId).getContent();
            var numeros = estatisticas.porCurso(ids, filtro.ofertas());
            var medias = sisu.media(estatisticas.codigosEmecPorCurso(ids, filtro.ofertas()));
            return Pagina.de(pagina, c -> CursoResumo.de(
                    c, numeros.getOrDefault(c.getId(), SEM_OFERTAS), medias.get(c.getId()), imagemDaArea(c, imagensAreas)));
        }

        // Busca todos os cursos que atendem aos demais filtros.
        List<Curso> candidatos = cursos.findAll(filtro.especificacao(), pageable.getSort());

        // Calcula as médias SISU e os números das ofertas dos candidatos, em lote.
        List<UUID> idsCandidatos = candidatos.stream().map(Curso::getId).toList();
        Map<UUID, NotasSisu.Media> medias =
                sisu.media(estatisticas.codigosEmecPorCurso(idsCandidatos, filtro.ofertas()));
        Map<UUID, EstatisticasOfertas.PorCurso> numerosCandidatos =
                estatisticas.porCurso(idsCandidatos, filtro.ofertas());

        // Mantém apenas cursos com média SISU dentro do limite (quando o filtro foi pedido).
        List<Curso> filtrados = candidatos.stream()
                .filter(c -> {
                    if (filtro.notaCorteMax() == null) return true;
                    NotasSisu.Media media = medias.get(c.getId());
                    return media != null && media.nota().compareTo(filtro.notaCorteMax()) <= 0;
                })
                .sorted(pageable.getSort().isSorted()
                        ? (a, b) -> 0
                        : comparador(ordem, numerosCandidatos, medias))
                .toList();

        // Aplica a paginação somente depois de filtrar.
        int inicio = (int) Math.min(pageable.getOffset(), filtrados.size());
        int fim = Math.min(inicio + pageable.getPageSize(), filtrados.size());
        List<Curso> conteudo = filtrados.subList(inicio, fim);
        var pagina = new PageImpl<>(conteudo, pageable, filtrados.size());

        return Pagina.de(pagina, c -> CursoResumo.de(
                c, numerosCandidatos.getOrDefault(c.getId(), SEM_OFERTAS), medias.get(c.getId()),
                imagemDaArea(c, imagensAreas)));
    }

    private static Comparator<Curso> comparador(
            OrdemCursos ordem, Map<UUID, EstatisticasOfertas.PorCurso> numeros, Map<UUID, NotasSisu.Media> medias) {
        Collator collator = Collator.getInstance(Locale.of("pt", "BR"));
        collator.setStrength(Collator.PRIMARY);
        Comparator<Curso> porNome = Comparator.comparing(Curso::getNome, collator);
        Comparator<Curso> principal = switch (ordem) {
            case RELEVANCIA -> Comparator.comparingLong(
                    (Curso c) -> numeros.getOrDefault(c.getId(), SEM_OFERTAS).totalUniversidades()).reversed();
            case NOME -> porNome;
            case NOME_DESC -> porNome.reversed();
            case NOTA_CORTE_DESC -> Comparator.comparing(
                    (Curso c) -> nota(medias, c), Comparator.nullsLast(Comparator.reverseOrder()));
            case NOTA_CORTE_ASC -> Comparator.comparing(
                    (Curso c) -> nota(medias, c), Comparator.nullsLast(Comparator.naturalOrder()));
            case DURACAO -> Comparator.comparing(
                    (Curso c) -> numeros.getOrDefault(c.getId(), SEM_OFERTAS).duracaoSemestresMin(),
                    Comparator.nullsLast(Comparator.naturalOrder()));
        };
        return principal.thenComparing(porNome);
    }

    private static BigDecimal nota(Map<UUID, NotasSisu.Media> medias, Curso c) {
        NotasSisu.Media media = medias.get(c.getId());
        return media == null ? null : media.nota();
    }

    /** Cursos em destaque na Home: os oferecidos em mais universidades (D-111). */
    public List<CursoResumo> destaques(int limite) {
        List<UUID> ids = ofertas.cursosEmMaisUniversidades(PageRequest.of(0, limite));
        Map<UUID, Curso> porId = cursos.findAllById(ids).stream()
                .collect(Collectors.toMap(Curso::getId, Function.identity()));
        var filtro = FiltroOfertas.vazio();
        var numeros = estatisticas.porCurso(ids, filtro);
        var medias = sisu.media(estatisticas.codigosEmecPorCurso(ids, filtro));
        var imagensAreas = imagens.urlsAreas();
        return ids.stream()
                .map(porId::get)
                .map(c -> CursoResumo.de(
                        c, numeros.getOrDefault(c.getId(), SEM_OFERTAS), medias.get(c.getId()), imagemDaArea(c, imagensAreas)))
                .toList();
    }

    public CursoResumo detalhar(UUID id, FiltroOfertas filtro) {
        Curso curso = buscar(id);
        var numeros = estatisticas.porCurso(Set.of(id), filtro).getOrDefault(id, SEM_OFERTAS);
        var media = sisu.media(estatisticas.codigosEmecPorCurso(Set.of(id), filtro)).get(id);
        return CursoResumo.de(curso, numeros, media, imagemDaArea(curso, imagens.urlsAreas()));
    }

    public Pagina<OfertaResposta> ofertas(UUID id, FiltroOfertas filtro, Pageable pageable) {
        buscar(id);

        var pagina = ofertas.findAll(
                OfertaEspecificacoes.doCurso(id, filtro),
                pageable
        );

        return OfertaResposta.pagina(pagina, sisu);
    }

    private static String imagemDaArea(Curso curso, Map<UUID, String> imagensAreas) {
        return curso.getArea() == null ? null : imagensAreas.get(curso.getArea().getId());
    }

    private Curso buscar(UUID id) {
        return cursos.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Curso", id));
    }
}
