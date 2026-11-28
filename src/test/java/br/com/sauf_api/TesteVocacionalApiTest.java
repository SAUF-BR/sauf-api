package br.com.sauf_api;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.sauf_api.auth.TokenService;
import br.com.sauf_api.usuario.Usuario;
import br.com.sauf_api.usuario.UsuarioRepository;
import br.com.sauf_api.vocacional.CatalogoPerguntasVocacional;
import br.com.sauf_api.vocacional.RespostaTesteVocacionalRepository;
import br.com.sauf_api.vocacional.ResultadoTesteVocacionalRepository;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class TesteVocacionalApiTest {

    static final String ROTA = "/api/v1/teste-vocacional";

    @Autowired WebApplicationContext contexto;
    @Autowired TokenService tokens;
    @Autowired CatalogoPerguntasVocacional catalogo;
    @Autowired RespostaTesteVocacionalRepository respostas;
    @Autowired ResultadoTesteVocacionalRepository resultados;
    @Autowired UsuarioRepository usuarios;

    MockMvc mvc;

    @BeforeEach
    void preparar() {
        mvc = Sessao.mvcLogado(contexto, tokens);
    }

    @Test
    void listaAs20PerguntasDoCatalogo() throws Exception {
        mvc.perform(get(ROTA + "/perguntas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(20)))
                .andExpect(jsonPath("$[0].id").value("p-01"))
                .andExpect(jsonPath("$[0].numero").value(1))
                .andExpect(jsonPath("$[0].alternativas", hasSize(4)))
                .andExpect(jsonPath("$[0].alternativas[0].letra").value("A"))
                .andExpect(jsonPath("$[0].alternativas[0].area").value("tecnologia"));
    }

    @Test
    void progressoVazioQuandoNaoRespondeuNada() throws Exception {
        mvc.perform(get(ROTA + "/progresso"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.respostas").isMap())
                .andExpect(jsonPath("$.respostas.p-01").doesNotExist())
                .andExpect(jsonPath("$.atualizadoEm").value(nullValue()));
    }

    @Test
    void salvarRespostaDevolveProgressoAtualizado() throws Exception {
        mvc.perform(put(ROTA + "/respostas/p-01")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"alternativaId\":\"p-01-b\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.respostas.p-01").value("p-01-b"));

        mvc.perform(get(ROTA + "/progresso"))
                .andExpect(jsonPath("$.respostas.p-01").value("p-01-b"));
    }

    @Test
    void salvarDuasVezesNaMesmaPerguntaSobrescreve() throws Exception {
        salvar("p-01", "p-01-a");
        salvar("p-01", "p-01-c");

        mvc.perform(get(ROTA + "/progresso"))
                .andExpect(jsonPath("$.respostas.p-01").value("p-01-c"));
    }

    @Test
    void salvarRespostaComAlternativaDeOutraPerguntaResponde400() throws Exception {
        mvc.perform(put(ROTA + "/respostas/p-01")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"alternativaId\":\"p-02-a\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void salvarRespostaDePerguntaInexistenteResponde404() throws Exception {
        mvc.perform(put(ROTA + "/respostas/p-99")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"alternativaId\":\"p-99-a\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void enviarAlternativaNullApagaARespostaExistente() throws Exception {
        salvar("p-01", "p-01-a");

        mvc.perform(put(ROTA + "/respostas/p-01")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"alternativaId\":null}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.respostas.p-01").doesNotExist());
    }

    @Test
    void finalizarSemResponderTudoResponde409() throws Exception {
        salvar("p-01", "p-01-a");

        mvc.perform(post(ROTA + "/resultado"))
                .andExpect(status().isConflict());
    }

    @Test
    void finalizarComTodasAsRespostasCriaOResultado() throws Exception {
        responderTudoNaArea("tecnologia");

        mvc.perform(post(ROTA + "/resultado"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.areaPrincipal").value("tecnologia"))
                .andExpect(jsonPath("$.totalRespostas").value(20))
                .andExpect(jsonPath("$.afinidades", hasSize(3)))
                .andExpect(jsonPath("$.descricao").isString());

        mvc.perform(get(ROTA + "/resultado"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.areaPrincipal").value("tecnologia"));
    }

    @Test
    void afinidadesSomamCem() throws Exception {
        responderTudoNaArea("tecnologia");
        mvc.perform(post(ROTA + "/resultado"));

        var resultado = resultados.findAll().get(0);
        assert resultado.getAfinidadeTecnologia()
                        + resultado.getAfinidadeSaude()
                        + resultado.getAfinidadeEducacao()
                == 100;
    }

    @Test
    void resultadoSemFinalizarResponde404() throws Exception {
        mvc.perform(get(ROTA + "/resultado"))
                .andExpect(status().isNotFound());
    }

    @Test
    void refazerApagaRespostasEResultado() throws Exception {
        responderTudoNaArea("tecnologia");
        mvc.perform(post(ROTA + "/resultado"));

        mvc.perform(delete(ROTA + "/progresso"))
                .andExpect(status().isNoContent());

        mvc.perform(get(ROTA + "/progresso"))
                .andExpect(jsonPath("$.respostas").isMap())
                .andExpect(jsonPath("$.atualizadoEm").value(nullValue()));
        mvc.perform(get(ROTA + "/resultado"))
                .andExpect(status().isNotFound());
    }

    @Test
    void respostasEResultadoSaoIsoladosPorUsuario() throws Exception {
        Usuario outro = usuarios.save(new Usuario("Outro", "outro@sauf.local", null));
        MockMvc mvcOutro = Sessao.mvcLogado(contexto, tokens, outro.getId());

        salvar("p-01", "p-01-a");

        mvcOutro.perform(get(ROTA + "/progresso"))
                .andExpect(jsonPath("$.respostas.p-01").doesNotExist());
    }

    @Test
    void semSessaoResponde401EmTodasAsRotas() throws Exception {
        MockMvc anonimo = MockMvcBuilders.webAppContextSetup(contexto).apply(springSecurity()).build();

        anonimo.perform(get(ROTA + "/perguntas")).andExpect(status().isUnauthorized());
        anonimo.perform(get(ROTA + "/progresso")).andExpect(status().isUnauthorized());
        anonimo.perform(get(ROTA + "/resultado")).andExpect(status().isUnauthorized());
        anonimo.perform(post(ROTA + "/resultado")).andExpect(status().isUnauthorized());
        anonimo.perform(delete(ROTA + "/progresso")).andExpect(status().isUnauthorized());
    }

    private void salvar(String perguntaId, String alternativaId) throws Exception {
        mvc.perform(put(ROTA + "/respostas/" + perguntaId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"alternativaId\":\"" + alternativaId + "\"}"))
                .andExpect(status().isOk());
    }

    /** Responde todas as perguntas escolhendo a primeira alternativa cuja área bate com a desejada. */
    private void responderTudoNaArea(String area) throws Exception {
        for (var pergunta : catalogo.perguntas()) {
            var alternativa = pergunta.alternativas().stream()
                    .filter(a -> a.area().valor().equals(area))
                    .findFirst()
                    .orElse(pergunta.alternativas().get(0));
            salvar(pergunta.id(), alternativa.id());
        }
    }
}
