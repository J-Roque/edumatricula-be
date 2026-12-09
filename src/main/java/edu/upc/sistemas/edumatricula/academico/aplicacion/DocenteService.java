package edu.upc.sistemas.edumatricula.academico.aplicacion;
import edu.upc.sistemas.edumatricula.academico.dominio.EstadoPeriodo;
import edu.upc.sistemas.edumatricula.academico.infraestructura.SeccionRepository;
import edu.upc.sistemas.edumatricula.excepcion.*;
import edu.upc.sistemas.edumatricula.academico.dominio.Docente;
import edu.upc.sistemas.edumatricula.iam.dominio.Rol;
import edu.upc.sistemas.edumatricula.iam.dominio.Usuario;
import edu.upc.sistemas.edumatricula.academico.infraestructura.DocenteRepository;
import edu.upc.sistemas.edumatricula.iam.infraestructura.UsuarioRepository;
import edu.upc.sistemas.edumatricula.academico.interfaces.rest.dto.DocenteRequest;
import edu.upc.sistemas.edumatricula.academico.interfaces.rest.dto.DocenteResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DocenteService {

    private final DocenteRepository docenteRepository;
    private final UsuarioRepository usuarioRepository;
    private final SeccionRepository seccionRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public List<DocenteResponse> listarTodos() {
        return docenteRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional
    public DocenteResponse registrar(DocenteRequest req) {
        if (usuarioRepository.existsByCorreo(req.correo().trim())) {
            throw new RecursoDuplicadoException("El correo " + req.correo() + " ya está registrado");
        }

        String rawPassword = (req.passwordInicial() != null && !req.passwordInicial().isBlank())
                ? req.passwordInicial()
                : "Docente2026!";

        Usuario usuario = Usuario.builder()
                .correo(req.correo().trim().toLowerCase())
                .contrasenaCifrada(passwordEncoder.encode(rawPassword))
                .rol(Rol.DOCENTE)
                .activo(true)
                .build();
        usuarioRepository.save(usuario);

        Docente docente = Docente.builder()
                .usuario(usuario)
                .nombres(req.nombres().trim())
                .apellidos(req.apellidos().trim())
                .especialidad(req.especialidad().trim())
                .build();
        return toResponse(docenteRepository.save(docente));
    }

    @Transactional
    public DocenteResponse actualizar(Long id, DocenteRequest req) {
        Docente docente = docenteRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Docente no encontrado con id: " + id));

        docente.setNombres(req.nombres().trim());
        docente.setApellidos(req.apellidos().trim());
        docente.setEspecialidad(req.especialidad().trim());

        if (!docente.getUsuario().getCorreo().equalsIgnoreCase(req.correo())) {
            if (usuarioRepository.existsByCorreo(req.correo().trim())) {
                throw new RecursoDuplicadoException("El correo " + req.correo() + " ya pertenece a otro usuario");
            }
            docente.getUsuario().setCorreo(req.correo().trim().toLowerCase());
        }

        return toResponse(docenteRepository.save(docente));
    }

    @Transactional
    public DocenteResponse cambiarEstado(Long id, boolean activo) {
        Docente docente = docenteRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Docente no encontrado con id: " + id));

        if (!activo && seccionRepository.existsByDocenteIdAndPeriodoEstado(id, EstadoPeriodo.ABIERTO)) {
            throw new ReglaNegocioException("No se puede desactivar al docente porque tiene secciones abiertas");
        }

        docente.getUsuario().setActivo(activo);
        return toResponse(docenteRepository.save(docente));
    }

    private DocenteResponse toResponse(Docente d) {
        return new DocenteResponse(
                d.getId(),
                d.getNombres(),
                d.getApellidos(),
                d.getEspecialidad(),
                d.getUsuario().getCorreo(),
                d.getUsuario().estaActivo()
        );
    }
}