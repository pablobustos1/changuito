package com.tpo.almacen.service;

import com.tpo.almacen.config.CargaInicial;
import com.tpo.almacen.dto.SesionDTO;
import com.tpo.almacen.dto.UsuarioDTO;
import com.tpo.almacen.dto.request.ActualizarPerfilRequest;
import com.tpo.almacen.dto.request.CambiarContrasenaRequest;
import com.tpo.almacen.dto.request.LoginRequest;
import com.tpo.almacen.dto.request.UsuarioRegistroRequest;
import com.tpo.almacen.exception.CredencialesInvalidasException;
import com.tpo.almacen.exception.RecursoNoEncontradoException;
import com.tpo.almacen.exception.ReglaNegocioException;
import com.tpo.almacen.model.Rol;
import com.tpo.almacen.model.Usuario;
import com.tpo.almacen.repository.RolRepository;
import com.tpo.almacen.repository.UsuarioRepository;
import com.tpo.almacen.security.JwtService;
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
    private final JwtService jwtService;

    public UsuarioService(UsuarioRepository usuarioRepository,
                          RolRepository rolRepository,
                          PasswordEncoder passwordEncoder,
                          JwtService jwtService) {
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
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
     * Valida credenciales y devuelve el usuario junto con un token de sesion.
     *
     * <p>Etapa 2: ahora si hay JWT. El cliente manda ese token en el header
     * {@code Authorization} de cada pedido privado
     * ({@code com.tpo.almacen.security.JwtAuthFilter} lo valida), en vez de
     * mandar el id "a mano" en la URL y que el servidor confie en el.</p>
     *
     * <p>Los dos caminos de fallo —email inexistente y contrasena incorrecta—
     * lanzan la <b>misma</b> excepcion con el mismo mensaje. Distinguirlos
     * permitiria averiguar que emails estan registrados probando direcciones y
     * mirando cual de los dos errores vuelve.</p>
     */
    @Transactional(readOnly = true)
    public SesionDTO autenticar(LoginRequest credenciales) {
        Usuario usuario = usuarioRepository.findByEmail(credenciales.email())
                .orElseThrow(CredencialesInvalidasException::new);

        // matches() vuelve a hashear lo recibido con la sal guardada y compara.
        // Nunca se descifra el hash almacenado, porque BCrypt no es reversible.
        if (!passwordEncoder.matches(credenciales.contrasena(), usuario.getContrasena())) {
            throw new CredencialesInvalidasException();
        }

        String token = jwtService.generar(usuario.getIdUsuario(), usuario.getRol().getTipo());
        return new SesionDTO(UsuarioDTO.desdeEntidad(usuario), token);
    }

    /**
     * Edita nombre, apellido y telefono de una cuenta ya existente.
     *
     * <p>Ni el email ni el rol se tocan aca: el email es la credencial de
     * login, y el rol nunca se auto-asigna por este ni ningun otro endpoint
     * (CONTEXTO_NEGOCIO.md §2).</p>
     */
    @Transactional
    public UsuarioDTO actualizarPerfil(Integer id, ActualizarPerfilRequest datos) {
        Usuario usuario = buscarEntidad(id);
        usuario.setNombre(datos.nombre());
        usuario.setApellido(datos.apellido());
        usuario.setTelefono(datos.telefono());
        return UsuarioDTO.desdeEntidad(usuarioRepository.save(usuario));
    }

    /**
     * Cambia la contrasena de una cuenta ya logueada, verificando primero la
     * contrasena actual (no alcanza con estar autenticado: si alguien deja la
     * sesion abierta, esto evita que cualquiera la cambie sin saberla).
     */
    @Transactional
    public void cambiarContrasena(Integer id, CambiarContrasenaRequest datos) {
        Usuario usuario = buscarEntidad(id);
        if (!passwordEncoder.matches(datos.contrasenaActual(), usuario.getContrasena())) {
            throw new CredencialesInvalidasException("La contrasena actual no es correcta");
        }
        usuario.setContrasena(passwordEncoder.encode(datos.contrasenaNueva()));
        usuarioRepository.save(usuario);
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
