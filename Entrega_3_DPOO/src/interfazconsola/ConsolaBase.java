package interfazconsola;

import java.io.InputStream;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;

import interfaz.DatosDemo;
import modelo.Club;
import modelo.ReglaNegocioException;
import modelo.Usuario;
import persistencia.Persistencia;

/**
 * Base de las tres aplicaciones de consola. Carga el club automaticamente desde
 * {@code datos/club/club.dat} (si no existe, lo crea con datos de demostracion), pide
 * usuario y clave, muestra el menu del rol y guarda los cambios al salir.
 */
public abstract class ConsolaBase {

    public static final String CARPETA_DATOS = "datos/club";

    protected final Club club;
    protected final Entrada entrada;
    protected final PrintStream out;
    private final Persistencia persistencia;
    protected Usuario usuario;

    /** Una opcion del menu: un texto y la accion que ejecuta. */
    protected static class Opcion {
        final String texto;
        final Runnable accion;

        Opcion(String texto, Runnable accion) {
            this.texto = texto;
            this.accion = accion;
        }
    }

    protected ConsolaBase(String carpeta, InputStream in, PrintStream out) {
        this.out = out;
        this.entrada = new Entrada(in, out);
        this.persistencia = new Persistencia(carpeta);
        boolean existia = persistencia.existe();
        this.club = persistencia.cargar();
        if (!existia) {
            club.setPersistencia(null);
            DatosDemo.cargar(club);
            club.setPersistencia(persistencia);
            club.guardar();
            out.println("(Se crearon datos de demostracion en " + carpeta + ")");
        }
    }

    /** Titulo de la aplicacion. */
    protected abstract String titulo();

    /** Indica si el usuario autenticado puede usar esta aplicacion. */
    protected abstract boolean rolPermitido(Usuario u);

    /** Opciones del menu principal para el usuario autenticado. */
    protected abstract List<Opcion> menuPrincipal();

    public void ejecutar() {
        out.println("==================================================");
        out.println(" Club Deportivo Seneca - " + titulo());
        out.println("==================================================");
        try {
            if (!autenticar()) {
                return;
            }
            menu("MENU PRINCIPAL", menuPrincipal());
        } catch (Entrada.FinDeEntrada e) {
            out.println();
            out.println("(Fin de la entrada)");
        } finally {
            club.guardar();
            out.println("Cambios guardados. Hasta pronto.");
        }
    }

    private boolean autenticar() {
        for (int intento = 1; intento <= 3; intento++) {
            String login = entrada.texto("Usuario");
            String clave = entrada.texto("Clave");
            Usuario u = club.iniciarSesion(login, clave);
            if (u == null) {
                out.println("Usuario o clave incorrectos.");
            } else if (!rolPermitido(u)) {
                out.println("Este usuario no puede usar la aplicacion de " + titulo().toLowerCase() + ".");
            } else {
                usuario = u;
                out.println("Bienvenido(a), " + u.getNombre() + " " + u.getApellido() + ".");
                return true;
            }
        }
        out.println("Demasiados intentos fallidos.");
        return false;
    }

    /** Muestra un menu hasta que el usuario elija 0. */
    protected void menu(String titulo, List<Opcion> opciones) {
        while (true) {
            out.println();
            out.println("--- " + titulo + " ---");
            for (int i = 0; i < opciones.size(); i++) {
                out.println((i + 1) + ". " + opciones.get(i).texto);
            }
            out.println("0. " + (titulo.equals("MENU PRINCIPAL") ? "Salir" : "Volver"));
            int n = entrada.entero("Opcion", 0, opciones.size());
            if (n == 0) {
                return;
            }
            accion(opciones.get(n - 1).accion);
        }
    }

    /** Ejecuta una accion y muestra el motivo si una regla de negocio la rechaza. */
    protected void accion(Runnable r) {
        try {
            r.run();
        } catch (ReglaNegocioException | IllegalArgumentException | IllegalStateException e) {
            out.println(">> No se pudo completar: " + e.getMessage());
        }
    }

    protected static List<Opcion> opciones(Opcion... ops) {
        List<Opcion> lista = new ArrayList<>();
        for (Opcion o : ops) {
            lista.add(o);
        }
        return lista;
    }

    protected static Opcion op(String texto, Runnable accion) {
        return new Opcion(texto, accion);
    }

    protected Opcion submenu(String texto, List<Opcion> opciones) {
        return new Opcion(texto, () -> menu(texto.toUpperCase(), opciones));
    }

    /** Carpeta de datos: el primer argumento del programa o la carpeta por defecto. */
    protected static String carpeta(String[] args) {
        return args.length > 0 ? args[0] : CARPETA_DATOS;
    }
}
