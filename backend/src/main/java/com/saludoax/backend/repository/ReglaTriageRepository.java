package com.saludoax.backend.repository;

import com.saludoax.backend.model.ReglaTriage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface ReglaTriageRepository extends JpaRepository<ReglaTriage, Long> {

    Optional<ReglaTriage> findFirstByActivaTrueOrderByIdDesc();

    @Modifying
    @Query("UPDATE ReglaTriage r SET r.activa = false WHERE r.activa = true")
    int desactivarTodas();
}
