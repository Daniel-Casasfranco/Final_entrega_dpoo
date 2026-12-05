package interfazconsola;

import java.io.InputStream;
import java.io.PrintStream;
import java.util.List;

import modelo.Administrador;
import modelo.Usuario;

/** Aplicacion de consola del administrador del club. */
public class ConsolaAdministrador extends ConsolaBase {

    public ConsolaAdministrador(String carpeta, InputStream in, PrintStream out) {
        super(carpeta, in, out);
    }

    public static void main(String[] args) {
        new ConsolaAdministrador(carpeta(args), System.in, System.out).ejecutar();
    }

    @Override
    protected String titulo() {
        return "Administrador";
    }

    @Override
    protected boolean rolPermitido(Usuario u) {
        return u instanceof Administrador;
    }

    @Override
    protected List<Opcion> menuPrincipal() {
        MenuTorneos torneos = new MenuTorneos(club, usuario, entrada, out);
        MenuDeportes deportes = new MenuDeportes(club, usuario, entrada, out);
        MenuInstalaciones instalaciones = new MenuInstalaciones(club, usuario, entrada, out);
        MenuTienda tienda = new MenuTienda(club, usuario, entrada, out);
        MenuPersonal personal = new MenuPersonal(club, usuario, entrada, out);

        return opciones(
                submenu("Torneos internos", opciones(
                        op("Consultar torneos por estado", torneos::listar),
                        op("Ver historial de un torneo", torneos::historial),
                        op("Crear torneo", torneos::crear),
                        op("Inscribir equipo", torneos::inscribirEquipo),
                        op("Retirar equipo", torneos::retirarEquipo),
                        op("Inscribir estudiante, externo u otro participante", torneos::inscribirExternos),
                        op("Retirar participante individual", torneos::retirarParticipante),
                        op("Liberar cupos preferenciales", torneos::liberarCupos),
                        op("Iniciar torneo (generar cuadro)", torneos::iniciar),
                        op("Registrar resultado de un encuentro", torneos::registrarResultado))),
                submenu("Equipos y competencias", opciones(
                        op("Ver equipos y jugadores", deportes::listarEquipos),
                        op("Crear equipo", deportes::crearEquipo),
                        op("Dar de baja un equipo", deportes::darDeBajaEquipo),
                        op("Inscribir socio en un equipo", deportes::inscribirSocioEnEquipo),
                        op("Dar de baja un jugador", deportes::darDeBajaJugador),
                        op("Crear competencia externa", deportes::crearCompetencia),
                        op("Ver tabla y resultados de una competencia", deportes::verCompetencia))),
                submenu("Instalaciones", opciones(
                        op("Ver instalaciones", instalaciones::listar),
                        op("Agregar instalacion", instalaciones::crear),
                        op("Historial de reservas", instalaciones::historialReservas))),
                submenu("Inventario y sugerencias", opciones(
                        op("Consultar inventario", tienda::consultarInventario),
                        op("Reabastecer la tienda", tienda::reabastecer),
                        op("Mover articulos entre ubicaciones", tienda::mover),
                        op("Evaluar sugerencias de productos", tienda::evaluarSugerencias))),
                submenu("Turnos del personal", opciones(
                        op("Consultar turnos", personal::consultarTurnos),
                        op("Aprobar o rechazar solicitudes de cambio", personal::evaluarSolicitudes))),
                op("Reportes e historiales", personal::reportes),
                op("Mi perfil", personal::perfil));
    }
}
