package interfazconsola;

import java.io.InputStream;
import java.io.PrintStream;
import java.util.List;

import modelo.Empleado;
import modelo.Entrenador;
import modelo.Usuario;

/** Aplicacion de consola de los empleados (entrenadores y fisioterapeutas). */
public class ConsolaEmpleado extends ConsolaBase {

    public ConsolaEmpleado(String carpeta, InputStream in, PrintStream out) {
        super(carpeta, in, out);
    }

    public static void main(String[] args) {
        new ConsolaEmpleado(carpeta(args), System.in, System.out).ejecutar();
    }

    @Override
    protected String titulo() {
        return "Empleados";
    }

    @Override
    protected boolean rolPermitido(Usuario u) {
        return u instanceof Empleado;
    }

    @Override
    protected List<Opcion> menuPrincipal() {
        MenuTorneos torneos = new MenuTorneos(club, usuario, entrada, out);
        MenuDeportes deportes = new MenuDeportes(club, usuario, entrada, out);
        MenuInstalaciones instalaciones = new MenuInstalaciones(club, usuario, entrada, out);
        MenuTienda tienda = new MenuTienda(club, usuario, entrada, out);
        MenuPersonal personal = new MenuPersonal(club, usuario, entrada, out);
        MenuPracticas practicas = new MenuPracticas(club, usuario, entrada, out);

        List<Opcion> menuTorneos = opciones(
                op("Consultar torneos por estado", torneos::listar),
                op("Ver historial de un torneo", torneos::historial),
                op("Inscribirme en un torneo individual", torneos::inscribirme),
                op("Retirarme de un torneo", torneos::retirarme));
        List<Opcion> menu = opciones();

        if (usuario instanceof Entrenador) {
            menuTorneos.add(op("Inscribir equipo en un torneo", torneos::inscribirEquipo));
            menuTorneos.add(op("Retirar equipo de un torneo", torneos::retirarEquipo));
            menuTorneos.add(op("Registrar resultado de un encuentro", torneos::registrarResultado));
            menu.add(submenu("Partidos y competencias", opciones(
                    op("Ver equipos y jugadores", deportes::listarEquipos),
                    op("Registrar partido interno", deportes::registrarPartidoInterno),
                    op("Inscribir equipo en una competencia", deportes::inscribirEquipoEnCompetencia),
                    op("Registrar partido de competencia", deportes::registrarPartidoCompetencia),
                    op("Ver tabla y resultados de una competencia", deportes::verCompetencia))));
            menu.add(submenu("Entrenamientos", opciones(
                    op("Organizar sesion", instalaciones::organizarSesion),
                    op("Registrar asistencia y evaluacion", instalaciones::registrarAsistencia),
                    op("Registrar resultado de un partido de practica", practicas::registrarResultado))));
        }
        menu.add(0, submenu("Torneos internos", menuTorneos));
        menu.add(op("Consultar desempeno de un jugador", deportes::desempeno));
        menu.add(submenu("Mis turnos", opciones(
                op("Ver mis turnos", personal::misTurnos),
                op("Solicitar cambio de turno", personal::solicitarCambio))));
        menu.add(op("Sugerir un producto", tienda::sugerir));
        menu.add(op("Comprar en la tienda", tienda::comprarTienda));
        menu.add(op("Mi perfil", personal::perfil));
        return menu;
    }
}
