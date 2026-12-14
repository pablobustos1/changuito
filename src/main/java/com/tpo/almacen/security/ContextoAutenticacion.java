package com.tpo.almacen.security;

import com.tpo.almacen.config.CargaInicial;
import com.tpo.almacen.exception.AccesoDenegadoException;
import com.tpo.almacen.exception.SesionInvalidaException;

/**
 * Identidad de la sesion actual, para que un Controller o Service pregunte
 * "quien esta pidiendo esto" sin tener que leer el header Authorization ni
 * saber nada de JWT.
 *
 * <p>Es el reemplazo liviano de {@code SecurityContextHolder}: en vez de
 * Spring Security completo (ver pom.xml), {@link JwtAuthFilter} deja la
 * identidad del token en un {@link ThreadLocal} al principio del pedido y la
 * limpia al final. Mientras el pedido esta en curso, cualquier capa puede
 * preguntar {@link #idUsuarioActual()} o pedir {@link #exigirAdministrador()}
 * sin pasarse el usuario como parametro de metodo en metodo.</p>
 */
public final class ContextoAutenticacion {

    private static final ThreadLocal<Identidad> ACTUAL = new ThreadLocal<>();

    private ContextoAutenticacion() {
    }

    /** @param tokenPresenteYaNoValido true si llego un header Authorization
     *         pero el token esta vencido, mal firmado o mal formado — permite
     *         distinguir ese caso de "no mando ningun token" en el mensaje de
     *         {@link #exigirAutenticado()}. */
    record Identidad(Integer idUsuario, String rol, boolean tokenPresenteYaNoValido) {
    }

    static void establecer(Identidad identidad) {
        ACTUAL.set(identidad);
    }

    static void limpiar() {
        ACTUAL.remove();
    }

    /** Id del usuario autenticado, o null si no hay sesion valida. */
    public static Integer idUsuarioActual() {
        Identidad identidad = ACTUAL.get();
        return identidad != null && !identidad.tokenPresenteYaNoValido() ? identidad.idUsuario() : null;
    }

    /** Rol del usuario autenticado ("Cliente"/"Administrador"), o null. */
    public static String rolActual() {
        Identidad identidad = ACTUAL.get();
        return identidad != null && !identidad.tokenPresenteYaNoValido() ? identidad.rol() : null;
    }

    private static boolean esAdministrador() {
        return CargaInicial.ROL_ADMINISTRADOR.equalsIgnoreCase(rolActual());
    }

    /** 401 si no hay una sesion valida. Primera linea de cualquier operacion privada. */
    public static void exigirAutenticado() {
        if (idUsuarioActual() == null) {
            Identidad identidad = ACTUAL.get();
            String mensaje = identidad != null && identidad.tokenPresenteYaNoValido()
                    ? "Tu sesion venció o no es válida. Iniciá sesión de nuevo."
                    : "Esta operación requiere iniciar sesión.";
            throw new SesionInvalidaException(mensaje);
        }
    }

    /** 401/403 si no hay sesion o el rol no es Administrador. */
    public static void exigirAdministrador() {
        exigirAutenticado();
        if (!esAdministrador()) {
            throw new AccesoDenegadoException("Esta operación requiere rol Administrador");
        }
    }

    /**
     * 401/403 si no hay sesion, o si quien pide no es ni el dueno de
     * {@code idUsuarioDelRecurso} ni un Administrador.
     *
     * <p>Es la regla de todas las rutas con un {@code idUsuario} en la URL
     * (carrito, pedidos por usuario): el id del path ya no alcanza como
     * identidad por si solo (cualquiera podria escribir otro numero), pero
     * sigue sirviendo para elegir el recurso — el token es quien decide si
     * esa elección es legítima.</p>
     */
    public static void exigirPropioOAdministrador(Integer idUsuarioDelRecurso) {
        exigirAutenticado();
        if (!esAdministrador() && !idUsuarioActual().equals(idUsuarioDelRecurso)) {
            throw new AccesoDenegadoException("No podés acceder a datos de otra cuenta");
        }
    }

    /**
     * 401/403 si no hay sesion o si quien pide no es exactamente el dueno de
     * {@code idUsuarioDelRecurso} — a diferencia de
     * {@link #exigirPropioOAdministrador}, sin excepcion para Administrador.
     *
     * <p>Para operaciones estrictamente personales: confirmar una compra es
     * un acto del Cliente dueño del carrito, no algo que un Administrador
     * pueda hacer en su nombre (CONTEXTO_NEGOCIO.md §2).</p>
     */
    public static void exigirPropio(Integer idUsuarioDelRecurso) {
        exigirAutenticado();
        if (!idUsuarioActual().equals(idUsuarioDelRecurso)) {
            throw new AccesoDenegadoException("No podés acceder a datos de otra cuenta");
        }
    }
}
