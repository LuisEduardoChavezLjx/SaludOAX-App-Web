package com.saludoax.backend.service;

import com.saludoax.backend.dto.ActualizarMedicoRequest;
import com.saludoax.backend.dto.CrearMedicoRequest;
import com.saludoax.backend.dto.CrearUsuarioRequest;
import com.saludoax.backend.dto.HorarioInputDTO;
import com.saludoax.backend.dto.MedicoAdminDTO;
import com.saludoax.backend.exception.ConflictoException;
import com.saludoax.backend.model.Medico;
import com.saludoax.backend.model.Rol;
import com.saludoax.backend.model.Usuario;
import com.saludoax.backend.repository.EspecialidadRepository;
import com.saludoax.backend.repository.MedicoRepository;
import com.saludoax.backend.repository.PacienteRepository;
import com.saludoax.backend.repository.RolRepository;
import com.saludoax.backend.repository.UsuarioRepository;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AdminServiceTest {

    private UsuarioRepository usuarioRepository;
    private MedicoRepository medicoRepository;
    private AdminService servicio;
    private Medico medico;

    @BeforeEach
    void preparar() {
        usuarioRepository = mock(UsuarioRepository.class);
        medicoRepository = mock(MedicoRepository.class);
        RolRepository rolRepository = mock(RolRepository.class);
        EspecialidadRepository especialidadRepository = mock(EspecialidadRepository.class);
        PasswordEncoder encoder = mock(PasswordEncoder.class);
        when(encoder.encode(any())).thenReturn("hash");
        when(rolRepository.findByNombre("MEDICO")).thenReturn(Optional.of(new Rol(3L, "MEDICO")));
        when(rolRepository.findByNombre("PACIENTE")).thenReturn(Optional.of(new Rol(2L, "PACIENTE")));
        when(especialidadRepository.findAllById(any())).thenReturn(List.of());
        servicio = new AdminService(usuarioRepository, medicoRepository, mock(PacienteRepository.class),
                rolRepository, especialidadRepository, encoder);
        medico = DatosPrueba.medico(4L, true, true);
        medico.getUsuario().setRol(new Rol(3L, "MEDICO"));
        medico.setCedula("CED-4");
        when(medicoRepository.findById(4L)).thenReturn(Optional.of(medico));
    }

    private CrearMedicoRequest solicitudMedico(String cedula, List<HorarioInputDTO> horarios) {
        CrearMedicoRequest r = new CrearMedicoRequest();
        r.setNombre("Dra. Nueva");
        r.setEmail("nueva@saludoax.com");
        r.setPassword("Medico123!");
        r.setCedula(cedula);
        r.setConsultorio("7");
        r.setHorarios(horarios);
        return r;
    }

    @Test
    void cedulaDuplicadaAlCrearDevuelveConflicto() {
        when(medicoRepository.existsByCedula("CED-1")).thenReturn(true);

        assertThatThrownBy(() -> servicio.crearMedico(solicitudMedico("CED-1", List.of())))
                .isInstanceOf(ConflictoException.class)
                .hasMessage("Ya existe un medico con esa cedula");
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void creaMedicoConHorarioValido() {
        MedicoAdminDTO dto = servicio.crearMedico(solicitudMedico(" CED-9 ",
                List.of(new HorarioInputDTO("LUNES", "08:00", "12:00"))));

        assertThat(dto.getCedula()).isEqualTo("CED-9");
        assertThat(dto.getHorarios()).hasSize(1);
        assertThat(dto.getEspecialidad()).isEqualTo("Medicina General");
    }

    @Test
    void horarioConFinNoPosteriorDevuelve400() {
        assertThatThrownBy(() -> servicio.crearMedico(solicitudMedico("CED-10",
                List.of(new HorarioInputDTO("LUNES", "12:00", "12:00")))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("La hora de fin debe ser posterior a la hora de inicio");
    }

    @Test
    void actualizarMedicoAplicaElCorreo() {
        ActualizarMedicoRequest r = new ActualizarMedicoRequest();
        r.setNombre("Dr. Cuatro");
        r.setEmail("nuevo.correo@saludoax.com");
        r.setCedula("CED-4");
        r.setConsultorio("2");

        MedicoAdminDTO dto = servicio.actualizarMedico(4L, r);

        assertThat(dto.getEmail()).isEqualTo("nuevo.correo@saludoax.com");
        assertThat(medico.getUsuario().getNombre()).isEqualTo("Dr. Cuatro");
    }

    @Test
    void actualizarMedicoConCorreoOcupadoDevuelve400() {
        when(usuarioRepository.existsByEmail("ocupado@saludoax.com")).thenReturn(true);
        ActualizarMedicoRequest r = new ActualizarMedicoRequest();
        r.setNombre("Dr. Cuatro");
        r.setEmail("ocupado@saludoax.com");

        assertThatThrownBy(() -> servicio.actualizarMedico(4L, r)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void actualizarMedicoConCedulaDeOtroDevuelveConflicto() {
        when(medicoRepository.existsByCedulaAndIdNot("CED-1", 4L)).thenReturn(true);
        ActualizarMedicoRequest r = new ActualizarMedicoRequest();
        r.setCedula("CED-1");

        assertThatThrownBy(() -> servicio.actualizarMedico(4L, r)).isInstanceOf(ConflictoException.class);
    }

    @Test
    void desactivarYReactivarMedicoSincronizaDisponible() {
        servicio.desactivarMedico(4L);
        assertThat(medico.getUsuario().getActivo()).isFalse();
        assertThat(medico.getDisponible()).isFalse();

        servicio.reactivarMedico(4L);
        assertThat(medico.getUsuario().getActivo()).isTrue();
        assertThat(medico.getDisponible()).isTrue();
    }

    @Test
    void desactivarUsuarioMedicoTambienLoMarcaNoDisponible() {
        Usuario admin = new Usuario();
        admin.setId(1L);
        when(usuarioRepository.findByEmail("admin@saludoax.com")).thenReturn(Optional.of(admin));
        when(usuarioRepository.findById(104L)).thenReturn(Optional.of(medico.getUsuario()));
        when(medicoRepository.findByUsuarioId(104L)).thenReturn(Optional.of(medico));

        servicio.desactivarUsuario(104L, "admin@saludoax.com");

        assertThat(medico.getDisponible()).isFalse();
    }

    @Test
    void adminNoPuedeDesactivarseASiMismo() {
        Usuario admin = new Usuario();
        admin.setId(1L);
        when(usuarioRepository.findByEmail("admin@saludoax.com")).thenReturn(Optional.of(admin));

        assertThatThrownBy(() -> servicio.desactivarUsuario(1L, "admin@saludoax.com"))
                .hasMessage("No puedes desactivar tu propia cuenta");
    }

    @Test
    void altaDeUsuarioMedicoNormalizaCedulaVaciaANula() {
        CrearUsuarioRequest r = new CrearUsuarioRequest();
        r.setNombre("Dr. Sin Cedula");
        r.setEmail("sincedula@saludoax.com");
        r.setPassword("Medico123!");
        r.setRol("MEDICO");
        r.setCedula("   ");

        servicio.crearUsuario(r);

        ArgumentCaptor<Medico> captor = ArgumentCaptor.forClass(Medico.class);
        verify(medicoRepository).save(captor.capture());
        assertThat(captor.getValue().getCedula()).isNull();
        verify(medicoRepository, never()).existsByCedula(any());
    }

    @Test
    void horaMalFormadaEnListaAnidadaEsErrorDeValidacion() {
        Validator validador = Validation.buildDefaultValidatorFactory().getValidator();
        CrearMedicoRequest r = solicitudMedico("CED-11", List.of(new HorarioInputDTO("LUNES", "8am", "25:00")));

        Set<ConstraintViolation<CrearMedicoRequest>> violaciones = validador.validate(r);

        assertThat(violaciones).extracting(v -> v.getPropertyPath().toString())
                .contains("horarios[0].horaInicio", "horarios[0].horaFin");
    }
}
