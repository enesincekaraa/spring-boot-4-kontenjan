package com.enesincekara.kontenjan.atolye;

import java.util.Optional;
import org.springframework.data.repository.Repository;

public interface AtolyeRepository extends Repository<Atolye, Long> {
    Optional<Atolye> findById(Long id);
    boolean existsById(Long id);
}
