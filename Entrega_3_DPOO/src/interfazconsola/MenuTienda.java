package interfazconsola;

import java.io.PrintStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import interfaz.Listas;
import modelo.*;

/** Tienda, cafeteria, historial de compras, inventario y sugerencias de productos. */
class MenuTienda extends MenuBase {

    MenuTienda(Club club, Usuario usuario, Entrada in, PrintStream out) {
        super(club, usuario, in, out);
    }

    // ---------------- compras ----------------

    void comprarTienda() {
        Map<ArticuloTienda, Integer> canasta = new LinkedHashMap<>();
        do {
            ArticuloTienda a = in.elegir("Articulos", Listas.articulos(club),
                    x -> x.getNombre() + " | " + dinero(x.getPrecio()) + " | disponibles: " + disponibles(x));
            if (a == null) {
                break;
            }
            canasta.merge(a, in.entero("Cantidad", 1, 999), Integer::sum);
        } while (in.siNo("Agregar otro articulo"));
        if (canasta.isEmpty()) {
            return;
        }
        BonoDescuento bono = elegirBono();
        String codigo = bono == null ? in.textoOpcional("Codigo de descuento de empleado") : null;
        VentaTienda v = club.comprarTienda(usuario.getCodigo(), canasta, codigo, bono);
        ok("Compra realizada. Subtotal " + dinero(v.getSubtotal()) + " | descuento " + dinero(v.getDescuento())
                + " | IVA " + dinero(v.getIva()) + " | TOTAL " + dinero(v.getTotal()) + " | puntos ganados "
                + v.getPuntosGanados());
    }

    void comprarCafeteria() {
        Socio socio = (Socio) usuario;
        Map<Producto, Integer> pedido = new LinkedHashMap<>();
        do {
            Producto p = in.elegir("Menu", Listas.productosCafeteria(club), this::describir);
            if (p == null) {
                break;
            }
            if (p instanceof Snack && !((Snack) p).getAlergenos().isEmpty()) {
                out.println("  Atencion: contiene " + String.join(", ", ((Snack) p).getAlergenos()));
            }
            pedido.merge(p, in.entero("Cantidad", 1, 99), Integer::sum);
        } while (in.siNo("Agregar otro producto"));
        if (pedido.isEmpty()) {
            return;
        }
        double propina = in.decimal("Propina en porcentaje (0 a 100)", 0, 100) / 100.0;
        BonoDescuento bono = elegirBono();
        int puntos = 0;
        if (bono == null && socio.getPuntosFidelidad() > 0) {
            puntos = in.entero("Puntos a usar (tiene " + socio.getPuntosFidelidad() + ")", 0,
                    socio.getPuntosFidelidad());
        }
        VentaCafeteria v = club.comprarCafeteria(usuario.getCodigo(), pedido, propina, puntos, bono);
        ok("Pago realizado. Subtotal " + dinero(v.getSubtotal()) + " | descuento bono " + dinero(v.getDescuento())
                + " | puntos usados " + v.getPuntosRedimidos() + " | impuesto " + dinero(v.getImpuestoConsumo())
                + " | propina " + dinero(v.getPropina()) + " | TOTAL " + dinero(v.getTotal()));
    }

    /** Ofrece usar un bono de torneo si el comprador es socio y tiene alguno. */
    private BonoDescuento elegirBono() {
        if (!(usuario instanceof Socio) || ((Socio) usuario).getBonosDisponibles().isEmpty()) {
            return null;
        }
        if (!in.siNo("Tiene bonos de torneo. Usar uno (no se acumula con otros descuentos)")) {
            return null;
        }
        return in.elegir("Bonos", ((Socio) usuario).getBonosDisponibles(), BonoDescuento::toString);
    }

    private String describir(Producto p) {
        String tipo = p instanceof Bebida ? (((Bebida) p).isCaliente() ? "bebida caliente" : "bebida fria") : "snack";
        return p.getNombre() + " | " + tipo + " | " + dinero(p.getPrecio());
    }

    private int disponibles(ArticuloTienda a) {
        for (UbicacionInventario u : club.getUbicaciones()) {
            if (u.getNombre().equalsIgnoreCase("Tienda")) {
                ExistenciaInventario e = u.buscarExistencia(a);
                return e == null ? 0 : e.getCantidad();
            }
        }
        return 0;
    }

    void historial() {
        titulo("Mis compras");
        lista(club.consultarHistorialCompras(usuario.getCodigo()), "");
        out.println("  Puntos de fidelidad: " + ((Socio) usuario).getPuntosFidelidad());
    }

    // ---------------- administrador ----------------

    void consultarInventario() {
        List<String> ubicaciones = new ArrayList<>();
        for (UbicacionInventario u : club.getUbicaciones()) {
            ubicaciones.add(u.getNombre());
        }
        String u = in.siNo("Ver solo una ubicacion") ? in.elegir("Ubicaciones", ubicaciones, s -> s) : null;
        lista(club.consultarInventario(usuario.getCodigo(), u), "");
    }

    void reabastecer() {
        ArticuloTienda a = in.elegir("Articulos", Listas.articulos(club), Producto::getNombre);
        if (a != null) {
            club.reabastecer(usuario.getCodigo(), a, in.entero("Cantidad", 1, 10000));
            ok("Tienda reabastecida");
        }
    }

    void mover() {
        Producto p = in.elegir("Productos", club.getProductos(), Producto::getNombre);
        if (p == null) {
            return;
        }
        String origen = in.texto("Ubicacion de origen");
        String destino = in.texto("Ubicacion de destino");
        club.moverArticulo(usuario.getCodigo(), p, origen, destino, in.entero("Cantidad", 1, 10000));
        ok("Articulos movidos");
    }

    void evaluarSugerencias() {
        List<SugerenciaProducto> pendientes = new ArrayList<>();
        for (SugerenciaProducto s : club.consultarSugerencias(usuario.getCodigo())) {
            if (s.getEstado() == EstadoSolicitud.PENDIENTE) {
                pendientes.add(s);
            }
        }
        SugerenciaProducto s = in.elegir("Sugerencias pendientes", pendientes, SugerenciaProducto::toString);
        if (s == null) {
            return;
        }
        if (in.siNo("Aprobar (n = rechazar)")) {
            club.aprobarSugerencia(usuario.getCodigo(), s);
            ok("Sugerencia aprobada");
        } else {
            club.rechazarSugerencia(usuario.getCodigo(), s);
            ok("Sugerencia rechazada");
        }
    }

    // ---------------- empleados ----------------

    void sugerir() {
        String nombre = in.texto("Producto sugerido");
        String descripcion = in.texto("Descripcion");
        club.sugerirProducto(usuario.getCodigo(), nombre, descripcion);
        ok("Sugerencia enviada al administrador");
    }
}
