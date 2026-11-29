
package br.com.sauf_api;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.sauf_api.area.Area;
import br.com.sauf_api.area.AreaRepository;
import br.com.sauf_api.curso.Curso;
import br.com.sauf_api.curso.CursoRepository;
import br.com.sauf_api.instituicao.Instituicao;
import br.com.sauf_api.instituicao.InstituicaoRepository;
import br.com.sauf_api.instituicao.TipoInstituicao;
import br.com.sauf_api.oferta.Grau;
import br.com.sauf_api.oferta.Modalidade;
import br.com.sauf_api.oferta.OfertaCurso;
import br.com.sauf_api.oferta.OfertaCursoRepository;
import br.com.sauf_api.oferta.Opcao;
import br.com.sauf_api.sisu.NotaCorteSisu;
import br.com.sauf_api.sisu.NotaCorteSisuRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Transactional
class CatalogoApiTest {

    @Autowired MockMvc mvc;
    @Autowired AreaRepository areas;
    @Autowired InstituicaoRepository instituicoes;
    @Autowired CursoRepository cursos;
    @Autowired OfertaCursoRepository ofertas;
    @Autowired NotaCorteSisuRepository notasSisu;

    Instituicao uem;
    Instituicao uel;
    Curso biomedicina;
    Curso engenhariaSoftware;

    @BeforeEach
    void dados() {
        Area saude = area("09");
        Area computacao = area("06");

        uem = instituicao(57, "Universidade Estadual de Maringá", "UEM", "Maringá");
        uel = instituicao(9, "Universidade Estadual de Londrina", "UEL", "Londrina");

        biomedicina = cursos.save(new Curso("Biomedicina", saude));
        engenhariaSoftware = cursos.save(new Curso("Engenharia de Software", computacao));

        oferta(biomedicina, uem, "uem:biomedicina:maringa:integral", Modalidade.PRESENCIAL, 8, 1001, "712.40");
        oferta(biomedicina, uel, "uel:biomedicina:londrina:integral", Modalidade.PRESENCIAL, 10, 1002, "698.10");
        oferta(engenhariaSoftware, uem, "uem:engenharia-de-software:maringa:noturno", Modalidade.PRESENCIAL, 10, 1003, null);
        oferta(engenhariaSoftware, uel, "uel:engenharia-de-software:londrina:ead", Modalidade.EAD, 8, 1004, null);
    }

