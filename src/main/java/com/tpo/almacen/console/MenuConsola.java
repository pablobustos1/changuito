package com.tpo.almacen.console;

import com.tpo.almacen.config.CargaInicial;
import com.tpo.almacen.dto.UsuarioDTO;
import com.tpo.almacen.dto.request.LoginRequest;
import com.tpo.almacen.dto.request.UsuarioRegistroRequest;
import com.tpo.almacen.exception.CredencialesInvalidasException;
import com.tpo.almacen.exception.ReglaNegocioException;
import com.tpo.almacen.service.UsuarioService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * Punto de entrada del menu de consola: registro, login y derivacion al menu que
 * corresponde segun el rol.
 *
 * <p>Se ejecuta como {@code CommandLineRunner} despues de que el contexto esta
 * levantado, con {@code @Order} alto para que corran antes las cargas de datos.
 * Bloquea el hilo principal esperando teclado, pero el servidor web sigue
 * atendiendo en sus propios hilos: se pueden usar el menu y Postman <b>al mismo
 * tiempo</b>, contra la misma base y los mismos Services.</p>
 */
@Component
@Profile("consola")
@Order(100)
public class MenuConsola implements CommandLineRunner {

    private final ConsolaIO io;
    private final UsuarioService usuarioService;
    private final MenuCliente menuCliente;
    private final MenuAdministrador menuAdministrador;
    private final Environment environment;

    public MenuConsola(ConsolaIO io, UsuarioService usuarioService, MenuCliente menuCliente,
                       MenuAdministrador menuAdministrador, Environment environment) {
        this.io = io;
        this.usuarioService = usuarioService;
        this.menuCliente = menuCliente;
        this.menuAdministrador = menuAdministrador;
        this.environment = environment;
    }

    @Override
    public void run(String... args) {
        bienvenida();

        boolean seguir = true;
        while (seguir) {
            io.titulo("Changuito - Almacen");
            io.print("  1. Iniciar sesion");
            io.print("  2. Registrarme como cliente");
            io.print("  0. Salir");
            io.separador();

            switch (io.leerEntero("Opcion", 0, 2)) {
                case 1 -> iniciarSesion();
                case 2 -> registrarse();
                case 0 -> seguir = false;
                default -> { }
            }
        }

        io.titulo("Hasta luego");
        // El menu es el hilo principal; al terminar, se cierra la aplicacion
        // entera, servidor web incluido.
        System.exit(0);
    }

    private void bienvenida() {
        io.titulo("Sistema de almacen");
        io.print("  Back-end del TPO de Aplicaciones Interactivas.");
        io.print("  El servidor REST tambien esta levantado en http://localhost:"
                + environment.getProperty("server.port", "8080"));
        io.print("  Documentacion de la API: http://localhost:"
                + environment.getProperty("server.port", "8080") + "/docs");

        if (environment.matchesProfiles("demo")) {
            io.print("");
            io.print("  Usuarios de demostracion (perfil 'demo'):");
            io.print("    Cliente:       cliente@changuito.com / changuito123");
            io.print("    Administrador: admin@changuito.com   / changuito123");
        }
    }

    private void iniciarSesion() {
        io.titulo("Iniciar sesion");
        String email = io.leerTextoObligatorio("Email");
        String contrasena = io.leerTextoObligatorio("Contrasena");

        try {
            // La consola corre en el mismo proceso y no pasa por HTTP, asi que
            // no usa el token de la SesionDTO (no hay JwtAuthFilter de por
            // medio aca): solo le interesan los datos del usuario para elegir
            // el menu.
            UsuarioDTO usuario = usuarioService.autenticar(new LoginRequest(email, contrasena)).usuario();
            io.exito("Bienvenido, " + usuario.nombre() + ". Rol: " + usuario.rol() + ".");

            // El rol decide el menu. Es la misma distincion que hace
            // CONTEXTO_NEGOCIO.md §2: el cliente compra, el administrador opera.
            if (CargaInicial.ROL_ADMINISTRADOR.equalsIgnoreCase(usuario.rol())) {
                menuAdministrador.mostrar(usuario);
            } else {
                menuCliente.mostrar(usuario);
            }
        } catch (CredencialesInvalidasException e) {
            // La misma excepcion que la API traduce a un 401.
            io.error(e.getMessage());
            io.enter();
        }
    }

    /**
     * Registro con validacion campo por campo.
     *
     * <p>Cada dato se pide hasta que cumple las anotaciones de
     * {@link UsuarioRegistroRequest} — las <b>mismas</b> que aplica la API. Si
     * el email no tiene arroba o el telefono no tiene diez digitos, se vuelve a
     * pedir ese campo, no toda la carga.</p>
     *
     * <p>Escribiendo {@code 0} en cualquier momento se abandona el registro y
     * se vuelve al menu.</p>
     */
    private void registrarse() {
        io.titulo("Registro");
        io.print("  El registro siempre crea una cuenta de Cliente.");
        io.print("  Escribi 0 en cualquier campo para cancelar.");
        io.separador();

        Class<UsuarioRegistroRequest> f = UsuarioRegistroRequest.class;

        String nombre = io.leerValidado(f, "nombre", "Nombre");
        if (nombre == null) { cancelado(); return; }

        String apellido = io.leerValidado(f, "apellido", "Apellido");
        if (apellido == null) { cancelado(); return; }

        String email = io.leerValidado(f, "email", "Email");
        if (email == null) { cancelado(); return; }

        String telefono = io.leerValidado(f, "telefono", "Telefono (10 digitos)");
        if (telefono == null) { cancelado(); return; }

        String contrasena = io.leerValidado(f, "contrasena", "Contrasena (minimo 6 caracteres)");
        if (contrasena == null) { cancelado(); return; }

        try {
            UsuarioDTO creado = usuarioService.registrar(new UsuarioRegistroRequest(
                    nombre, apellido, email, telefono, contrasena));
            io.exito("Cuenta creada para " + creado.email() + ". Ya podes iniciar sesion.");
        } catch (ReglaNegocioException e) {
            // Email ya registrado: es una regla de negocio, no de formato, y por
            // eso la detecta el Service y no las anotaciones.
            io.error(e.getMessage());
        }
        io.enter();
    }

    private void cancelado() {
        io.aviso("Registro cancelado.");
        io.enter();
    }

}
