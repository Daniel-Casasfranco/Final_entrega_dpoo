package interfazconsola;

import java.io.PrintStream;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import interfaz.Listas;
import interfaz.PanelInstalaciones;
import modelo.*;

/** Instalaciones, reservas, sesiones de entrenamiento y asistencia. */
class MenuInstalaciones extends MenuBase {

    MenuInstalaciones(Club club, Usuario usuario, Entrada in, PrintStream out) {
        super(club, usuario, in, out);
    }

    private Instalacion elegirInstalacion(boolean soloIndividuales) {
        List<Instalacion> lista = new ArrayList<>();
        for (Instalacion i : club.getInstalaciones()) {
            if (!soloIndividuales || !Torneo.esDeConjunto(i.getDisciplina())) {
                lista.add(i);
            }
        }
        return in.elegir("Instalaciones", lista,
                i -> i.getCodigo() + " " + i.getNombre() + " (" + i.getDisciplina() + (i.isTechada() ? ", techada" : "")
                        + ")");
    }

    void listar() {
        titulo("Instalaciones");
        for (Instalacion i : club.getInstalaciones()) {
            out.println("  " + i.getCodigo() + " " + i.getNombre() + " | " + i.getDisciplina() + " | reservas "
                    + i.getReservas().size() + " | sesiones " + i.getSesiones().size());
        }
    }

    void crear() {
        Deporte d = in.elegirEnum("Disciplina", Deporte.values());
        if (d == null) {
            return;
        }
        String codigo = in.texto("Codigo");
        for (Instalacion i : club.getInstalaciones()) {
            if (i.getCodigo().equalsIgnoreCase(codigo)) {
                throw new ReglaNegocioException("Ya existe una instalacion con el codigo " + codigo);
            }
        }
        String nombre = in.texto("Nombre");
        boolean techada = in.siNo("Es techada");
        club.getInstalaciones().add(PanelInstalaciones.crear(d, codigo, nombre, techada));
        club.guardar();
        ok("Instalacion agregada");
    }

    void historialReservas() {
        LocalDate desde = in.fecha("Desde", LocalDate.now().minusMonths(1));
        LocalDate hasta = in.fecha("Hasta", LocalDate.now().plusMonths(1));
        lista(club.historialReservas(desde, hasta), "");
    }

    // ---------------- socio ----------------

    void reservar() {
        Instalacion i = elegirInstalacion(true);
        if (i == null) {
            return;
        }
        LocalDate fecha = in.fecha("Fecha");
        LocalTime inicio = in.hora("Hora de inicio");
        LocalTime fin = in.hora("Hora de fin");
        Modalidad m = in.elegirEnum("Modalidad", Modalidad.values());
        if (m == null) {
            return;
        }
        club.reservar(usuario.getCodigo(), i, fecha, inicio, fin, m == Modalidad.SENCILLOS ? 2 : 4, m);
        ok("Reserva confirmada");
    }

    void misReservas() {
        titulo("Mis reservas");
        List<String> lineas = new ArrayList<>();
        for (Reserva r : club.getReservas()) {
            if (r.getSocio() == usuario) {
                lineas.add(r.getFecha() + " " + r.getHoraInicio() + "-" + r.getHoraFin() + " | "
                        + r.getInstalacion().getNombre() + " | " + r.getModalidad());
            }
        }
        lista(lineas, "No tiene reservas.");
    }

    void misEntrenamientos() {
        titulo("Mis convocatorias");
        try {
            for (Convocatoria c : club.consultarConvocatorias((Socio) usuario)) {
                SesionEntrenamiento s = c.getSesion();
                String estado = !s.haTerminado() ? "pendiente"
                        : c.getAsistencia() == null ? "sin registrar"
                                : c.getAsistencia() + (c.getNota() > 0 ? ", nota " + c.getNota() : "")
                                        + (c.getComentario() == null || c.getComentario().isEmpty() ? ""
                                                : " (" + c.getComentario() + ")");
                out.println("  " + s.getFecha() + " " + s.getHora() + " | " + s.getInstalacion().getNombre()
                        + " | " + nombre(s.getEntrenador()) + " | " + estado);
            }
        } catch (ReglaNegocioException e) {
            out.println("  " + e.getMessage());
        }
    }

    // ---------------- entrenador ----------------

    void organizarSesion() {
        Instalacion i = elegirInstalacion(false);
        if (i == null) {
            return;
        }
        LocalDate fecha = in.fecha("Fecha");
        LocalTime hora = in.hora("Hora");
        int duracion = in.entero("Duracion en minutos", 15, 600);
        List<Socio> convocados = new ArrayList<>();
        Equipo equipo = null;
        if (in.siNo("Convocar a un equipo completo")) {
            equipo = in.elegir("Equipos", club.getEquipos(), Equipo::getNombre);
            if (equipo != null) {
                for (Jugador j : equipo.getJugadores()) {
                    for (Socio s : Listas.socios(club)) {
                        if (s.getCodigo() == j.getCodigo()) {
                            convocados.add(s);
                        }
                    }
                }
            }
        }
        while (convocados.isEmpty() || in.siNo("Convocar a otro socio")) {
            Socio s = in.elegir("Socios", Listas.socios(club), Listas::nombreConCodigo);
            if (s == null) {
                break;
            }
            if (!convocados.contains(s)) {
                convocados.add(s);
            }
        }
        SesionEntrenamiento s = club.organizarSesion(usuario.getCodigo(), i, fecha, hora, duracion, convocados);
        if (equipo != null) {
            s.setEquipo(equipo);
            club.guardar();
        }
        ok("Sesion organizada con " + convocados.size() + " convocados");
    }

    void registrarAsistencia() {
        List<SesionEntrenamiento> mias = new ArrayList<>();
        for (SesionEntrenamiento s : club.getSesiones()) {
            if (s.getEntrenador() == usuario && s.haTerminado()) {
                mias.add(s);
            }
        }
        SesionEntrenamiento s = in.elegir("Mis sesiones terminadas", mias,
                x -> x.getFecha() + " " + x.getHora() + " " + x.getInstalacion().getNombre());
        if (s == null) {
            return;
        }
        for (Convocatoria c : s.getConvocatorias()) {
            out.println(nombre(c.getSocio()) + (c.getAsistencia() != null ? " (ya registrado: " + c.getAsistencia()
                    + ")" : ""));
            Asistencia a = in.elegirEnum("Asistencia (0 = omitir)", Asistencia.values());
            if (a == null) {
                continue;
            }
            int nota = a == Asistencia.FALTO ? 0 : in.entero("Nota", 1, 5);
            String comentario = in.textoOpcional("Comentario");
            club.registrarAsistencia(usuario.getCodigo(), s, c.getSocio(), a, nota, comentario);
        }
        ok("Asistencia guardada");
    }
}
