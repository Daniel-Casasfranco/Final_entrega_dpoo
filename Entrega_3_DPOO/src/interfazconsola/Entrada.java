package interfazconsola;

import java.io.InputStream;
import java.io.PrintStream;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;
import java.util.function.Function;

/**
 * Lectura validada de datos por consola. Cada metodo vuelve a preguntar hasta que la
 * entrada sea valida, asi el resto de la interfaz no tiene que revisar formatos.
 */
public class Entrada {

    private final Scanner scanner;
    private final PrintStream salida;

    public Entrada(InputStream in, PrintStream salida) {
        this.scanner = new Scanner(in, "UTF-8");
        this.salida = salida;
    }

    /** Se lanza si la entrada se acaba (por ejemplo, al probar con un archivo). */
    public static class FinDeEntrada extends RuntimeException {
        private static final long serialVersionUID = 1L;
    }

    private String linea(String pregunta) {
        salida.print(pregunta);
        try {
            return scanner.nextLine().trim();
        } catch (NoSuchElementException e) {
            throw new FinDeEntrada();
        }
    }

    public String texto(String pregunta) {
        while (true) {
            String valor = linea(pregunta + ": ");
            if (!valor.isEmpty()) {
                return valor;
            }
            salida.println("  Este dato es obligatorio.");
        }
    }

    /** Texto opcional: devuelve null si se deja vacio. */
    public String textoOpcional(String pregunta) {
        String valor = linea(pregunta + " (Enter para omitir): ");
        return valor.isEmpty() ? null : valor;
    }

    public int entero(String pregunta, int minimo, int maximo) {
        while (true) {
            String valor = linea(pregunta + " [" + minimo + "-" + maximo + "]: ");
            try {
                int n = Integer.parseInt(valor);
                if (n >= minimo && n <= maximo) {
                    return n;
                }
            } catch (NumberFormatException e) {
                // se vuelve a preguntar
            }
            salida.println("  Escriba un numero entero entre " + minimo + " y " + maximo + ".");
        }
    }

    public double decimal(String pregunta, double minimo, double maximo) {
        while (true) {
            String valor = linea(pregunta + ": ").replace(',', '.');
            try {
                double n = Double.parseDouble(valor);
                if (n >= minimo && n <= maximo) {
                    return n;
                }
            } catch (NumberFormatException e) {
                // se vuelve a preguntar
            }
            salida.println("  Escriba un numero entre " + minimo + " y " + maximo + ".");
        }
    }

    public LocalDate fecha(String pregunta) {
        while (true) {
            String valor = linea(pregunta + " (AAAA-MM-DD): ");
            try {
                return LocalDate.parse(valor);
            } catch (DateTimeParseException e) {
                salida.println("  Fecha invalida. Ejemplo: " + LocalDate.now());
            }
        }
    }

    /** Fecha con valor por defecto si se deja vacia. */
    public LocalDate fecha(String pregunta, LocalDate porDefecto) {
        while (true) {
            String valor = linea(pregunta + " (AAAA-MM-DD, Enter = " + porDefecto + "): ");
            if (valor.isEmpty()) {
                return porDefecto;
            }
            try {
                return LocalDate.parse(valor);
            } catch (DateTimeParseException e) {
                salida.println("  Fecha invalida. Ejemplo: " + LocalDate.now());
            }
        }
    }

    public LocalTime hora(String pregunta) {
        while (true) {
            String valor = linea(pregunta + " (HH:MM): ");
            try {
                return LocalTime.parse(valor.length() == 4 ? "0" + valor : valor);
            } catch (DateTimeParseException e) {
                salida.println("  Hora invalida. Ejemplo: 09:30");
            }
        }
    }

    public boolean siNo(String pregunta) {
        while (true) {
            String valor = linea(pregunta + " (s/n): ").toLowerCase();
            if (valor.equals("s") || valor.equals("si")) {
                return true;
            }
            if (valor.equals("n") || valor.equals("no")) {
                return false;
            }
            salida.println("  Responda s o n.");
        }
    }

    /**
     * Muestra una lista numerada y devuelve el elemento elegido, o null si la lista esta
     * vacia o el usuario escoge 0 (cancelar).
     */
    public <T> T elegir(String titulo, List<T> opciones, Function<T, String> texto) {
        if (opciones.isEmpty()) {
            salida.println("  (No hay " + titulo.toLowerCase() + " disponibles)");
            return null;
        }
        salida.println(titulo + ":");
        for (int i = 0; i < opciones.size(); i++) {
            salida.println("  " + (i + 1) + ". " + texto.apply(opciones.get(i)));
        }
        salida.println("  0. Cancelar");
        int n = entero("Opcion", 0, opciones.size());
        return n == 0 ? null : opciones.get(n - 1);
    }

    /** Igual que {@link #elegir} pero con los valores de un enum. */
    public <E extends Enum<E>> E elegirEnum(String titulo, E[] valores) {
        return elegir(titulo, java.util.Arrays.asList(valores), e -> e.name().replace('_', ' ').toLowerCase());
    }
}
