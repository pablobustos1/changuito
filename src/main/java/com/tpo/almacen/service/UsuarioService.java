package com.tpo.almacen.service;

import com.tpo.almacen.config.CargaInicial;
import com.tpo.almacen.dto.UsuarioDTO;
import com.tpo.almacen.dto.request.LoginRequest;
import com.tpo.almacen.dto.request.UsuarioRegistroRequest;
import com.tpo.almacen.exception.CredencialesInvalidasException;
import com.tpo.almacen.exception.RecursoNoEncontradoException;
import com.tpo.almacen.exception.ReglaNegocioException;
import com.tpo.almacen.model.Rol;
import com.tpo.almacen.model.Usuario;
import com.tpo.almacen.repository.RolRepository;
import com.tpo.almacen.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Logica de negocio de usuarios: registro, autenticacion y consulta.
 *
 * <p>Devuelve siempre {@link UsuarioDTO} y nunca la entidad. La entidad tiene el
 * hash de la contrasena; el DTO no tiene donde ponerlo.</p>
 */
@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository usuarioRepository,
                          RolRepository rolRepository,
                          PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Registra un usuario nuevo.
     *
     * <p>Siempre con rol Cliente (CONTEXTO_NEGOCIO.md §2): el rol no viaja en la
     * peticion, lo fija el servidor. Si viniera de afuera, cualquiera podria
     * darse de alta como Administrador.</p>
     *
     * <p>La contrasena se hashea con BCrypt antes de guardarse. Lo que queda en
     * la base no permite recuperar la original.</p>
     */
    @Transactional
    public UsuarioDTO registrar(UsuarioRegistroRequest datos) {
        if (usuarioRepository.existsByEmail(datos.email())) {
            throw new ReglaNegocioException(
                    "Ya existe un usuario registrado con el email " + datos.email());
        }

        Rol cliente = rolRepository.findByTipo(CargaInicial.ROL_CLIENTE)
                .orElseThrow(() -> new IllegalStateException(
                        "El rol '" + CargaInicial.ROL_CLIENTE + "' no existe en la base. "
                                + "Deberia haberlo creado CargaInicial al arrancar."));

        Usuario usuario = new Usuario(
                datos.nombre(),
                datos.apellido(),
                datos.email(),
                datos.telefono(),
                passwordEncoder.encode(datos.contrasena()),
                cliente);

        return UsuarioDTO.desdeEntidad(usuarioRepository.save(usuario));
    }

    /**
     * Valida credenciales y devuelve el usuario.
     *
     * <p>Login simple, sin JWT ni sesion: el cliente se queda con el
     * {@link UsuarioDTO} y su id, que usa despues para operar sobre su carrito.
     * La gestion de sesiones queda para la Etapa 2.</p>
     *
     * <p>Los dos caminos de fallo —email inexistente y contrasena incorrecta—
     * lanzan la <b>misma</b> excepcion con el mismo mensaje. Distinguirlos
     * permitiria averiguar que emails estan registrados probando direcciones y
     * mirando cual de los dos errores vuelve.</p>
     */
    @Transactional(readOnly = true)
    public UsuarioDTO autenticar(LoginRequest credenciales) {
        Usuario usuario = usuarioRepository.findByEmail(credenciales.email())
                .orElseThrow(CredencialesInvalidasException::new);

        // matches() vuelve a hashear lo recibido con la sal guardada y compara.
        // Nunca se descifra el hash almacenado, porque BCrypt no es reversible.
        if (!passwordEncoder.matches(credenciales.contrasena(), usuario.getContrasena())) {
            throw new CredencialesInvalidasException();
        }

        return UsuarioDTO.desdeEntidad(usuario);
    }

    @Transactional(readOnly = true)
    public List<UsuarioDTO> listar() {
        return usuarioRepository.findAll().stream()
                .map(UsuarioDTO::desdeEntidad)
                .toList();
    }

    @Transactional(readOnly = true)
    public UsuarioDTO obtener(Integer id) {
        return UsuarioDTO.desdeEntidad(buscarEntidad(id));
    }

    /**
     * Devuelve la entidad, no el DTO.
     *
     * <p>Lo usan otros Services —CarritoService necesita el Usuario real para
     * asociarlo a un carrito—, no los Controllers. Por eso el metodo publico
     * que consumen los Controllers sigue siendo {@link #obtener(Integer)}.</p>
     */
    @Transactional(readOnly = true)
    public Usuario buscarEntidad(Integer id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario", id));
    }
}
