package br.com.sauf_api.vocacional;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Uma resposta do usuário a uma pergunta do teste vocacional (PK composta por usuario e pergunta). */
@Entity
@Table(name = "resposta_teste_vocacional")
public class RespostaTesteVocacional {

    @EmbeddedId
    private Id id;

    @Column(name = "alternativa_id", nullable = false, length = 30)
    private String alternativaId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AreaVocacional area;

    @Column(name = "atualizada_em", nullable = false)
    private Instant atualizadaEm;

    protected RespostaTesteVocacional() {}

    public RespostaTesteVocacional(UUID usuarioId, String perguntaId, String alternativaId,
                                   AreaVocacional area, Instant atualizadaEm) {
        this.id = new Id(usuarioId, perguntaId);
        this.alternativaId = alternativaId;
        this.area = area;
        this.atualizadaEm = atualizadaEm;
    }

    public void substituir(String alternativaId, AreaVocacional area, Instant atualizadaEm) {
        this.alternativaId = alternativaId;
        this.area = area;
        this.atualizadaEm = atualizadaEm;
    }

    public UUID getUsuarioId() {
        return id.usuarioId;
    }

    public String getPerguntaId() {
        return id.perguntaId;
    }

    public String getAlternativaId() {
        return alternativaId;
    }

    public AreaVocacional getArea() {
        return area;
    }

    public Instant getAtualizadaEm() {
        return atualizadaEm;
    }

    @Embeddable
    public static class Id implements Serializable {

        @Column(name = "usuario_id", nullable = false)
        private UUID usuarioId;

        @Column(name = "pergunta_id", nullable = false, length = 20)
        private String perguntaId;

        protected Id() {}

        public Id(UUID usuarioId, String perguntaId) {
            this.usuarioId = usuarioId;
            this.perguntaId = perguntaId;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof Id outra)) return false;
            return Objects.equals(usuarioId, outra.usuarioId) && Objects.equals(perguntaId, outra.perguntaId);
        }

        @Override
        public int hashCode() {
            return Objects.hash(usuarioId, perguntaId);
        }
    }
}
