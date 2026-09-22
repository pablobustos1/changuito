package com.tpo.almacen.model;

import jakarta.persistence.*;

/**
 * Persona registrada en el sistema.
 *
 * <p>Su {@link Rol} determina que puede hacer: un Cliente compra, un
 * Administrador gestiona el catalogo y los proveedores
 * (CONTEXTO_NEGOCIO.md §2).</p>
 *
 * <p>La contrasena se persiste hasheada con BCrypt, nunca en texto plano. El
 * hash lo calcula UsuarioService con el PasswordEncoder; la entidad solo lo
 * guarda.</p>
 *
 * <p>Tabla: {@code USUARIO}</p>
 */
@Entity
@Table(name = "USUARIO")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idUsuario")
    private Integer idUsuario;

    @Column(name = "nombre", nullable = false, length = 100)
    private String nombre;

    @Column(name = "apellido", nullable = false, length = 100)
    private String apellido;

    /** Identifica al usuario para iniciar sesion. Tiene UNIQUE en la base. */
    @Column(name = "email", nullable = false, unique = true, length = 150)
    private String email;

    @Column(name = "telefono", nullable = false, length = 20)
    private String telefono;

    /**
     * Hash BCrypt de la contrasena.
     *
     * <p>El campo Java se llama {@code contrasena} sin enie: DISENO.md §2 lo
     * nombra "contrasena" con enie, pero la columna del esquema es
     * {@code contrasena} y una enie en un identificador Java, aunque el
     * lenguaje la permita, es una fuente de problemas de codificacion entre
     * sistemas operativos.</p>
     */
    @Column(name = "contrasena", nullable = false, length = 255)
    private String contrasena;

    /**
     * Rol del usuario. {@code LAZY} evita traer el rol en toda consulta de
     * usuario: se carga solo cuando alguien lo pide.
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idRol", nullable = false)
    private Rol rol;

    public Usuario() {
    }

    public Usuario(String nombre, String apellido, String email, String telefono,
                   String contrasena, Rol rol) {
        this.nombre = nombre;
        this.apellido = apellido;
        this.email = email;
        this.telefono = telefono;
        this.contrasena = contrasena;
        this.rol = rol;
    }

    public Integer getIdUsuario() { return idUsuario; }
    public void setIdUsuario(Integer idUsuario) { this.idUsuario = idUsuario; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getApellido() { return apellido; }
    public void setApellido(String apellido) { this.apellido = apellido; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }

    public String getContrasena() { return contrasena; }
    public void setContrasena(String contrasena) { this.contrasena = contrasena; }

    public Rol getRol() { return rol; }
    public void setRol(Rol rol) { this.rol = rol; }
}
