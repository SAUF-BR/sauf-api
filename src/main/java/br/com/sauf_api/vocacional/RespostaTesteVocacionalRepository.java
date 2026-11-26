package br.com.sauf_api.vocacional;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RespostaTesteVocacionalRepository
        extends JpaRepository<RespostaTesteVocacional, RespostaTesteVocacional.Id> {

    List<RespostaTesteVocacional> findByIdUsuarioId(UUID usuarioId);

    @Modifying
    @Query("DELETE FROM RespostaTesteVocacional r WHERE r.id.usuarioId = :usuarioId")
    int deleteByUsuarioId(@Param("usuarioId") UUID usuarioId);
}
