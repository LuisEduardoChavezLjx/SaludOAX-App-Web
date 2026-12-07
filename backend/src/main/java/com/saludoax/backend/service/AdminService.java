package com.saludoax.backend.service;

import com.saludoax.backend.dto.*;
import com.saludoax.backend.exception.ConflictoException;
import com.saludoax.backend.model.*;
import com.saludoax.backend.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalTime;
import java.util.List;

@Service
public class AdminService {

    private static final String ESPECIALIDAD_DEFAULT = "Medicina General";

    private final UsuarioRepository usuarioRepository;
    private final MedicoRepository medicoRepository;
    private final PacienteRepository pacienteRepository;
    private final RolRepository rolRepository;
    private final EspecialidadRepository especialidadRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminService(UsuarioRepository usuarioRepository, MedicoRepository medicoRepository,
                        PacienteRepository pacienteRepository, RolRepository rolRepository,
                        EspecialidadRepository especialidadRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.medicoRepository = medicoRepository;
        this.pacienteRepository = pacienteRepository;
        this.rolRepository = rolRepository;
        this.especialidadRepository = especialidadRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public Page<UsuarioAdminDTO> listarUsuarios(String busqueda, String rol, Boolean activo, Pageable pageable) {
        return usuarioRepository.buscarUsuarios(busqueda, rol, activo, pageable)
                .map(u -> new UsuarioAdminDTO(u.getId(), u.getEmail(), u.getNombre(),
                        u.getRol().getNombre(), u.getActivo()));
    }

    @Transactional
    public UsuarioAdminDTO crearUsuario(CrearUsuarioRequest request) {
        if (usuarioRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("Ya existe un usuario con ese email");
        }

        Rol rol = rolRepository.findByNombre(request.getRol())
                .orElseThrow(() -> new IllegalArgumentException("Rol inválido: " + request.getRol()));
        String cedula = normalizar(request.getCedula());
        if ("MEDICO".equals(request.getRol())) {
            validarCedulaLibre(cedula, null);
        }

        Usuario usuario = new Usuario();
        usuario.setEmail(request.getEmail());
        usuario.setNombre(request.getNombre());
        usuario.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        usuario.setRol(rol);
        usuarioRepository.save(usuario);

        switch (request.getRol()) {
            case "MEDICO" -> {
                Medico medico = new Medico();
                medico.setUsuario(usuario);
                medico.setNombre(request.getNombre());
                medico.setEspecialidad(ESPECIALIDAD_DEFAULT);
                medico.setCedula(cedula);
                medico.setConsultorio(normalizar(request.getConsultorio()));
                medicoRepository.save(medico);
            }
            case "PACIENTE" -> {
                Paciente paciente = new Paciente();
                paciente.setUsuario(usuario);
                paciente.setNombre(request.getNombre());
                pacienteRepository.save(paciente);
            }
        }

        return new UsuarioAdminDTO(usuario.getId(), usuario.getEmail(), usuario.getNombre(),
                rol.getNombre(), usuario.getActivo());
    }

    @Transactional
    public void desactivarUsuario(Long id, String emailSolicitante) {
        Usuario solicitante = usuarioRepository.findByEmail(emailSolicitante)
                .orElseThrow(() -> new IllegalStateException("Usuario autenticado no encontrado"));
        if (solicitante.getId().equals(id)) {
            throw new IllegalArgumentException("No puedes desactivar tu propia cuenta");
        }

        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));
        usuario.setActivo(false);
        usuarioRepository.save(usuario);
        medicoRepository.findByUsuarioId(id).ifPresent(m -> m.setDisponible(false));
    }

    @Transactional
    public void reactivarUsuario(Long id) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));
        usuario.setActivo(true);
        usuarioRepository.save(usuario);
        medicoRepository.findByUsuarioId(id).ifPresent(m -> m.setDisponible(true));
    }

    @Transactional
    public UsuarioAdminDTO actualizarUsuario(Long id, ActualizarUsuarioRequest request) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        if (!usuario.getEmail().equalsIgnoreCase(request.getEmail())
                && usuarioRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("Ya existe un usuario con ese email");
        }

        usuario.setNombre(request.getNombre());
        usuario.setEmail(request.getEmail());
        if (request.getPassword() != null && !request.getPassword().isBlank()) {
            usuario.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        }
        usuarioRepository.save(usuario);

        switch (usuario.getRol().getNombre()) {
            case "MEDICO" -> medicoRepository.findByUsuarioId(usuario.getId())
                    .ifPresent(m -> m.setNombre(request.getNombre()));
            case "PACIENTE" -> pacienteRepository.findByUsuarioId(usuario.getId())
                    .ifPresent(p -> p.setNombre(request.getNombre()));
        }

        return new UsuarioAdminDTO(usuario.getId(), usuario.getEmail(), usuario.getNombre(),
                usuario.getRol().getNombre(), usuario.getActivo());
    }

    @Transactional
    public void desactivarMedico(Long medicoId) {
        Medico medico = medicoRepository.findById(medicoId)
                .orElseThrow(() -> new IllegalArgumentException("Médico no encontrado"));
        medico.getUsuario().setActivo(false);
        medico.setDisponible(false);
        usuarioRepository.save(medico.getUsuario());
        medicoRepository.save(medico);
    }

    @Transactional
    public void reactivarMedico(Long medicoId) {
        Medico medico = medicoRepository.findById(medicoId)
                .orElseThrow(() -> new IllegalArgumentException("Médico no encontrado"));
        medico.getUsuario().setActivo(true);
        medico.setDisponible(true);
        usuarioRepository.save(medico.getUsuario());
        medicoRepository.save(medico);
    }

    @Transactional(readOnly = true)
    public Page<MedicoAdminDTO> listarMedicos(String busqueda, Long especialidadId, Pageable pageable) {
        return medicoRepository.buscarMedicos(busqueda, especialidadId, pageable)
                .map(this::toMedicoAdminDTO);
    }

    @Transactional
    public MedicoAdminDTO crearMedico(CrearMedicoRequest request) {
        if (usuarioRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("Ya existe un usuario con ese email");
        }

        String cedula = normalizar(request.getCedula());
        validarCedulaLibre(cedula, null);

        Rol rolMedico = rolRepository.findByNombre("MEDICO")
                .orElseThrow(() -> new IllegalStateException("El rol MEDICO no existe"));

        Usuario usuario = new Usuario();
        usuario.setEmail(request.getEmail());
        usuario.setNombre(request.getNombre());
        usuario.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        usuario.setRol(rolMedico);
        usuarioRepository.save(usuario);

        Medico medico = new Medico();
        medico.setUsuario(usuario);
        medico.setNombre(request.getNombre());
        medico.setCedula(cedula);
        medico.setConsultorio(request.getConsultorio());

        List<Especialidad> especialidades = request.getEspecialidades() != null
                ? especialidadRepository.findAllById(request.getEspecialidades())
                : List.of();
        medico.getEspecialidades().addAll(especialidades);
        sincronizarEspecialidadPrincipal(medico, especialidades);

        if (request.getHorarios() != null) {
            request.getHorarios().forEach(h -> medico.getHorarios().add(construirHorario(medico, h)));
        }

        medicoRepository.save(medico);
        return toMedicoAdminDTO(medico);
    }

    @Transactional
    public MedicoAdminDTO actualizarMedico(Long id, ActualizarMedicoRequest request) {
        Medico medico = medicoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Médico no encontrado"));

        Usuario usuario = medico.getUsuario();

        if (request.getEmail() != null && !usuario.getEmail().equalsIgnoreCase(request.getEmail())) {
            if (usuarioRepository.existsByEmail(request.getEmail())) {
                throw new IllegalArgumentException("Ya existe un usuario con ese email");
            }
            usuario.setEmail(request.getEmail());
        }
        if (request.getCedula() != null) {
            String cedula = normalizar(request.getCedula());
            validarCedulaLibre(cedula, medico.getId());
            medico.setCedula(cedula);
        }

        if (request.getNombre() != null) {
            medico.setNombre(request.getNombre());
            usuario.setNombre(request.getNombre());
        }
        if (request.getConsultorio() != null) medico.setConsultorio(request.getConsultorio());
        if (request.getPassword() != null && !request.getPassword().isBlank()) {
            usuario.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        }

        if (request.getEspecialidades() != null) {
            List<Especialidad> especialidades = especialidadRepository.findAllById(request.getEspecialidades());
            medico.getEspecialidades().clear();
            medico.getEspecialidades().addAll(especialidades);
            sincronizarEspecialidadPrincipal(medico, especialidades);
        }

        if (request.getHorarios() != null) {
            medico.getHorarios().clear();
            request.getHorarios().forEach(h -> medico.getHorarios().add(construirHorario(medico, h)));
        }

        usuarioRepository.save(usuario);
        medicoRepository.save(medico);
        return toMedicoAdminDTO(medico);
    }

    private HorarioMedico construirHorario(Medico medico, HorarioInputDTO h) {
        LocalTime inicio = LocalTime.parse(h.getHoraInicio());
        LocalTime fin = LocalTime.parse(h.getHoraFin());
        if (!fin.isAfter(inicio)) {
            throw new IllegalArgumentException("La hora de fin debe ser posterior a la hora de inicio");
        }
        HorarioMedico hm = new HorarioMedico();
        hm.setMedico(medico);
        hm.setDiaSemana(h.getDiaSemana());
        hm.setHoraInicio(inicio);
        hm.setHoraFin(fin);
        return hm;
    }

    private void validarCedulaLibre(String cedula, Long medicoId) {
        if (cedula == null) return;
        boolean ocupada = medicoId == null
                ? medicoRepository.existsByCedula(cedula)
                : medicoRepository.existsByCedulaAndIdNot(cedula, medicoId);
        if (ocupada) {
            throw new ConflictoException("Ya existe un medico con esa cedula");
        }
    }

    private String normalizar(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }

    private void sincronizarEspecialidadPrincipal(Medico medico, List<Especialidad> especialidades) {
        medico.setEspecialidad(especialidades == null || especialidades.isEmpty()
                ? ESPECIALIDAD_DEFAULT
                : especialidades.get(0).getNombre());
    }

    private MedicoAdminDTO toMedicoAdminDTO(Medico m) {
        List<EspecialidadSimpleDTO> adicionales = m.getEspecialidades().stream()
                .map(e -> new EspecialidadSimpleDTO(e.getId(), e.getNombre()))
                .toList();

        List<HorarioDTO> horarios = m.getHorarios().stream()
                .map(h -> new HorarioDTO(h.getDiaSemana(),
                        h.getHoraInicio().toString(),
                        h.getHoraFin().toString()))
                .toList();

        return new MedicoAdminDTO(m.getId(), m.getNombre(), m.getUsuario().getEmail(),
                m.getCedula(), m.getConsultorio(), m.getEspecialidad(),
                adicionales, horarios, m.getUsuario().getActivo());
    }
}