    @Test
    void listaAreasDoCensoComTotalDeCursos() throws Exception {
        mvc.perform(get("/api/v1/areas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(11)))
                .andExpect(jsonPath("$[?(@.codigoCine == '09')].totalCursos").value(1))
                .andExpect(jsonPath("$[?(@.codigoCine == '01')].totalCursos").value(0));
    }

    @Test
    void listaCatalogoComNumerosAgregados() throws Exception {
        mvc.perform(get("/api/v1/cursos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].nome").value("Biomedicina"))
                .andExpect(jsonPath("$.content[0].area.nome").value("Saúde e bem-estar"))
                .andExpect(jsonPath("$.content[0].totalUniversidades").value(2))
                .andExpect(jsonPath("$.content[0].modalidades", containsInAnyOrder("presencial")))
                .andExpect(jsonPath("$.content[0].graus", containsInAnyOrder("bacharelado")))
                .andExpect(jsonPath("$.content[0].duracaoSemestresMin").value(8))
                .andExpect(jsonPath("$.content[0].duracaoSemestresMax").value(10))
                .andExpect(jsonPath("$.content[0].notaCorteSisuMedia").value(705.25))
                .andExpect(jsonPath("$.content[0].notaCorteSisuAno").value(2025))
                .andExpect(jsonPath("$.content[1].notaCorteSisuMedia").doesNotExist())
                .andExpect(jsonPath("$.content[1].modalidades", containsInAnyOrder("presencial", "ead")));
    }

    @Test
    void filtrosDoCatalogoValemParaAsOfertas() throws Exception {
        mvc.perform(get("/api/v1/cursos").param("modalidade", "ead"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].nome").value("Engenharia de Software"))
                .andExpect(jsonPath("$.content[0].totalUniversidades").value(1));

        mvc.perform(get("/api/v1/cursos").param("cidade", "Maringá"))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].totalUniversidades").value(1));

        mvc.perform(get("/api/v1/cursos").param("grau", "bacharelado"))
                .andExpect(jsonPath("$.totalElements").value(2));
        mvc.perform(get("/api/v1/cursos").param("grau", "licenciatura"))
                .andExpect(jsonPath("$.totalElements").value(0));

        mvc.perform(get("/api/v1/cursos").param("area", engenhariaSoftware.getArea().getId().toString()))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void filtraDuracaoMaximaECombinaComArea() throws Exception {
        mvc.perform(get("/api/v1/cursos")
                        .param("duracaoSemestres", "8")
                        .param("area", engenhariaSoftware.getArea().getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].nome").value("Engenharia de Software"))
                .andExpect(jsonPath("$.content[0].totalUniversidades").value(1))
                .andExpect(jsonPath("$.content[0].duracaoSemestresMin").value(8))
                .andExpect(jsonPath("$.content[0].duracaoSemestresMax").value(8));
    }

    @Test
    void filtraCursosPelaNotaMaximaDoSisu() throws Exception {
        // Média de Biomedicina: 705,25.
        mvc.perform(get("/api/v1/cursos")
                        .param("notaCorteMax", "710"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].nome").value("Biomedicina"));

        // Biomedicina não deve aparecer, pois sua média é maior que 700.
        // Engenharia de Software também não possui nota SISU.
        mvc.perform(get("/api/v1/cursos")
                        .param("notaCorteMax", "700"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void combinaFiltroSisuComAreaEDuracao() throws Exception {
        mvc.perform(get("/api/v1/cursos")
                        .param("area", biomedicina.getArea().getId().toString())
                        .param("duracaoSemestres", "8")
                        .param("notaCorteMax", "710"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.content", hasSize(0)));
    }

    @Test
    void listaOfertasDoCursoComLinkDoSite() throws Exception {
        mvc.perform(get("/api/v1/cursos/{id}/ofertas", engenhariaSoftware.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].universidade.sigla").exists())
                .andExpect(jsonPath("$.content[0].urlOrigem").value(org.hamcrest.Matchers.startsWith("https://")))
                .andExpect(jsonPath("$.content[0].opcoes[0].grau").value("bacharelado"))
                .andExpect(jsonPath("$.content[0].codigosEmec").doesNotExist());
    }

    @Test
    void listaUniversidadesComTotalDeCursosEModalidades() throws Exception {
        mvc.perform(get("/api/v1/universidades").param("busca", "londrina"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].sigla").value("UEL"))
                .andExpect(jsonPath("$.content[0].tipo").value("publica"))
                .andExpect(jsonPath("$.content[0].totalCursos").value(2))
                .andExpect(jsonPath("$.content[0].modalidades", containsInAnyOrder("presencial", "ead")));

        mvc.perform(get("/api/v1/universidades").param("modalidade", "ead"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void detalhaUniversidadeComCursosPorArea() throws Exception {
        mvc.perform(get("/api/v1/universidades/{id}", uem.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigoEmec").value(57))
                .andExpect(jsonPath("$.cursosPorArea", hasSize(2)));
    }

    @Test
    void recursoInexistenteDevolveErroNoFormatoCombinado() throws Exception {
        mvc.perform(get("/api/v1/cursos/{id}", UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").exists())
                .andExpect(jsonPath("$.fields").isMap());
    }

    @Test
    void filtroDeNotaDeCorteExisteNoSwagger() throws Exception {
        mvc.perform(get("/api/v1/docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/cursos'].get.parameters[*].name",
                        org.hamcrest.Matchers.hasItem("notaCorteMax")))
                .andExpect(jsonPath("$.paths['/api/v1/cursos'].get.parameters[*].name",
                        org.hamcrest.Matchers.hasItem("duracaoSemestres")));
    }

    @Test
    void parametroInvalidoDevolve400ComOCampo() throws Exception {
        mvc.perform(get("/api/v1/cursos").param("modalidade", "hibrido"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.modalidade").exists());

        mvc.perform(get("/api/v1/cursos").param("sort", "inexistente"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.sort").exists());
    }

    @Test
    void ordenaOCatalogoComEmpatePeloNomeENulosPorUltimo() throws Exception {
        Instituicao utfpr = instituicao(588, "Universidade Tecnológica Federal do Paraná", "UTFPR", "Curitiba");
        Curso agronomia = cursos.save(new Curso("Agronomia", area("08")));
        oferta(agronomia, uem, "uem:agronomia:maringa:integral", Modalidade.PRESENCIAL, 10, 1005, null);
        oferta(agronomia, uel, "uel:agronomia:londrina:integral", Modalidade.PRESENCIAL, 10, 1006, null);
        oferta(agronomia, utfpr, "utfpr:agronomia:curitiba:integral", Modalidade.PRESENCIAL, 10, 1007, null);
        Curso zootecnia = cursos.save(new Curso("Zootecnia", area("08")));
        oferta(zootecnia, uem, "uem:zootecnia:maringa:integral", Modalidade.PRESENCIAL, 10, 1008, "650.00");

        // Padrão: relevância (mais universidades primeiro), empate pelo nome
        ordem(null, "Agronomia", "Biomedicina", "Engenharia de Software", "Zootecnia");
        ordem("relevancia", "Agronomia", "Biomedicina", "Engenharia de Software", "Zootecnia");
        ordem("nome", "Agronomia", "Biomedicina", "Engenharia de Software", "Zootecnia");
        ordem("nome-desc", "Zootecnia", "Engenharia de Software", "Biomedicina", "Agronomia");
        // Sem nota de corte vão por último, pelo nome
        ordem("nota-corte-desc", "Biomedicina", "Zootecnia", "Agronomia", "Engenharia de Software");
        ordem("nota-corte-asc", "Zootecnia", "Biomedicina", "Agronomia", "Engenharia de Software");
        // Pela duração mínima (8 antes de 10), empate pelo nome
        ordem("duracao", "Biomedicina", "Engenharia de Software", "Agronomia", "Zootecnia");

        // A ordenação vale para todas as páginas, não só para a página atual
        mvc.perform(get("/api/v1/cursos").param("ordem", "relevancia").param("size", "2").param("page", "1"))
                .andExpect(jsonPath("$.totalElements").value(4))
                .andExpect(jsonPath("$.content[0].nome").value("Engenharia de Software"))
                .andExpect(jsonPath("$.content[0].totalUniversidades").value(2))
                .andExpect(jsonPath("$.content[1].nome").value("Zootecnia"));
    }

    @Test
    void ordenacaoCombinaComOsFiltros() throws Exception {
        Curso agronomia = cursos.save(new Curso("Agronomia", area("08")));
        oferta(agronomia, uem, "uem:agronomia:maringa:integral", Modalidade.PRESENCIAL, 10, 1005, null);
        Curso zootecnia = cursos.save(new Curso("Zootecnia", area("08")));
        oferta(zootecnia, uem, "uem:zootecnia:maringa:integral", Modalidade.PRESENCIAL, 10, 1008, "650.00");

        mvc.perform(get("/api/v1/cursos").param("area", zootecnia.getArea().getId().toString())
                        .param("ordem", "nota-corte-desc"))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].nome").value("Zootecnia"))
                .andExpect(jsonPath("$.content[1].nome").value("Agronomia"));

        mvc.perform(get("/api/v1/cursos").param("notaCorteMax", "710").param("ordem", "nota-corte-asc"))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].nome").value("Zootecnia"))
                .andExpect(jsonPath("$.content[1].nome").value("Biomedicina"));

        // Filtro das ofertas muda a relevância: em Maringá todos têm 1 universidade, então vale o nome
        mvc.perform(get("/api/v1/cursos").param("cidade", "Maringá").param("ordem", "relevancia"))
                .andExpect(jsonPath("$.content[0].nome").value("Agronomia"))
                .andExpect(jsonPath("$.content[0].totalUniversidades").value(1));

        mvc.perform(get("/api/v1/cursos").param("busca", "o").param("ordem", "nome-desc"))
                .andExpect(jsonPath("$.content[0].nome").value("Zootecnia"));
    }

    @Test
    void ordemInvalidaDevolve400EApareceNoSwagger() throws Exception {
        mvc.perform(get("/api/v1/cursos").param("ordem", "aleatoria"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.ordem").exists());

        mvc.perform(get("/api/v1/docs"))
                .andExpect(jsonPath("$.paths['/api/v1/cursos'].get.parameters[*].name",
                        org.hamcrest.Matchers.hasItem("ordem")));
    }

    @Test
    void filtraPorUniversidadeComOsNumerosDela() throws Exception {
        Curso agronomia = cursos.save(new Curso("Agronomia", area("08")));
        oferta(agronomia, uel, "uel:agronomia:londrina:integral", Modalidade.PRESENCIAL, 10, 1005, "640.00");
        Curso medicina = cursos.save(new Curso("Medicina", area("09")));
        oferta(medicina, uem, "uem:medicina:maringa:integral", Modalidade.PRESENCIAL, 12, 1006, "780.00");
        // Oferta desativada (sumiu do site) não entra no filtro
        ofertas.findAll().stream()
                .filter(o -> o.getCurso().getId().equals(medicina.getId()))
                .forEach(o -> {
                    o.setAtiva(false);
                    ofertas.save(o);
                });

        mvc.perform(get("/api/v1/cursos").param("universidade", uem.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].nome").value("Biomedicina"))
                .andExpect(jsonPath("$.content[0].totalUniversidades").value(1))
                .andExpect(jsonPath("$.content[0].duracaoSemestresMax").value(8))
                .andExpect(jsonPath("$.content[0].notaCorteSisuMedia").value(712.40))
                .andExpect(jsonPath("$.content[1].nome").value("Engenharia de Software"));

        // O total bate com o "Ver os X cursos" do detalhe da universidade
        mvc.perform(get("/api/v1/universidades/{id}", uem.getId()))
                .andExpect(jsonPath("$.totalCursos").value(2));

        mvc.perform(get("/api/v1/cursos").param("universidade", uel.getId().toString())
                        .param("ordem", "nota-corte-asc"))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.content[0].nome").value("Agronomia"))
                .andExpect(jsonPath("$.content[1].nome").value("Biomedicina"))
                .andExpect(jsonPath("$.content[1].notaCorteSisuMedia").value(698.10));

        mvc.perform(get("/api/v1/cursos").param("universidade", uel.getId().toString())
                        .param("modalidade", "ead"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].nome").value("Engenharia de Software"));

        mvc.perform(get("/api/v1/cursos").param("universidade", uem.getId().toString())
                        .param("busca", "bio").param("ordem", "nome").param("size", "1"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].nome").value("Biomedicina"));
    }

    @Test
    void universidadeInvalidaOuInexistenteNoFiltro() throws Exception {
        mvc.perform(get("/api/v1/cursos").param("universidade", "uem"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.universidade").exists());

        mvc.perform(get("/api/v1/cursos").param("universidade", UUID.randomUUID().toString()))
                .andExpect(status().isNotFound());

        mvc.perform(get("/api/v1/docs"))
                .andExpect(jsonPath("$.paths['/api/v1/cursos'].get.parameters[*].name",
                        org.hamcrest.Matchers.hasItem("universidade")));
    }

    private void ordem(String ordem, String... nomes) throws Exception {
        var requisicao = get("/api/v1/cursos");
        if (ordem != null) requisicao.param("ordem", ordem);
        var resultado = mvc.perform(requisicao).andExpect(status().isOk());
        for (int i = 0; i < nomes.length; i++) {
            resultado.andExpect(jsonPath("$.content[" + i + "].nome").value(nomes[i]));
        }
    }

    @Test
    void destaquesSaoOsCursosEmMaisUniversidades() throws Exception {
        Instituicao utfpr = instituicao(588, "Universidade Tecnológica Federal do Paraná", "UTFPR", "Curitiba");
        Curso agronomia = cursos.save(new Curso("Agronomia", area("08")));
        oferta(agronomia, uem, "uem:agronomia:maringa:integral", Modalidade.PRESENCIAL, 10, 1005, null);
        oferta(agronomia, uel, "uel:agronomia:londrina:integral", Modalidade.PRESENCIAL, 10, 1006, null);
        oferta(agronomia, utfpr, "utfpr:agronomia:curitiba:integral", Modalidade.PRESENCIAL, 10, 1007, null);
        // Oferta desativada não conta: Zootecnia fica de fora mesmo estando em 3 universidades
        Curso zootecnia = cursos.save(new Curso("Zootecnia", area("08")));
        for (Instituicao i : List.of(uem, uel, utfpr)) {
            String chave = i.getSigla().toLowerCase() + ":zootecnia";
            oferta(zootecnia, i, chave, Modalidade.PRESENCIAL, 10, 1100 + i.getCodigoEmec(), null);
            OfertaCurso desativada = ofertas.findByInstituicaoIdAndChave(i.getId(), chave).orElseThrow();
            desativada.setAtiva(false);
            ofertas.save(desativada);
        }

        mvc.perform(get("/api/v1/cursos/destaques"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].nome").value("Agronomia"))
                .andExpect(jsonPath("$[0].totalUniversidades").value(3))
                // Empate em 2 universidades: pelo nome
                .andExpect(jsonPath("$[1].nome").value("Biomedicina"))
                .andExpect(jsonPath("$[1].notaCorteSisuMedia").value(705.25))
                .andExpect(jsonPath("$[2].nome").value("Engenharia de Software"));

        mvc.perform(get("/api/v1/cursos/destaques").param("limite", "1"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].nome").value("Agronomia"));

        mvc.perform(get("/api/v1/cursos/destaques").param("limite", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.limite").exists());
        mvc.perform(get("/api/v1/cursos/destaques").param("limite", "13"))
                .andExpect(status().isBadRequest());
    }

    private Area area(String codigoCine) {
        return areas.findAll().stream()
                .filter(a -> a.getCodigoCine().equals(codigoCine))
                .findFirst()
                .orElseThrow();
    }

    private Instituicao instituicao(int codigoEmec, String nome, String sigla, String cidade) {
        Instituicao i = new Instituicao(codigoEmec, nome, TipoInstituicao.PUBLICA, "PR", cidade);
        i.setSigla(sigla);
        return instituicoes.save(i);
    }

    private void oferta(
            Curso curso,
            Instituicao instituicao,
            String chave,
            Modalidade modalidade,
            int semestres,
            int codigoEmec,
            String notaCorte) {
        OfertaCurso o = new OfertaCurso(curso, instituicao, chave, curso.getNome());
        o.setOpcoes(java.util.List.of(new Opcao(Grau.BACHARELADO, "Integral")));
        o.setModalidade(modalidade);
        o.setDuracaoSemestres(semestres);
        o.setUf(instituicao.getUf());
        o.setCidade(instituicao.getCidade());
        o.setUrlOrigem("https://exemplo.br/" + chave.replace(':', '/'));
        o.setCodigosEmec(java.util.List.of(codigoEmec));
        ofertas.save(o);
        if (notaCorte != null) {
            NotaCorteSisu nota = new NotaCorteSisu(instituicao, codigoEmec, "Integral", 2025);
            nota.atualizar(10, 100, new BigDecimal(notaCorte));
            notasSisu.save(nota);
        }
    }
}
