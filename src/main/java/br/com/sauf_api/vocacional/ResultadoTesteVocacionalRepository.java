package br.com.sauf_api.vocacional;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ResultadoTesteVocacionalRepository extends JpaRepository<ResultadoTesteVocacional, UUID> {

    Optional<ResultadoTesteVocacional> findByUsuarioId(UUID usuarioId);

    void deleteByUsuarioId(UUID usuarioId);
}
