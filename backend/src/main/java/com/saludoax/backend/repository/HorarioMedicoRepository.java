package com.saludoax.backend.repository;

import com.saludoax.backend.model.HorarioMedico;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HorarioMedicoRepository extends JpaRepository<HorarioMedico, Long> {

    List<HorarioMedico> findByMedicoIdAndDiaSemanaOrderByHoraInicioAsc(Long medicoId, String diaSemana);
}
