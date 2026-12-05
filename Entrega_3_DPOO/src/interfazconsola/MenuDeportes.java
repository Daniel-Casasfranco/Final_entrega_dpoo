package interfazconsola;

import java.io.PrintStream;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import interfaz.Listas;
import interfaz.TablaEstadisticas;
import modelo.*;

/** Equipos, competencias, partidos, estadisticas y sanciones. */
class MenuDeportes extends MenuBase {

    MenuDeportes(Club club, Usuario usuario, Entrada in, PrintStream out) {
        super(club, usuario, in, out);
    }

    private Equipo elegirEquipo() {
        return in.elegir("Equipos", club.getEquipos(),
                e -> e.getNombre() + " (" + e.getDeporte() + ", " + e.getCategoria() + ", "
                        + e.getJugadores().size() + "/" + e.getCupoMaximo() + ")");
    }

    void listarEquipos() {
        titulo("Equipos");
        Equipo e = elegirEquipo();
        if (e == null) {
            return;
        }
        out.println("  Jugadores de " + e.getNombre() + ":");
        for (Jugador j : e.getJugadores()) {
            out.println("   - " + j.getCodigo() + " " + nombre(j) + " | " + j.getPosicion() + " #"
                    + j.getNumeroCamiseta() + (j.estaSuspendido() ? " | SUSPENDIDO" : ""));
        }
    }

    // ---------------- administrador ----------------

    void crearEquipo() {
        String nombre = in.texto("Nombre del equipo");
        Deporte d = in.elegir("Deporte", Arrays.asList(Listas.DEPORTES_CONJUNTO), Deporte::name);
        Categoria c = in.elegirEnum("Categoria", Categoria.values());
        if (d == null || c == null) {
            return;
        }
        int cupo = in.entero("Cupo maximo de jugadores", 1, 40);
        club.crearEquipo((Administrador) usuario, new Equipo(nombre, d, c, cupo));
        ok("Equipo creado");
    }

    void darDeBajaEquipo() {
        Equipo e = elegirEquipo();
        if (e != null && in.siNo("Confirma dar de baja a " + e.getNombre())) {
            club.darDeBajaEquipo((Administrador) usuario, e);
            ok("Equipo dado de baja");
        }
    }

    void inscribirSocioEnEquipo() {
        Socio s = in.elegir("Socios", Listas.socios(club), Listas::nombreConCodigo);
        if (s != null) {
            inscribir(s.getCodigo());
        }
    }

    void darDeBajaJugador() {
        Equipo e = elegirEquipo();
        if (e == null) {
            return;
        }
        Jugador j = in.elegir("Jugadores", e.getJugadores(), Listas::nombreConCodigo);
        if (j != null) {
            club.darDeBajaJugador((Administrador) usuario, j);
            ok("Jugador dado de baja de todos sus equipos");
        }
    }

    void crearCompetencia() {
        boolean ascun = in.siNo("Es una competencia ASCUN (n = Torneo de los Cerros)");
        String nombre = in.texto("Nombre");
        String organizador = in.texto("Entidad organizadora");
        String temporada = in.texto("Temporada");
        Deporte d = in.elegir("Deporte", Arrays.asList(Listas.DEPORTES_CONJUNTO), Deporte::name);
        Categoria c = in.elegirEnum("Categoria", Categoria.values());
        if (d == null || c == null) {
            return;
        }
        int nomina = in.entero("Nomina minima", 1, 40);
        club.agregarCompetencia(ascun ? new ASCUN(nombre, organizador, temporada, d, c, nomina)
                : new TorneoDeLosCerros(nombre, organizador, temporada, d, c, nomina));
        ok("Competencia creada");
    }

    void verCompetencia() {
        Competencia c = in.elegir("Competencias", club.getCompetencias(), Competencia::getNombre);
        if (c == null) {
            return;
        }
        titulo("Tabla de posiciones - " + c.getNombre());
        int puesto = 1;
        for (InscripcionEquipo i : club.consultarTablaPosiciones(c)) {
            out.println("  " + puesto++ + ". " + i.getEquipo().getNombre() + " | G " + i.getGanados() + " E "
                    + i.getEmpatados() + " P " + i.getPerdidos() + " | " + i.getPuntos() + " pts");
        }
        out.println("  Resultados:");
        for (PartidoCompeticion p : club.consultarResultados(c)) {
            out.println("   " + p.getFecha() + " " + p.getEquipo1().getNombre() + " " + p.getMarcadorEquipo1()
                    + " - " + p.getMarcadorEquipo2() + " " + p.getInstitucionRival());
        }
    }

    // ---------------- entrenador ----------------

    void inscribirEquipoEnCompetencia() {
        Competencia c = in.elegir("Competencias", club.getCompetencias(), Competencia::getNombre);
        Equipo e = c == null ? null : elegirEquipo();
        if (e != null) {
            InscripcionEquipo ins = club.inscribirEquipo(usuario.getCodigo(), e, c, e.getJugadores());
            ok("Equipo inscrito con " + ins.getNomina().size() + " jugadores en la nomina");
        }
    }

