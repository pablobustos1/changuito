package com.tpo.almacen.console;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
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

    private static final String LINEA = "=".repeat(64);
    private final Scanner scanner = new Scanner(System.in);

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
        scanner.nextLine();
    }

    // ------------------------------------------------------------- ENTRADA

    public String leerTexto(String etiqueta) {
        System.out.print(etiqueta + ": ");
        return scanner.nextLine().trim();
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

    public boolean confirmar(String pregunta) {
        String respuesta = leerTexto(pregunta + " (s/n)").toLowerCase();
        return respuesta.startsWith("s");
    }

    /** Formatea un importe como precio, para que las columnas queden alineadas. */
    public String plata(BigDecimal monto) {
        return monto == null ? "-" : String.format("$ %,.2f", monto);
    }
}
