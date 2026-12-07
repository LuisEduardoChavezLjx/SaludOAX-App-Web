package com.saludoax.backend.service;

import com.saludoax.backend.dto.CitaDTO;
import com.saludoax.backend.dto.FranjaDisponibleDTO;
import com.saludoax.backend.exception.ConflictoException;
import com.saludoax.backend.model.Cita;
import com.saludoax.backend.model.EstadoCita;
import com.saludoax.backend.model.HorarioMedico;
import com.saludoax.backend.model.Medico;
import com.saludoax.backend.model.Paciente;
import com.saludoax.backend.repository.CitaRepository;
import com.saludoax.backend.repository.EstimacionRepository;
import com.saludoax.backend.repository.HorarioMedicoRepository;
import com.saludoax.backend.repository.MedicoRepository;
import com.saludoax.backend.repository.PacienteRepository;
import com.saludoax.backend.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CitaServiceTest {

    private static final Set<String> ADMIN = Set.of(CitaService.ROL_ADMIN);
    private static final Set<String> MEDICO = Set.of(CitaService.ROL_MEDICO);
    private static final Set<String> PACIENTE = Set.of(CitaService.ROL_PACIENTE);

    private CitaRepository citaRepository;
    private PacienteRepository pacienteRepository;
    private MedicoRepository medicoRepository;
    private HorarioMedicoRepository horarioRepository;
    private EstimacionRepository estimacionRepository;
    private SalaEsperaService salaEsperaService;
    private CitaService servicio;
    private Medico medico;
    private Paciente paciente;
    private LocalDate lunes;

    @BeforeEach
    void preparar() {
        citaRepository = mock(CitaRepository.class);
        pacienteRepository = mock(PacienteRepository.class);
        medicoRepository = mock(MedicoRepository.class);
        horarioRepository = mock(HorarioMedicoRepository.class);
        estimacionRepository = mock(EstimacionRepository.class);
        salaEsperaService = mock(SalaEsperaService.class);
        servicio = servicioCon(DatosPrueba.RELOJ);

        medico = DatosPrueba.medico(1L, true, true);
        paciente = new Paciente();
        paciente.setId(5L);
        paciente.setNombre("Paciente cinco");
        lunes = LocalDate.now(DatosPrueba.RELOJ).plusWeeks(1).with(TemporalAdjusters.next(DayOfWeek.MONDAY));

        HorarioMedico horario = new HorarioMedico();
        horario.setMedico(medico);
        horario.setDiaSemana("LUNES");
        horario.setHoraInicio(LocalTime.of(8, 0));
        horario.setHoraFin(LocalTime.of(14, 0));

        when(pacienteRepository.findById(5L)).thenReturn(Optional.of(paciente));
        when(medicoRepository.findById(1L)).thenReturn(Optional.of(medico));
        when(horarioRepository.findByMedicoIdAndDiaSemanaOrderByHoraInicioAsc(eq(1L), anyString())).thenReturn(List.of());
        when(horarioRepository.findByMedicoIdAndDiaSemanaOrderByHoraInicioAsc(1L, "LUNES")).thenReturn(List.of(horario));
        when(estimacionRepository.findByCitaId(any())).thenReturn(Optional.empty());
    }

    private CitaService servicioCon(Clock reloj) {
        return new CitaService(citaRepository, pacienteRepository, medicoRepository,
                mock(UsuarioRepository.class), horarioRepository, estimacionRepository, salaEsperaService,
                reloj, 15, 24);
    }

    private void agendaDeHoyPorLaTarde() {
        HorarioMedico manana = new HorarioMedico();
        manana.setMedico(medico);
        manana.setDiaSemana("LUNES");
        manana.setHoraInicio(LocalTime.of(8, 0));
        manana.setHoraFin(LocalTime.of(14, 0));
        HorarioMedico tarde = new HorarioMedico();
        tarde.setMedico(medico);
        tarde.setDiaSemana("LUNES");
        tarde.setHoraInicio(LocalTime.of(16, 10));
        tarde.setHoraFin(LocalTime.of(18, 10));
        when(horarioRepository.findByMedicoIdAndDiaSemanaOrderByHoraInicioAsc(1L, "LUNES")).thenReturn(List.of(manana, tarde));
    }

    private CitaDTO solicitud(LocalDateTime fechaHora) {
        CitaDTO dto = new CitaDTO();
        dto.setPacienteId(5L);
        dto.setMedicoId(1L);
        dto.setFechaHora(fechaHora);
        return dto;
    }

    private Cita citaEnEstado(EstadoCita estado) {
        Cita cita = new Cita();
        cita.setId(20L);
        cita.setPaciente(paciente);
        cita.setMedico(medico);
        cita.setFechaHora(lunes.atTime(9, 0));
        cita.setEstado(estado);
        when(citaRepository.findById(20L)).thenReturn(Optional.of(cita));
        return cita;
    }

    @Test
    void creaCitaDentroDeLaAgenda() {
        CitaDTO creada = servicio.crear(solicitud(lunes.atTime(9, 30)), "paciente@correo.com");

        assertThat(creada.getEstado()).isEqualTo("PENDIENTE");
        verify(citaRepository).saveAndFlush(any(Cita.class));
    }

    @Test
    void rechazaHorarioOcupadoCon409() {
        when(citaRepository.existsByMedicoIdAndFechaHoraAndEstadoNot(1L, lunes.atTime(9, 0), EstadoCita.CANCELADA))
                .thenReturn(true);

        assertThatThrownBy(() -> servicio.crear(solicitud(lunes.atTime(9, 0)), "p@correo.com"))
                .isInstanceOf(ConflictoException.class)
                .hasMessage("El horario seleccionado ya esta ocupado");
        verify(citaRepository, never()).saveAndFlush(any());
    }

    @Test
    void traduceViolacionUniqueA409() {
        when(citaRepository.saveAndFlush(any(Cita.class))).thenThrow(new DataIntegrityViolationException("uq"));

        assertThatThrownBy(() -> servicio.crear(solicitud(lunes.atTime(10, 0)), "p@correo.com"))
                .isInstanceOf(ConflictoException.class)
                .hasMessage("El horario seleccionado ya esta ocupado");
    }

    @Test
    void rechazaDiaSinAgenda() {
        LocalDateTime domingo = lunes.minusDays(1).atTime(9, 0);

        assertThatThrownBy(() -> servicio.crear(solicitud(domingo), "p@correo.com"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Horario fuera de la agenda del medico");
    }

    @Test
    void rechazaHoraQueNoEsMultiploDe30() {
        assertThatThrownBy(() -> servicio.crear(solicitud(lunes.atTime(9, 15)), "p@correo.com"))
                .hasMessage("Horario fuera de la agenda del medico");
    }

    @Test
    void rechazaFranjaQueTerminaDespuesDelCierre() {
        assertThatThrownBy(() -> servicio.crear(solicitud(lunes.atTime(14, 0)), "p@correo.com"))
                .hasMessage("Horario fuera de la agenda del medico");
    }

    @Test
    void aceptaUltimaFranjaQueTerminaAlCierre() {
        assertThat(servicio.crear(solicitud(lunes.atTime(13, 30)), "p@correo.com").getEstado())
                .isEqualTo("PENDIENTE");
    }

    @Test
    void rechazaMedicoConUsuarioDesactivado() {
        medico.getUsuario().setActivo(false);

        assertThatThrownBy(() -> servicio.crear(solicitud(lunes.atTime(9, 0)), "p@correo.com"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("El medico no esta disponible");
    }

    @Test
    void rechazaMedicoNoDisponible() {
        medico.setDisponible(false);

        assertThatThrownBy(() -> servicio.crear(solicitud(lunes.atTime(9, 0)), "p@correo.com"))
                .hasMessage("El medico no esta disponible");
    }

    @Test
    void disponibilidadMarcaFranjasOcupadas() {
        Cita ocupada = new Cita();
        ocupada.setFechaHora(lunes.atTime(8, 30));
        when(citaRepository.findByMedicoIdAndFechaHoraBetweenAndEstadoNot(eq(1L), any(), any(), eq(EstadoCita.CANCELADA)))
                .thenReturn(List.of(ocupada));

        List<FranjaDisponibleDTO> franjas = servicio.disponibilidad(1L, lunes);

        assertThat(franjas).hasSize(12);
        assertThat(franjas.get(0).getHora()).isEqualTo("08:00");
        assertThat(franjas.get(0).isDisponible()).isTrue();
        assertThat(franjas.get(1).isDisponible()).isFalse();
        assertThat(franjas.get(11).getHora()).isEqualTo("13:30");
    }

    @Test
    void disponibilidadDeMedicoInactivoNoOfreceFranjas() {
        medico.setDisponible(false);

        assertThat(servicio.disponibilidad(1L, lunes)).allMatch(f -> !f.isDisponible());
    }

    @ParameterizedTest(name = "ADMIN {0} -> {1}: permitida={2}")
    @CsvSource({
            "PENDIENTE, CONFIRMADA, true",
            "PENDIENTE, CANCELADA, true",
            "PENDIENTE, ATENDIDA, true",
            "PENDIENTE, PENDIENTE, false",
            "CONFIRMADA, CANCELADA, true",
            "CONFIRMADA, ATENDIDA, true",
            "CONFIRMADA, PENDIENTE, false",
            "CONFIRMADA, CONFIRMADA, false",
            "CANCELADA, PENDIENTE, false",
            "CANCELADA, CONFIRMADA, false",
            "CANCELADA, ATENDIDA, false",
            "CANCELADA, CANCELADA, false",
            "ATENDIDA, PENDIENTE, false",
            "ATENDIDA, CONFIRMADA, false",
            "ATENDIDA, CANCELADA, false",
            "ATENDIDA, ATENDIDA, false"
    })
    void transicionesDelAdministrador(EstadoCita actual, EstadoCita nuevo, boolean permitida) {
        Cita cita = citaEnEstado(actual);

        if (permitida) {
            assertThat(servicio.cambiarEstado(20L, nuevo, ADMIN).getEstado()).isEqualTo(nuevo.name());
            assertThat(cita.getEstado()).isEqualTo(nuevo);
        } else {
            assertThatThrownBy(() -> servicio.cambiarEstado(20L, nuevo, ADMIN))
                    .isInstanceOf(ConflictoException.class)
                    .hasMessage("Transicion de estado no permitida");
            assertThat(cita.getEstado()).isEqualTo(actual);
        }
    }

    @Test
    void medicoConfirmaCitaPendiente() {
        citaEnEstado(EstadoCita.PENDIENTE);

        assertThat(servicio.cambiarEstado(20L, EstadoCita.CONFIRMADA, MEDICO).getEstado()).isEqualTo("CONFIRMADA");
    }

    @Test
    void medicoNoPuedePasarDePendienteAAtendida() {
        citaEnEstado(EstadoCita.PENDIENTE);

        assertThatThrownBy(() -> servicio.cambiarEstado(20L, EstadoCita.ATENDIDA, MEDICO))
                .isInstanceOf(ConflictoException.class);
    }

    @Test
    void medicoMarcaAtendidaUnaCitaConfirmada() {
        citaEnEstado(EstadoCita.CONFIRMADA);

        assertThat(servicio.cambiarEstado(20L, EstadoCita.ATENDIDA, MEDICO).getEstado()).isEqualTo("ATENDIDA");
    }

    @Test
    void pacienteCancelaYSeRetiraSuTurno() {
        citaEnEstado(EstadoCita.PENDIENTE);

        assertThat(servicio.cambiarEstado(20L, EstadoCita.CANCELADA, PACIENTE).getEstado()).isEqualTo("CANCELADA");
        verify(salaEsperaService).retirarTurnoEnEspera(20L);
    }

    @Test
    void pacienteNoPuedeConfirmar() {
        citaEnEstado(EstadoCita.PENDIENTE);

        assertThatThrownBy(() -> servicio.cambiarEstado(20L, EstadoCita.CONFIRMADA, PACIENTE))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void pacienteNoPuedeMarcarAtendida() {
        citaEnEstado(EstadoCita.CONFIRMADA);

        assertThatThrownBy(() -> servicio.cambiarEstado(20L, EstadoCita.ATENDIDA, PACIENTE))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void confirmarNoRetiraElTurno() {
        citaEnEstado(EstadoCita.PENDIENTE);

        servicio.cambiarEstado(20L, EstadoCita.CONFIRMADA, ADMIN);

        verify(salaEsperaService, never()).retirarTurnoEnEspera(any());
    }

    @ParameterizedTest(name = "a las 16:25 una cita a las {0} se rechaza")
    @CsvSource({"16:30", "16:35", "16:39", "09:00"})
    void rechazaCitasConMenosDeQuinceMinutosDeAnticipacion(String hora) {
        agendaDeHoyPorLaTarde();
        LocalDate hoy = LocalDate.now(DatosPrueba.RELOJ);

        assertThatThrownBy(() -> servicio.crear(solicitud(hoy.atTime(LocalTime.parse(hora))), "p@correo.com"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Las citas deben agendarse con al menos 15 minutos de anticipación.");
        verify(citaRepository, never()).saveAndFlush(any());
    }

    @Test
    void aceptaCitaExactamenteQuinceMinutosDespues() {
        agendaDeHoyPorLaTarde();
        LocalDate hoy = LocalDate.now(DatosPrueba.RELOJ);

        assertThat(servicio.crear(solicitud(hoy.atTime(16, 40)), "p@correo.com").getEstado()).isEqualTo("PENDIENTE");
        verify(citaRepository).saveAndFlush(any(Cita.class));
    }

    @Test
    void aceptaElSiguienteHorarioDespuesDelMinimo() {
        agendaDeHoyPorLaTarde();

        assertThat(servicio.crear(solicitud(LocalDate.now(DatosPrueba.RELOJ).atTime(17, 10)), "p@correo.com").getEstado())
                .isEqualTo("PENDIENTE");
    }

    @Test
    void rechazaFechaPasada() {
        LocalDateTime ayer = LocalDate.now(DatosPrueba.RELOJ).minusDays(7).atTime(9, 0);

        assertThatThrownBy(() -> servicio.crear(solicitud(ayer), "p@correo.com"))
                .hasMessage("Las citas deben agendarse con al menos 15 minutos de anticipación.");
    }

    @Test
    void conSegundosTranscurridosElMismoHorarioYaNoCumple() {
        agendaDeHoyPorLaTarde();
        CitaService conSegundos = servicioCon(Clock.fixed(Instant.parse("2030-01-07T22:25:30Z"), DatosPrueba.ZONA));

        assertThatThrownBy(() -> conSegundos.crear(solicitud(LocalDate.now(DatosPrueba.RELOJ).atTime(16, 40)), "p@correo.com"))
                .hasMessage("Las citas deben agendarse con al menos 15 minutos de anticipación.");
    }

    @Test
    void disponibilidadDeHoyExcluyeHorariosSinAnticipacionSuficiente() {
        agendaDeHoyPorLaTarde();

        List<FranjaDisponibleDTO> franjas = servicio.disponibilidad(1L, LocalDate.now(DatosPrueba.RELOJ));

        assertThat(franjas).extracting(FranjaDisponibleDTO::getHora).containsExactly("16:40", "17:10", "17:40");
        assertThat(franjas).allMatch(FranjaDisponibleDTO::isDisponible);
    }

    @Test
    void disponibilidadDeOtraFechaIncluyeTodosLosHorarios() {
        agendaDeHoyPorLaTarde();

        assertThat(servicio.disponibilidad(1L, lunes)).hasSize(12 + 4);
    }

    private Cita citaVencida(Long id, EstadoCita estado) {
        Cita cita = new Cita();
        cita.setId(id);
        cita.setPaciente(paciente);
        cita.setMedico(medico);
        cita.setFechaHora(LocalDateTime.now(DatosPrueba.RELOJ).minusHours(25));
        cita.setEstado(estado);
        return cita;
    }

    @Test
    void cancelaAutomaticamenteLasCitasSinAtenderDeHaceMasDe24Horas() {
        Cita pendiente = citaVencida(31L, EstadoCita.PENDIENTE);
        Cita confirmada = citaVencida(32L, EstadoCita.CONFIRMADA);
        LocalDateTime ahora = LocalDateTime.now(DatosPrueba.RELOJ);
        when(citaRepository.buscarVencidasSinAtender(eq(ahora.minusHours(24)), any(), any()))
                .thenReturn(List.of(pendiente, confirmada));

        assertThat(servicio.cancelarCitasVencidas()).isEqualTo(2);

        for (Cita cita : List.of(pendiente, confirmada)) {
            assertThat(cita.getEstado()).isEqualTo(EstadoCita.CANCELADA);
            assertThat(cita.getMotivoCancelacion()).isEqualTo("Cancelada automáticamente por no haberse presentado a la cita");
            assertThat(cita.getCanceladaEn()).isEqualTo(ahora);
        }
        verify(salaEsperaService).retirarTurnoEnEspera(31L);
        verify(salaEsperaService).retirarTurnoEnEspera(32L);
        verify(citaRepository).saveAll(List.of(pendiente, confirmada));
    }

    @Test
    void cancelacionAutomaticaSoloPideEstadosSinAtenderYSinTurnoActivo() {
        when(citaRepository.buscarVencidasSinAtender(any(), any(), any())).thenReturn(List.of());

        assertThat(servicio.cancelarCitasVencidas()).isZero();

        verify(citaRepository).buscarVencidasSinAtender(LocalDateTime.now(DatosPrueba.RELOJ).minusHours(24),
                List.of(EstadoCita.PENDIENTE, EstadoCita.CONFIRMADA),
                List.of(com.saludoax.backend.model.EstadoTurno.ESPERANDO, com.saludoax.backend.model.EstadoTurno.EN_CONSULTA));
    }

    @Test
    void cancelacionManualRegistraLaFecha() {
        Cita cita = citaEnEstado(EstadoCita.PENDIENTE);

        servicio.cambiarEstado(20L, EstadoCita.CANCELADA, PACIENTE);

        assertThat(cita.getCanceladaEn()).isEqualTo(LocalDateTime.now(DatosPrueba.RELOJ));
        assertThat(cita.getMotivoCancelacion()).isNull();
    }
}