    void registrarPartidoCompetencia() {
        Competencia c = in.elegir("Competencias", club.getCompetencias(), Competencia::getNombre);
        if (c == null) {
            return;
        }
        InscripcionEquipo ins = in.elegir("Equipos inscritos", c.getInscripciones(), i -> i.getEquipo().getNombre());
        if (ins == null) {
            return;
        }
        String rival = in.texto("Institucion rival");
        String escenario = in.texto("Escenario");
        LocalDate fecha = in.fecha("Fecha", LocalDate.now());
        int propio = in.entero("Marcador propio", 0, 999);
        int contrario = in.entero("Marcador rival", 0, 999);
        List<Jugador> nomina = new ArrayList<>();
        for (JugadorNomina jn : ins.getNomina()) {
            nomina.add(jn.getJugador());
        }
        club.registrarPartidoCompeticion(usuario.getCodigo(), ins, rival, escenario, fecha, propio, contrario,
                leerEstadisticas(ins.getEquipo().getDeporte(), nomina));
        ok("Partido registrado");
    }

    void registrarPartidoInterno() {
        out.println("Equipo local:");
        Equipo local = elegirEquipo();
        out.println("Equipo visitante:");
        Equipo visitante = local == null ? null : elegirEquipo();
        if (visitante == null) {
            return;
        }
        LocalDate fecha = in.fecha("Fecha", LocalDate.now());
        int a = in.entero("Marcador " + local.getNombre(), 0, 999);
        int b = in.entero("Marcador " + visitante.getNombre(), 0, 999);
        List<Jugador> jugadores = new ArrayList<>(local.getJugadores());
        jugadores.addAll(visitante.getJugadores());
        club.registrarPartidoInterno(usuario.getCodigo(), local, visitante, fecha, a, b,
                leerEstadisticas(local.getDeporte(), jugadores));
        ok("Partido registrado (las tarjetas generan sanciones automaticamente)");
    }

    /** Pide las estadisticas jugador por jugador; solo de quienes el usuario elija. */
    private Map<Jugador, Map<String, Integer>> leerEstadisticas(Deporte deporte, List<Jugador> jugadores) {
        Map<Jugador, Map<String, Integer>> datos = new LinkedHashMap<>();
        while (in.siNo("Registrar estadisticas de un jugador")) {
            Jugador j = in.elegir("Jugadores", jugadores, Listas::nombreConCodigo);
            if (j == null) {
                continue;
            }
            Map<String, Integer> valores = new HashMap<>();
            for (String clave : TablaEstadisticas.claves(deporte)) {
                valores.put(clave, in.entero(clave, 0, 999));
            }
            datos.put(j, valores);
        }
        return datos;
    }

    // ---------------- socio ----------------

    void inscribirme() {
        inscribir(usuario.getCodigo());
    }

    private void inscribir(int codigoSocio) {
        Equipo e = elegirEquipo();
        if (e == null) {
            return;
        }
        String posicion = in.texto("Posicion");
        int camiseta = in.entero("Numero de camiseta", 0, 99);
        club.inscribirJugador(codigoSocio, e.getNombre(), posicion, camiseta);
        ok("Inscrito en " + e.getNombre());
    }

    void misEstadisticas() {
        verDesempeno((Socio) usuario, false);
    }

    // ---------------- empleados ----------------

    void desempeno() {
        Socio s = in.elegir("Socios", Listas.socios(club), Listas::nombreConCodigo);
        if (s != null) {
            verDesempeno(s, true);
        }
    }

    private void verDesempeno(Socio s, boolean conEntrenamientos) {
        titulo("Desempeno de " + nombre(s));
        if (conEntrenamientos) {
            try {
                for (Convocatoria c : club.consultarDesempenoJugador(usuario.getCodigo(), s)) {
                    out.println("  Entrenamiento " + c.getSesion().getFecha() + ": " + c.getAsistencia()
                            + (c.getNota() > 0 ? " | nota " + c.getNota() : ""));
                }
            } catch (ReglaNegocioException e) {
                out.println("  " + e.getMessage());
            }
        }
        Jugador j = Listas.jugadorDe(s);
        if (j == null) {
            out.println("  No juega en equipos.");
            return;
        }
        out.println("  Estadisticas en partidos:");
        lista(club.consultarEstadisticas(j), "(ninguna)");
        out.println("  Sanciones:");
        for (Sancion san : club.consultarSancion(j)) {
            out.println("   " + san.getFecha() + " " + san.getTipo() + " " + san.getEstado());
        }
        out.println("  Estado: " + (j.estaSuspendido() ? "SUSPENDIDO" : "habilitado"));
    }
}
