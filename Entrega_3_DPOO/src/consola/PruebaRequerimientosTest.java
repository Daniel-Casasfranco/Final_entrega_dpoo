package consola;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import modelo.*;

/**
 * Requerimientos del banco oficial (Proyecto 1) que no tenian una prueba propia en
 * Prueba1 a Prueba10.
 */
@DisplayName("Requerimientos del Proyecto 1 sin prueba previa")
class PruebaRequerimientosTest extends PruebaBase {

    private Equipo equipo(String nombre, int primerCodigo) {
        Equipo e = new Equipo(nombre, Deporte.FUTBOL, Categoria.MAYORES, 15);
        club.getEquipos().add(e);
        for (int i = 0; i < 7; i++) {
            int codigo = primerCodigo + i;
            club.getUsuarios().add(new Socio(codigo, "J" + codigo, nombre, "j" + codigo, "1234",
                    LocalDate.of(2000, 1, 1)));
            club.inscribirJugador(codigo, nombre, "Defensa", i + 1);
        }
        return e;
    }

    @Test
    @DisplayName("RF-31: el administrador crea y da de baja equipos")
    void crearYDarDeBajaEquipos() {
        Administrador admin = usuario(DatosBase.ADMIN);
        Equipo e = new Equipo("Nuevos", Deporte.VOLEIBOL, Categoria.SUB_17, 12);
        club.crearEquipo(admin, e);
        assertTrue(club.getEquipos().contains(e));
        assertThrows(ReglaNegocioException.class,
                () -> club.crearEquipo(admin, new Equipo("Nuevos", Deporte.VOLEIBOL, Categoria.SUB_17, 12)));
        club.darDeBajaEquipo(admin, e);
        assertFalse(club.getEquipos().contains(e));
        assertThrows(ReglaNegocioException.class, () -> club.darDeBajaEquipo(admin, e));
    }

    @Test
    @DisplayName("RF-32: el administrador crea y da de baja jugadores")
    void crearYDarDeBajaJugadores() {
        Administrador admin = usuario(DatosBase.ADMIN);
        Equipo e = equipo("Azules", 100);
        Jugador nuevo = new Jugador(500, "Nuevo", "Jugador", "nuevo", "1234", LocalDate.of(2001, 1, 1),
                "Portero", 1);
        club.crearJugador(admin, nuevo);
        assertSame(nuevo, DatosBase.usuario(club, 500));
        assertThrows(ReglaNegocioException.class, () -> club.crearJugador(admin, nuevo));

        Jugador j = e.getJugadores().get(0);
        club.darDeBajaJugador(admin, j);
        assertFalse(e.getJugadores().contains(j));
        assertEquals(6, e.getJugadores().size());
    }

    @Test
    @DisplayName("RF-04, RF-06, RF-07, RF-19: inscripcion, resultados, clasificaciones y nomina")
    void consultasDeCompetencia() {
        Equipo e = equipo("Azules", 100);
        Competencia c = new TorneoDeLosCerros("Cerros", "Org", "2026", Deporte.FUTBOL, Categoria.MAYORES, 7);
        club.agregarCompetencia(c);
        assertNull(c.buscarInscripcion(e)); // RF-04: aun no esta inscrito
        InscripcionEquipo ins = club.inscribirEquipo(DatosBase.ENTRENADOR1, e, c, e.getJugadores());
        assertSame(ins, c.buscarInscripcion(e));

        Map<String, Integer> goles = new HashMap<>();
        goles.put("goles", 2);
        Map<Jugador, Map<String, Integer>> stats = new HashMap<>();
        stats.put(e.getJugadores().get(0), goles);
        club.registrarPartidoCompeticion(DatosBase.ENTRENADOR1, ins, "Rival", "Estadio", LocalDate.now(), 2, 0, stats);

        assertEquals(1, club.consultarResultados(c).size());          // RF-06
        assertEquals(1, club.consultarClasificaciones(c).size());     // RF-07
        assertEquals(7, club.consultarNomina(ins).size());            // RF-19
    }

    @Test
    @DisplayName("RF-25: un entrenador registra el resultado de un partido de practica")
    void entrenadorRegistraPractica() {
        Socio a = usuario(DatosBase.SOCIO1);
        Socio b = usuario(DatosBase.SOCIO2);
        InscripcionDisciplina ia = new InscripcionDisciplina(a, Deporte.TENIS, Nivel.INTERMEDIO);
        InscripcionDisciplina ib = new InscripcionDisciplina(b, Deporte.TENIS, Nivel.INTERMEDIO);
        PartidoPractica p = club.programarPractica(Arrays.asList(ia, ib), Modalidad.SENCILLOS, LocalDate.now());
        Map<InscripcionDisciplina, Map<String, Integer>> datos = new HashMap<>();
        datos.put(ia, raqueta(2));
        datos.put(ib, raqueta(1));
        club.registrarPractica(p, datos);
        assertTrue(p.resuelto());
        assertEquals(1010, ia.getPuntajeRanking());
    }

    private static Map<String, Integer> raqueta(int sets) {
        Map<String, Integer> m = new HashMap<>();
        m.put("sets", sets);
        m.put("games", sets * 6);
        m.put("aces", 0);
        m.put("erroresNoForzados", 0);
        return m;
    }

    @Test
    @DisplayName("RF-34: el administrador consulta el historial de reservas, partidos y sesiones")
    void historiales() {
        CanchaTenis cancha = new CanchaTenis("T", "Tenis", false);
        club.getInstalaciones().add(cancha);
        LocalDate manana = LocalDate.now().plusDays(1);
        club.reservar(DatosBase.SOCIO1, cancha, manana, LocalTime.of(9, 0), LocalTime.of(10, 0), 2,
                Modalidad.SENCILLOS);
        List<String> reservas = club.historialReservas(LocalDate.now(), manana);
        assertEquals(1, reservas.size());
        assertTrue(reservas.get(0).contains("Sofia"));
        assertThrows(ReglaNegocioException.class,
                () -> club.historialReservas(manana.plusDays(5), manana.plusDays(6)));
        assertThrows(ReglaNegocioException.class, () -> club.historialPartidos(manana, LocalDate.now()));
    }

    @Test
    @DisplayName("RF-40 y RF-41: reportes deportivos y evolucion del ranking")
    void reportesDeportivos() {
        Equipo a = equipo("Azules", 100);
        Equipo b = equipo("Rojos", 200);
        club.registrarPartidoInterno(DatosBase.ENTRENADOR1, a, b, LocalDate.now(), 1, 0, null);
        assertEquals(1, club.reporteResultados(LocalDate.now(), LocalDate.now()).size());

        Socio s1 = usuario(DatosBase.SOCIO1);
        Socio s2 = usuario(DatosBase.SOCIO2);
        InscripcionDisciplina i1 = new InscripcionDisciplina(s1, Deporte.PADEL, Nivel.AVANZADO);
        InscripcionDisciplina i2 = new InscripcionDisciplina(s2, Deporte.PADEL, Nivel.AVANZADO);
        i1.actualizarRanking(1010, LocalDate.now());
        i2.actualizarRanking(990, LocalDate.now());
        List<String> ranking = club.reporteEvolucionRanking(Deporte.PADEL, LocalDate.now(), LocalDate.now());
        assertEquals(2, ranking.size());
        assertTrue(ranking.get(0).contains("1000 -> 1010"));
        assertThrows(ReglaNegocioException.class,
                () -> club.reporteEvolucionRanking(Deporte.TENIS, LocalDate.now(), LocalDate.now()));
    }
}
