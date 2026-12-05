package interfazconsola;

import java.io.PrintStream;
import java.util.List;

import modelo.Club;
import modelo.Usuario;

/** Datos y utilidades que comparten los menus de cada area. */
abstract class MenuBase {

    protected final Club club;
    protected final Usuario usuario;
    protected final Entrada in;
    protected final PrintStream out;

    protected MenuBase(Club club, Usuario usuario, Entrada in, PrintStream out) {
        this.club = club;
        this.usuario = usuario;
        this.in = in;
        this.out = out;
    }

    protected void titulo(String texto) {
        out.println();
        out.println("== " + texto + " ==");
    }

    protected void lista(List<?> elementos, String vacio) {
        if (elementos.isEmpty()) {
            out.println("  " + vacio);
        }
        for (Object e : elementos) {
            out.println("  " + e);
        }
    }

    protected void ok(String mensaje) {
        out.println(">> " + mensaje);
    }

    protected static String dinero(double valor) {
        return "$" + String.format("%,.0f", valor);
    }

    protected static String nombre(Usuario u) {
        return u == null ? "" : u.getNombre() + " " + u.getApellido();
    }
}
