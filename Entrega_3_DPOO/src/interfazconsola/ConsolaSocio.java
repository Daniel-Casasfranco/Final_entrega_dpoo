package interfazconsola;

import java.io.InputStream;
import java.io.PrintStream;
import java.util.List;

import modelo.Socio;
import modelo.Usuario;

/** Aplicacion de consola de los socios del club. */
public class ConsolaSocio extends ConsolaBase {

    public ConsolaSocio(String carpeta, InputStream in, PrintStream out) {
        super(carpeta, in, out);
    }

    public static void main(String[] args) {
        new ConsolaSocio(carpeta(args), System.in, System.out).ejecutar();
    }

    @Override
    protected String titulo() {
        return "Socios";
    }

    @Override
    protected boolean rolPermitido(Usuario u) {
        return u instanceof Socio;
    }

    @Override
    protected List<Opcion> menuPrincipal() {
        MenuTorneos torneos = new MenuTorneos(club, usuario, entrada, out);
        MenuDeportes deportes = new MenuDeportes(club, usuario, entrada, out);
        MenuInstalaciones instalaciones = new MenuInstalaciones(club, usuario, entrada, out);
        MenuPracticas practicas = new MenuPracticas(club, usuario, entrada, out);
        MenuTienda tienda = new MenuTienda(club, usuario, entrada, out);
        MenuPersonal personal = new MenuPersonal(club, usuario, entrada, out);

        return opciones(
                submenu("Torneos internos", opciones(
                        op("Consultar torneos por estado", torneos::listar),
                        op("Ver historial de un torneo", torneos::historial),
                        op("Inscribirme (o con mi pareja de dobles)", torneos::inscribirme),
                        op("Retirarme de un torneo", torneos::retirarme),
                        op("Mis bonos de descuento", torneos::misBonos))),
                submenu("Reservas", opciones(
                        op("Reservar una cancha", instalaciones::reservar),
                        op("Mis reservas", instalaciones::misReservas))),
                submenu("Equipos", opciones(
                        op("Ver equipos", deportes::listarEquipos),
                        op("Inscribirme en un equipo", deportes::inscribirme),
                        op("Mis estadisticas y sanciones", deportes::misEstadisticas))),
                submenu("Disciplinas individuales", opciones(
                        op("Inscribirme en una disciplina", practicas::inscribirme),
                        op("Ver ranking", practicas::ranking),
                        op("Programar practica", practicas::programar),
                        op("Registrar resultado de practica", practicas::registrarResultado),
                        op("Vincular mi cuenta de entrenador", practicas::vincularEntrenador))),
                op("Mis entrenamientos", instalaciones::misEntrenamientos),
                submenu("Tienda y cafeteria", opciones(
                        op("Comprar en la tienda", tienda::comprarTienda),
                        op("Comprar en la cafeteria", tienda::comprarCafeteria),
                        op("Historial de compras", tienda::historial))),
                op("Mi perfil", personal::perfil));
    }
}
