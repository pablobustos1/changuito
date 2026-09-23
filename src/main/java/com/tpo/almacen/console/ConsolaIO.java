package com.tpo.almacen.console;

import jakarta.validation.Validator;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.NoSuchElementException;
import java.util.Scanner;

/**
 * Lectura de teclado y salida con formato.
 *
 * <p>Existe para que los menus no repitan el manejo de entrada invalida. Los
 * metodos {@code leerEntero} y {@code leerDecimal} vuelven a preguntar hasta que
 * el valor sea valido, en vez de dejar que un {@code NumberFormatException}
 * tumbe el programa porque alguien escribio una letra donde iba un numero.</p>
 */
@Component
@Profile("consola")
public class ConsolaIO {

    /** Lo que se escribe para abandonar una carga de datos a medio completar. */
    public static final String CANCELAR = "0";

    private static final String LINEA = "=".repeat(64);
    private final Scanner scanner = new Scanner(System.in);

    /**
     * El mismo validador que usa la API.
     *
     * <p>Sin esto, el menu construia los DTO de entrada y llamaba al Service
     * directo, salteandose las anotaciones de Bean Validation: la API rechazaba
     * un email sin arroba y la consola lo aceptaba. Las reglas viven en un solo
     * lugar —el record de {@code dto/request}— y los dos clientes las
     * consultan.</p>
     */
    private final Validator validator;

    public ConsolaIO(Validator validator) {
        this.validator = validator;
    }

    // ------------------------------------------------------------- SALIDA

    public void print(String texto) {
        System.out.println(texto);
    }

    public void printf(String formato, Object... args) {
        System.out.printf(formato + "%n", args);
    }

    public void titulo(String texto) {
        System.out.println();
        System.out.println(LINEA);
        System.out.println("  " + texto.toUpperCase());
        System.out.println(LINEA);
    }

    public void separador() {
        System.out.println("-".repeat(64));
    }

    public void exito(String texto) {
        System.out.println("[OK] " + texto);
    }

    public void error(String texto) {
        System.out.println("[ERROR] " + texto);
    }

    public void aviso(String texto) {
        System.out.println("[!] " + texto);
    }

    public void enter() {
        System.out.print("\nEnter para continuar...");
        siguienteLinea();
    }

    // ------------------------------------------------------------- ENTRADA

    public String leerTexto(String etiqueta) {
        System.out.print(etiqueta + ": ");
        return siguienteLinea().trim();
    }

    /**
     * Lee una linea tolerando el cierre de la entrada estandar.
     *
     * <p>Si se cierra —con Ctrl+D, o porque un guion de prueba se quedo sin
     * lineas—, {@code Scanner.nextLine()} lanza
     * {@link NoSuchElementException}. Sin este control la aplicacion terminaba
     * con un stack trace en pantalla en vez de despedirse.</p>
     */
    private String siguienteLinea() {
        try {
            return scanner.nextLine();
        } catch (NoSuchElementException e) {
            System.out.println();
            titulo("Entrada cerrada - hasta luego");
            System.exit(0);
            return "";
        }
    }

    /** Lee texto exigiendo que no quede vacio. */
    public String leerTextoObligatorio(String etiqueta) {
        while (true) {
            String valor = leerTexto(etiqueta);
            if (!valor.isBlank()) {
                return valor;
            }
            error("Este dato no puede quedar vacio.");
        }
    }

    /** Lee un entero, insistiendo hasta que sea valido. */
    public int leerEntero(String etiqueta) {
        while (true) {
            try {
                return Integer.parseInt(leerTexto(etiqueta));
            } catch (NumberFormatException e) {
                error("Tiene que ser un numero entero.");
            }
        }
    }

    /** Lee un entero dentro de un rango. */
    public int leerEntero(String etiqueta, int minimo, int maximo) {
        while (true) {
            int valor = leerEntero(etiqueta);
            if (valor >= minimo && valor <= maximo) {
                return valor;
            }
            error("Tiene que estar entre " + minimo + " y " + maximo + ".");
        }
    }

    /** Lee un importe. Acepta coma o punto como separador decimal. */
    public BigDecimal leerDecimal(String etiqueta) {
        while (true) {
            try {
                return new BigDecimal(leerTexto(etiqueta).replace(',', '.'));
            } catch (NumberFormatException e) {
                error("Tiene que ser un numero. Ejemplo: 1250.50");
            }
        }
    }

    // ------------------------------------------------- ENTRADA VALIDADA

    /**
     * Valida un valor suelto contra las anotaciones de una propiedad.
     *
     * @return el mensaje del primer incumplimiento, o {@code null} si es valido
     */
    public String validar(Class<?> clase, String propiedad, Object valor) {
        var violaciones = validator.validateValue(clase, propiedad, valor);
        return violaciones.isEmpty() ? null : violaciones.iterator().next().getMessage();
    }

    /**
     * Pide un texto hasta que cumpla las reglas de esa propiedad.
     *
     * <p>Reintenta <b>sobre el mismo campo</b>: escribir un email invalido no
     * obliga a recomenzar la carga entera. Escribiendo {@code 0} se abandona.</p>
     *
     * @return el valor valido, o {@code null} si se cancelo
     */
    public String leerValidado(Class<?> clase, String propiedad, String etiqueta) {
        while (true) {
            String valor = leerTexto(etiqueta + " (" + CANCELAR + " para cancelar)");
            if (CANCELAR.equals(valor)) {
                return null;
            }
            String problema = validar(clase, propiedad, valor);
            if (problema == null) {
                return valor;
            }
            error(problema);
        }
    }

    /** Version numerica de {@link #leerValidado}, para importes. */
    public BigDecimal leerDecimalValidado(Class<?> clase, String propiedad, String etiqueta) {
        while (true) {
            BigDecimal valor = leerDecimal(etiqueta);
            String problema = validar(clase, propiedad, valor);
            if (problema == null) {
                return valor;
            }
            error(problema);
        }
    }

    /** Version entera de {@link #leerValidado}. */
    public Integer leerEnteroValidado(Class<?> clase, String propiedad, String etiqueta) {
        while (true) {
            int valor = leerEntero(etiqueta);
            String problema = validar(clase, propiedad, valor);
            if (problema == null) {
                return valor;
            }
            error(problema);
        }
    }

    public boolean confirmar(String pregunta) {
        String respuesta = leerTexto(pregunta + " (s/n)").toLowerCase();
        return respuesta.startsWith("s");
    }

    /** Formatea un importe como precio, para que las columnas queden alineadas. */
    public String plata(BigDecimal monto) {
        return monto == null ? "-" : String.format("$ %,.2f", monto);
    }
}
