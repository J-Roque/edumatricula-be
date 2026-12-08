package edu.upc.sistemas.edumatricula.academico.aplicacion;
import edu.upc.sistemas.edumatricula.excepcion.RecursoDuplicadoException;
import edu.upc.sistemas.edumatricula.excepcion.RecursoNoEncontradoException;
import edu.upc.sistemas.edumatricula.academico.dominio.Estudiante;
import edu.upc.sistemas.edumatricula.iam.dominio.Rol;
import edu.upc.sistemas.edumatricula.iam.dominio.Usuario;
import edu.upc.sistemas.edumatricula.academico.infraestructura.EstudianteRepository;
import edu.upc.sistemas.edumatricula.iam.infraestructura.UsuarioRepository;
import edu.upc.sistemas.edumatricula.academico.interfaces.rest.dto.EstudianteRequest;
import edu.upc.sistemas.edumatricula.academico.interfaces.rest.dto.EstudianteResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Year;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EstudianteService {

    private final EstudianteRepository estudianteRepository;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public List<EstudianteResponse> listarTodos() {
        return estudianteRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public EstudianteResponse registrar(EstudianteRequest req) {
        if (estudianteRepository.existsByDni(req.dni())) {
            throw new RecursoDuplicadoException("Ya existe un estudiante registrado con el DNI " + req.dni());
        }
        if (usuarioRepository.existsByCorreo(req.correo())) {
            throw new RecursoDuplicadoException("El correo " + req.correo() + " ya se encuentra registrado");
        }

        String rawPassword = (req.passwordInicial() != null && !req.passwordInicial().isBlank())
                ? req.passwordInicial()
                : "Est" + req.dni() + "!";

        Usuario usuario = Usuario.builder()
                .correo(req.correo().trim().toLowerCase())
                .contrasenaCifrada(passwordEncoder.encode(rawPassword))
                .rol(Rol.ESTUDIANTE)
                .activo(true)
                .build();
        usuarioRepository.save(usuario);

        Estudiante estudiante = Estudiante.builder()
                .usuario(usuario)
                .codigo(generarCodigoUnico())
                .nombres(req.nombres().trim())
                .apellidos(req.apellidos().trim())
                .dni(req.dni().trim())
                .carrera(req.carrera().trim())
                .telefono(req.telefono().trim())
                .correo_per(req.correo_per().trim())
                .build();

        return toResponse(estudianteRepository.save(estudiante));
    }

    @Transactional
    public EstudianteResponse actualizar(Long id, EstudianteRequest req) {
        Estudiante estudiante = estudianteRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Estudiante no encontrado con id: " + id));

        if (estudianteRepository.existsByDniAndIdNot(req.dni(), id)) {
            throw new RecursoDuplicadoException("El DNI " + req.dni() + " pertenece a otro estudiante");
        }

        estudiante.setNombres(req.nombres().trim());
        estudiante.setApellidos(req.apellidos().trim());
        estudiante.setDni(req.dni().trim());
        estudiante.setCarrera(req.carrera().trim());

        if (!estudiante.getUsuario().getCorreo().equalsIgnoreCase(req.correo())) {
            if (usuarioRepository.existsByCorreo(req.correo())) {
                throw new RecursoDuplicadoException("El correo " + req.correo() + " ya está en uso");
            }
            estudiante.getUsuario().setCorreo(req.correo().trim().toLowerCase());
        }

        return toResponse(estudianteRepository.save(estudiante));
    }

    @Transactional
    public EstudianteResponse cambiarEstado(Long id, boolean activo) {
        Estudiante estudiante = estudianteRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Estudiante no encontrado con id: " + id));

        estudiante.getUsuario().setActivo(activo);
        return toResponse(estudianteRepository.save(estudiante));
    }

    private String generarCodigoUnico() {
        return Year.now().getValue() + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }

    private EstudianteResponse toResponse(Estudiante e) {
        return new EstudianteResponse(
                e.getId(),
                e.getCodigo(),
                e.getNombres(),
                e.getApellidos(),
                e.getDni(),
                e.getUsuario().getCorreo(),
                e.getCarrera(),
                e.getTelefono(),
                e.getCorreo_per(),
                e.getUsuario().estaActivo()
        );
    }
}