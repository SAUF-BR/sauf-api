package br.com.sauf_api.vocacional;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/**
 * Resultado consolidado do teste vocacional: fica em uma linha por usuário, sobrescrita quando o
 * usuário refaz o teste. Afinidades são percentuais inteiros (0 a 100) por área.
 */
@Entity
@Table(name = "resultado_teste_vocacional")
public class ResultadoTesteVocacional {

    @Id
    @Column(name = "usuario_id", nullable = false)
    private UUID usuarioId;

    @Enumerated(EnumType.STRING)
    @Column(name = "area_principal", nullable = false, length = 20)
    private AreaVocacional areaPrincipal;

    @Column(name = "total_respostas", nullable = false)
    private int totalRespostas;

    @Column(name = "afinidade_tecnologia", nullable = false)
    private int afinidadeTecnologia;

    @Column(name = "afinidade_saude", nullable = false)
    private int afinidadeSaude;

    @Column(name = "afinidade_educacao", nullable = false)
    private int afinidadeEducacao;

    @Column(name = "concluido_em", nullable = false)
    private Instant concluidoEm;

    protected ResultadoTesteVocacional() {}

    public ResultadoTesteVocacional(UUID usuarioId, AreaVocacional areaPrincipal, int totalRespostas,
                                    int afinidadeTecnologia, int afinidadeSaude, int afinidadeEducacao,
                                    Instant concluidoEm) {
        this.usuarioId = usuarioId;
        this.areaPrincipal = areaPrincipal;
        this.totalRespostas = totalRespostas;
        this.afinidadeTecnologia = afinidadeTecnologia;
        this.afinidadeSaude = afinidadeSaude;
        this.afinidadeEducacao = afinidadeEducacao;
        this.concluidoEm = concluidoEm;
    }

    public int afinidadeDe(AreaVocacional area) {
        return switch (area) {
            case TECNOLOGIA -> afinidadeTecnologia;
            case SAUDE -> afinidadeSaude;
            case EDUCACAO -> afinidadeEducacao;
        };
    }

    public UUID getUsuarioId() {
        return usuarioId;
    }

    public AreaVocacional getAreaPrincipal() {
        return areaPrincipal;
    }

    public int getTotalRespostas() {
        return totalRespostas;
    }

    public int getAfinidadeTecnologia() {
        return afinidadeTecnologia;
    }

    public int getAfinidadeSaude() {
        return afinidadeSaude;
    }

    public int getAfinidadeEducacao() {
        return afinidadeEducacao;
    }

    public Instant getConcluidoEm() {
        return concluidoEm;
    }
}
