package com.saludoax.backend.service;

import com.saludoax.backend.dto.CitaDTO;
import com.saludoax.backend.dto.FranjaDisponibleDTO;
import com.saludoax.backend.exception.ConflictoException;
import com.saludoax.backend.model.Cita;
import com.saludoax.backend.model.EstadoCita;
import com.saludoax.backend.model.EstadoTurno;
import com.saludoax.backend.model.Estimacion;
import com.saludoax.backend.model.HorarioMedico;
import com.saludoax.backend.model.Medico;
import com.saludoax.backend.model.Paciente;
import com.saludoax.backend.model.Usuario;
import com.saludoax.backend.repository.CitaRepository;
import com.saludoax.backend.repository.EstimacionRepository;
import com.saludoax.backend.repository.HorarioMedicoRepository;
import com.saludoax.backend.repository.MedicoRepository;
import com.saludoax.backend.repository.PacienteRepository;
import com.saludoax.backend.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class CitaService {

    public static final int DURACION_FRANJA_MIN = 30;

    public static final String MOTIVO_CANCELACION_AUTOMATICA =
            "Cancelada automáticamente por no haberse presentado a la cita";

    private static final List<EstadoCita> ESTADOS_SIN_ATENDER = List.of(EstadoCita.PENDIENTE, EstadoCita.CONFIRMADA);
    private static final List<EstadoTurno> ESTADOS_TURNO_ACTIVO = List.of(EstadoTurno.ESPERANDO, EstadoTurno.EN_CONSULTA);
    private static final Logger log = LoggerFactory.getLogger(CitaService.class);

    public static final String ROL_ADMIN = "ROLE_ADMIN";
    public static final String ROL_MEDICO = "ROLE_MEDICO";
    public static final String ROL_PACIENTE = "ROLE_PACIENTE";

    private static final Map<EstadoCita, Set<EstadoCita>> TRANSICIONES = new EnumMap<>(Map.of(
            EstadoCita.PENDIENTE, Set.of(EstadoCita.CONFIRMADA, EstadoCita.CANCELADA, EstadoCita.ATENDIDA),
            EstadoCita.CONFIRMADA, Set.of(EstadoCita.CANCELADA, EstadoCita.ATENDIDA),
            EstadoCita.CANCELADA, Set.of(),
            EstadoCita.ATENDIDA, Set.of()
    ));

    private static final Map<DayOfWeek, String> DIAS = new EnumMap<>(Map.of(
            DayOfWeek.MONDAY, "LUNES",
            DayOfWeek.TUESDAY, "MARTES",
            DayOfWeek.WEDNESDAY, "MIERCOLES",
            DayOfWeek.THURSDAY, "JUEVES",
            DayOfWeek.FRIDAY, "VIERNES",
            DayOfWeek.SATURDAY, "SABADO",
            DayOfWeek.SUNDAY, "DOMINGO"
    ));

    private final CitaRepository citaRepository;
    private final PacienteRepository pacienteRepository;
    private final MedicoRepository medicoRepository;
    private final UsuarioRepository usuarioRepository;
    private final HorarioMedicoRepository horarioMedicoRepository;
    private final EstimacionRepository estimacionRepository;
    private final SalaEsperaService salaEsperaService;
    private final Clock reloj;
    private final int minutosAnticipacionMinima;
    private final int horasCancelacionAutomatica;

    public CitaService(CitaRepository citaRepository, PacienteRepository pacienteRepository,
                       MedicoRepository medicoRepository, UsuarioRepository usuarioRepository,
                       HorarioMedicoRepository horarioMedicoRepository, EstimacionRepository estimacionRepository,
                       SalaEsperaService salaEsperaService, Clock reloj,
                       @Value("${app.citas.minutos-anticipacion-minima:15}") int minutosAnticipacionMinima,
                       @Value("${app.citas.horas-cancelacion-automatica:24}") int horasCancelacionAutomatica) {
        this.citaRepository = citaRepository;
        this.pacienteRepository = pacienteRepository;
        this.medicoRepository = medicoRepository;
        this.usuarioRepository = usuarioRepository;
        this.horarioMedicoRepository = horarioMedicoRepository;
        this.estimacionRepository = estimacionRepository;
        this.salaEsperaService = salaEsperaService;
        this.reloj = reloj;
        this.minutosAnticipacionMinima = minutosAnticipacionMinima;
        this.horasCancelacionAutomatica = horasCancelacionAutomatica;
    }

    public LocalDateTime primerHorarioPermitido() {
        return LocalDateTime.now(reloj).plusMinutes(minutosAnticipacionMinima);
    }

    public boolean cumpleAnticipacionMinima(LocalDateTime fechaHora) {
        return fechaHora != null && !fechaHora.isBefore(primerHorarioPermitido());
    }

    public static String diaSemana(LocalDate fecha) {
        return DIAS.get(fecha.getDayOfWeek());
    }

    public Page<CitaDTO> listar(String estado, Pageable pageable) {
        Page<Cita> page = (estado == null || estado.isBlank())
                ? citaRepository.findAll(pageable)
                : citaRepository.findByEstado(EstadoCita.valueOf(estado.toUpperCase()), pageable);
        return convertirPagina(page);
    }

    public Page<CitaDTO> listarPorPaciente(Long pacienteId, Pageable pageable) {
        return convertirPagina(citaRepository.findByPacienteId(pacienteId, pageable));
    }

    public Page<CitaDTO> listarPorMedico(Long medicoId, Pageable pageable) {
        return convertirPagina(citaRepository.findByMedicoId(medicoId, pageable));
    }

    public CitaDTO obtener(Long id) {
        Cita cita = buscarOFallar(id);
        return toDTO(cita, estimacionRepository.findByCitaId(id).orElse(null));
    }

    @Transactional
    public CitaDTO crear(CitaDTO dto, String emailAutenticado) {
        if (dto.getPacienteId() == null) {
            Usuario usuario = usuarioRepository.findByEmail(emailAutenticado)
                    .orElseThrow(() -> new IllegalStateException("Usuario autenticado no encontrado"));
            Paciente propio = pacienteRepository.findByUsuarioId(usuario.getId())
                    .orElseThrow(() -> new IllegalArgumentException("No tienes perfil de paciente"));
            dto.setPacienteId(propio.getId());
        }

        Paciente paciente = pacienteRepository.findById(dto.getPacienteId())
                .orElseThrow(() -> new IllegalArgumentException("Paciente no encontrado"));
        Medico medico = medicoRepository.findById(dto.getMedicoId())
                .orElseThrow(() -> new IllegalArgumentException("Medico no encontrado"));

        if (!medicoActivo(medico)) {
            throw new IllegalArgumentException("El medico no esta disponible");
        }
        LocalDateTime fechaHora = dto.getFechaHora();
        if (fechaHora != null && !cumpleAnticipacionMinima(fechaHora)) {
            throw new IllegalArgumentException(String.format(
                    "Las citas deben agendarse con al menos %d minutos de anticipación.", minutosAnticipacionMinima));
        }
        if (!dentroDeAgenda(medico.getId(), fechaHora)) {
            throw new IllegalArgumentException("Horario fuera de la agenda del medico");
        }
        if (citaRepository.existsByMedicoIdAndFechaHoraAndEstadoNot(medico.getId(), fechaHora, EstadoCita.CANCELADA)) {
            throw new ConflictoException("El horario seleccionado ya esta ocupado");
        }

        Cita cita = new Cita();
        cita.setPaciente(paciente);
        cita.setMedico(medico);
        cita.setFechaHora(fechaHora);
        cita.setPesoKg(dto.getPesoKg());
        cita.setPresionSistolica(dto.getPresionSistolica());
        cita.setPresionDiastolica(dto.getPresionDiastolica());
        cita.setContextoSalud(dto.getContextoSalud());
        cita.setEstado(EstadoCita.PENDIENTE);

        try {
            citaRepository.saveAndFlush(cita);
        } catch (DataIntegrityViolationException e) {
            throw new ConflictoException("El horario seleccionado ya esta ocupado");
        }
        return toDTO(cita, null);
    }

    public List<FranjaDisponibleDTO> disponibilidad(Long medicoId, LocalDate fecha) {
        Medico medico = medicoRepository.findById(medicoId)
                .orElseThrow(() -> new IllegalArgumentException("Medico no encontrado"));
        boolean activo = medicoActivo(medico);
        List<HorarioMedico> franjas = horarioMedicoRepository
                .findByMedicoIdAndDiaSemanaOrderByHoraInicioAsc(medicoId, diaSemana(fecha));
        Set<LocalDateTime> ocupadas = citaRepository.findByMedicoIdAndFechaHoraBetweenAndEstadoNot(
                        medicoId, fecha.atStartOfDay(), fecha.atTime(LocalTime.MAX), EstadoCita.CANCELADA)
                .stream()
                .map(Cita::getFechaHora)
                .collect(Collectors.toSet());
        List<FranjaDisponibleDTO> resultado = new ArrayList<>();
        for (HorarioMedico h : franjas) {
            LocalTime hora = h.getHoraInicio();
            while (!hora.plusMinutes(DURACION_FRANJA_MIN).isAfter(h.getHoraFin())
                    && hora.plusMinutes(DURACION_FRANJA_MIN).isAfter(hora)) {
                LocalDateTime inicio = fecha.atTime(hora);
                if (cumpleAnticipacionMinima(inicio)) {
                    resultado.add(new FranjaDisponibleDTO(hora.toString(), activo && !ocupadas.contains(inicio)));
                }
                hora = hora.plusMinutes(DURACION_FRANJA_MIN);
            }
        }
        return resultado;
    }

    @Transactional
    public CitaDTO cambiarEstado(Long id, EstadoCita nuevoEstado, Set<String> roles) {
        Cita cita = buscarOFallar(id);
        EstadoCita actual = cita.getEstado();
        boolean esAdmin = roles.contains(ROL_ADMIN);
        boolean esPaciente = roles.contains(ROL_PACIENTE) && !esAdmin;

        if (esPaciente && nuevoEstado != EstadoCita.CANCELADA) {
            throw new AccessDeniedException("El paciente solo puede cancelar sus citas");
        }
        if (!TRANSICIONES.get(actual).contains(nuevoEstado)) {
            throw new ConflictoException("Transicion de estado no permitida");
        }
        if (actual == EstadoCita.PENDIENTE && nuevoEstado == EstadoCita.ATENDIDA && !esAdmin) {
            throw new ConflictoException("Transicion de estado no permitida");
        }

        cita.setEstado(nuevoEstado);
        if (nuevoEstado == EstadoCita.CANCELADA) {
            cita.setCanceladaEn(LocalDateTime.now(reloj));
        }
        citaRepository.save(cita);
        if (nuevoEstado == EstadoCita.CANCELADA) {
            salaEsperaService.retirarTurnoEnEspera(id);
        }
        return toDTO(cita, estimacionRepository.findByCitaId(id).orElse(null));
    }

    @Transactional
    public int cancelarCitasVencidas() {
        LocalDateTime ahora = LocalDateTime.now(reloj);
        LocalDateTime limite = ahora.minusHours(horasCancelacionAutomatica);
        List<Cita> vencidas = citaRepository.buscarVencidasSinAtender(limite, ESTADOS_SIN_ATENDER, ESTADOS_TURNO_ACTIVO)
                .stream()
                .filter(c -> TRANSICIONES.get(c.getEstado()).contains(EstadoCita.CANCELADA))
                .toList();
        for (Cita cita : vencidas) {
            cita.setEstado(EstadoCita.CANCELADA);
            cita.setMotivoCancelacion(MOTIVO_CANCELACION_AUTOMATICA);
            cita.setCanceladaEn(ahora);
            salaEsperaService.retirarTurnoEnEspera(cita.getId());
        }
        citaRepository.saveAll(vencidas);
        log.info("Cancelacion automatica: {} cita(s) sin atender con fecha anterior a {}", vencidas.size(), limite);
        return vencidas.size();
    }

    public int posicionEnFila(Long citaId) {
        Cita cita = buscarOFallar(citaId);
        List<Cita> anteriores = citaRepository.findCitasAntesEnFila(cita.getMedico().getId(), cita.getFechaHora());
        return anteriores.size();
    }

    public boolean esParticipante(Long citaId, String email) {
        if (citaId == null || email == null) return false;
        return citaRepository.existsByIdAndPacienteUsuarioEmail(citaId, email)
                || citaRepository.existsByIdAndMedicoUsuarioEmail(citaId, email);
    }

    public boolean esMedicoDeLaCita(Long citaId, String email) {
        if (citaId == null || email == null) return false;
        return citaRepository.existsByIdAndMedicoUsuarioEmail(citaId, email);
    }

    private boolean medicoActivo(Medico medico) {
        return Boolean.TRUE.equals(medico.getDisponible())
                && medico.getUsuario() != null
                && Boolean.TRUE.equals(medico.getUsuario().getActivo());
    }

    private boolean dentroDeAgenda(Long medicoId, LocalDateTime fechaHora) {
        if (fechaHora == null || fechaHora.getSecond() != 0 || fechaHora.getNano() != 0) return false;
        LocalTime hora = fechaHora.toLocalTime();
        return horarioMedicoRepository
                .findByMedicoIdAndDiaSemanaOrderByHoraInicioAsc(medicoId, diaSemana(fechaHora.toLocalDate()))
                .stream()
                .anyMatch(h -> !hora.isBefore(h.getHoraInicio())
                        && !hora.plusMinutes(DURACION_FRANJA_MIN).isAfter(h.getHoraFin())
                        && hora.plusMinutes(DURACION_FRANJA_MIN).isAfter(hora)
                        && ChronoUnit.MINUTES.between(h.getHoraInicio(), hora) % DURACION_FRANJA_MIN == 0);
    }

    private Cita buscarOFallar(Long id) {
        return citaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Cita no encontrada"));
    }

    private Page<CitaDTO> convertirPagina(Page<Cita> page) {
        List<Long> ids = page.getContent().stream().map(Cita::getId).toList();
        Map<Long, Estimacion> estimaciones = ids.isEmpty()
                ? Map.of()
                : estimacionRepository.findByCitaIdIn(ids).stream()
                        .collect(Collectors.toMap(e -> e.getCita().getId(), Function.identity()));
        return page.map(c -> toDTO(c, estimaciones.get(c.getId())));
    }

    private CitaDTO toDTO(Cita c, Estimacion e) {
        CitaDTO dto = new CitaDTO(
                c.getId(),
                c.getPaciente().getId(),
                c.getPaciente().getNombre(),
                c.getMedico().getId(),
                c.getFechaHora(),
                c.getEstado().name(),
                c.getPesoKg(),
                c.getPresionSistolica(),
                c.getPresionDiastolica(),
                c.getContextoSalud()
        );
        if (e != null) {
            dto.setGravedad(e.getGravedad().name());
            dto.setTiempoEstimadoMin(e.getTiempoEstimadoMin());
            dto.setGravedadSugerida(e.getGravedadSugerida() != null ? e.getGravedadSugerida().name() : null);
            dto.setTiempoSugeridoMin(e.getTiempoSugeridoMin());
            dto.setOrigen(e.getOrigen().name());
            dto.setConfirmada(e.getConfirmada());
        }
        dto.setMedicoNombre(c.getMedico().getNombre());
        dto.setEspecialidad(c.getMedico().getEspecialidad());
        dto.setMotivoCancelacion(c.getMotivoCancelacion());
        dto.setCanceladaEn(c.getCanceladaEn());
        return dto;
    }
}
