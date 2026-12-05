package interfazconsola;

import java.io.PrintStream;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import interfaz.Listas;
import modelo.*;

/** Turnos del personal, reportes del administrador y perfil. */
class MenuPersonal extends MenuBase {

    private static final List<String> DIAS = Arrays.asList("LUNES", "MARTES", "MIERCOLES", "JUEVES", "VIERNES",
            "SABADO", "DOMINGO");

    MenuPersonal(Club club, Usuario usuario, Entrada in, PrintStream out) {
        super(club, usuario, in, out);
    }

    void perfil() {
        titulo("Mi perfil");
        out.println("  " + club.consultarPerfil(usuario));
        if (usuario instanceof Socio) {
            Socio s = (Socio) usuario;
            out.println("  Puntos de fidelidad: " + s.getPuntosFidelidad());
            out.println("  Bonos disponibles: " + s.getBonosDisponibles().size());
            for (InscripcionDisciplina i : s.getInscripciones()) {
                out.println("  " + i.getDisciplina() + ": nivel " + i.getNivel() + ", ranking " + i.getPuntajeRanking());
            }
        }
        if (usuario instanceof Empleado) {
            out.println("  Codigo de descuento: " + ((Empleado) usuario).getCodigoDescuento());
        }
    }

    // ---------------- turnos ----------------

    void misTurnos() {
        titulo("Mis turnos");
        lista(((Empleado) usuario).getTurnos(), "No tiene turnos asignados.");
    }

    void solicitarCambio() {
        Turno t = in.elegir("Mis turnos", ((Empleado) usuario).getTurnos(), Turno::toString);
        if (t == null) {
            return;
        }
        String motivo = in.texto("Motivo");
        String dia = in.elegir("Nuevo dia", DIAS, s -> s);
        if (dia != null) {
            club.solicitarCambioTurno(usuario.getCodigo(), t, motivo, dia, in.hora("Nueva hora de inicio"),
                    in.hora("Nueva hora de fin"));
            ok("Solicitud enviada");
        }
    }

    void consultarTurnos() {
        titulo("Turnos del personal");
        lista(club.consultarTurnos(usuario.getCodigo()), "No hay turnos.");
    }

    void evaluarSolicitudes() {
        List<SolicitudCambioTurno> pendientes = new ArrayList<>();
        for (SolicitudCambioTurno s : club.getSolicitudes()) {
            if (s.getEstado() == EstadoSolicitud.PENDIENTE) {
                pendientes.add(s);
            }
        }
        SolicitudCambioTurno s = in.elegir("Solicitudes pendientes", pendientes, SolicitudCambioTurno::toString);
        if (s == null) {
            return;
        }
        if (in.siNo("Aprobar (n = rechazar)")) {
            club.aprobarCambio(s);
            ok("Cambio aprobado: el turno se actualizo");
        } else {
            club.rechazarCambio(s, in.texto("Observacion"));
            ok("Solicitud rechazada");
        }
    }

    // ---------------- reportes ----------------

    void reportes() {
        List<String> tipos = Arrays.asList("Ventas por rubro", "Asistencia a entrenamientos", "Resultados de partidos",
                "Evolucion del ranking", "Historial de reservas", "Historial de partidos", "Historial de sesiones");
        String tipo = in.elegir("Reportes", tipos, s -> s);
        if (tipo == null) {
            return;
        }
        LocalDate desde = in.fecha("Desde", LocalDate.now().minusMonths(1));
        LocalDate hasta = in.fecha("Hasta", LocalDate.now());
        List<String> lineas;
        switch (tipos.indexOf(tipo)) {
            case 0: lineas = club.reporteVentas(usuario.getCodigo(), desde, hasta); break;
            case 1: lineas = club.reporteAsistencia(desde, hasta); break;
            case 2: lineas = club.reporteResultados(desde, hasta); break;
            case 3:
                Deporte d = in.elegir("Disciplina", Arrays.asList(Listas.DISCIPLINAS_INDIVIDUALES), Deporte::name);
                if (d == null) {
                    return;
                }
                lineas = club.reporteEvolucionRanking(d, desde, hasta);
                break;
            case 4: lineas = club.historialReservas(desde, hasta); break;
            case 5: lineas = club.historialPartidos(desde, hasta); break;
            default: lineas = club.historialSesiones(desde, hasta);
        }
        titulo(tipo);
        lista(lineas, "");
    }
}
