package consola;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import modelo.*;

/**
 * Pruebas de los torneos internos (Proyecto 2). Cada clase anidada corresponde a un
 * requerimiento funcional nuevo (RF-T1 a RF-T12).
 */
@DisplayName("Torneos internos (Proyecto 2)")
class PruebaTorneosTest extends PruebaBase {

    private static final int ADMIN = DatosBase.ADMIN;
    private LocalDate enUnMes;

    @BeforeEach
    void preparar() {
        enUnMes = LocalDate.now().plusMonths(1);
    }

    // ------------------------------------------------------------------
    // Ayudas
    // ------------------------------------------------------------------

    private Torneo torneoTenis(TipoTorneo tipo, Modalidad modalidad, int cupos) {
        return club.crearTorneo(ADMIN, "Copa de tenis", tipo, Deporte.TENIS, null, Nivel.INTERMEDIO, modalidad,
                cupos, enUnMes, tipo == TipoTorneo.COMPETITIVO ? 20000 : 0);
    }

    /** Crea un socio inscrito en tenis con el nivel y puntaje dados. */
    private Socio socioTenista(int codigo, Nivel nivel, int victorias) {
        Socio s = new Socio(codigo, "Tenista" + codigo, "Prueba", "t" + codigo, "1234", LocalDate.of(2000, 1, 1));
        club.getUsuarios().add(s);
        InscripcionDisciplina ins = new InscripcionDisciplina(s, Deporte.TENIS, nivel);
        for (int i = 0; i < victorias; i++) {
            ins.actualizarRanking(ins.getPuntajeRanking() + 10, LocalDate.now());
        }
        return s;
    }

    private Equipo equipoFutbol(String nombre, int primerCodigo) {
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

    private void jugarTodo(Torneo t) {
        while (!t.getEncuentrosPendientes().isEmpty()) {
            EncuentroTorneo e = t.getEncuentrosPendientes().get(0);
            club.registrarResultadoTorneo(ADMIN, t, e, 2, 1); // siempre gana el local
        }
    }

    private static Participante estudiante(String doc) {
        return Participante.estudiante("Estudiante " + doc, doc);
    }

    // ------------------------------------------------------------------

    @Nested
    @DisplayName("RF-T1: crear torneos")
    class CrearTorneo {

        @Test
        @DisplayName("El administrador crea torneos recreativos y competitivos simultaneos")
        void crearVarios() {
            Torneo a = torneoTenis(TipoTorneo.RECREATIVO, Modalidad.SENCILLOS, 8);
            Torneo b = club.crearTorneo(ADMIN, "Mini futbol", TipoTorneo.COMPETITIVO, Deporte.FUTBOL,
                    Categoria.MAYORES, null, null, 4, enUnMes, 50000);
            assertEquals(2, club.getTorneos().size());
            assertNotEquals(a.getId(), b.getId());
            assertEquals(EstadoTorneo.INSCRIPCIONES_ABIERTAS, a.getEstado());
            assertTrue(b.esDeConjunto());
        }

        @Test
        @DisplayName("Solo el administrador crea torneos y los datos deben ser coherentes")
        void validaciones() {
            assertThrows(ReglaNegocioException.class, () -> club.crearTorneo(DatosBase.SOCIO1, "X",
                    TipoTorneo.RECREATIVO, Deporte.TENIS, null, Nivel.AVANZADO, Modalidad.SENCILLOS, 8, enUnMes, 0));
            // competitivo sin tarifa
            assertThrows(ReglaNegocioException.class, () -> club.crearTorneo(ADMIN, "X", TipoTorneo.COMPETITIVO,
                    Deporte.TENIS, null, Nivel.AVANZADO, Modalidad.SENCILLOS, 8, enUnMes, 0));
            // recreativo con tarifa
            assertThrows(ReglaNegocioException.class, () -> club.crearTorneo(ADMIN, "X", TipoTorneo.RECREATIVO,
                    Deporte.TENIS, null, Nivel.AVANZADO, Modalidad.SENCILLOS, 8, enUnMes, 1000));
            // conjunto sin categoria
            assertThrows(ReglaNegocioException.class, () -> club.crearTorneo(ADMIN, "X", TipoTorneo.RECREATIVO,
                    Deporte.FUTBOL, null, null, null, 8, enUnMes, 0));
            // individual sin nivel
            assertThrows(ReglaNegocioException.class, () -> club.crearTorneo(ADMIN, "X", TipoTorneo.RECREATIVO,
                    Deporte.PADEL, null, null, Modalidad.DOBLES, 8, enUnMes, 0));
            // fecha pasada y cupos insuficientes
            assertThrows(ReglaNegocioException.class, () -> club.crearTorneo(ADMIN, "X", TipoTorneo.RECREATIVO,
                    Deporte.TENIS, null, Nivel.AVANZADO, Modalidad.SENCILLOS, 8, LocalDate.now().minusDays(1), 0));
            assertThrows(ReglaNegocioException.class, () -> club.crearTorneo(ADMIN, "X", TipoTorneo.RECREATIVO,
                    Deporte.TENIS, null, Nivel.AVANZADO, Modalidad.SENCILLOS, 1, enUnMes, 0));
            assertTrue(club.getTorneos().isEmpty());
        }
    }

    @Nested
    @DisplayName("RF-T2: inscribir equipos en torneos de conjunto")
    class InscribirEquipo {

        @Test
        @DisplayName("Un entrenador inscribe un equipo del deporte y la categoria del torneo")
        void inscribir() {
            Equipo azules = equipoFutbol("Azules", 100);
            Torneo t = club.crearTorneo(ADMIN, "Mini futbol", TipoTorneo.RECREATIVO, Deporte.FUTBOL,
                    Categoria.MAYORES, null, null, 4, enUnMes, 0);
            InscripcionTorneoEquipo ins = club.inscribirEquipoEnTorneo(DatosBase.ENTRENADOR1, t, azules);
            assertEquals("Azules", ins.getNombre());
            assertEquals(1, t.getInscripciones().size());
        }

        @Test
        @DisplayName("Se rechazan equipos repetidos, de otra categoria o incompletos, y jugadores sueltos")
        void rechazos() {
            Equipo azules = equipoFutbol("Azules", 100);
            Equipo sub15 = new Equipo("Sub15", Deporte.FUTBOL, Categoria.SUB_15, 15);
            club.getEquipos().add(sub15);
            Equipo incompleto = new Equipo("Incompleto", Deporte.FUTBOL, Categoria.MAYORES, 15);
            club.getEquipos().add(incompleto);
            Torneo t = club.crearTorneo(ADMIN, "Mini futbol", TipoTorneo.RECREATIVO, Deporte.FUTBOL,
                    Categoria.MAYORES, null, null, 4, enUnMes, 0);
            club.inscribirEquipoEnTorneo(DatosBase.ENTRENADOR1, t, azules);

            assertThrows(ReglaNegocioException.class, () -> club.inscribirEquipoEnTorneo(DatosBase.ENTRENADOR1, t, azules));
            assertThrows(ReglaNegocioException.class, () -> club.inscribirEquipoEnTorneo(DatosBase.ENTRENADOR1, t, sub15));
            assertThrows(ReglaNegocioException.class,
                    () -> club.inscribirEquipoEnTorneo(DatosBase.ENTRENADOR1, t, incompleto));
            assertThrows(ReglaNegocioException.class, () -> club.inscribirEquipoEnTorneo(DatosBase.SOCIO1, t, azules));
            assertThrows(ReglaNegocioException.class, () -> club.inscribirseEnTorneo(DatosBase.SOCIO1, t, null));
            assertEquals(1, t.getInscripciones().size());
        }
    }

    @Nested
    @DisplayName("RF-T3: inscribirse en torneos individuales (sencillos y dobles)")
    class InscribirIndividual {

        @Test
        @DisplayName("Un socio del nivel del torneo se inscribe; en dobles con su pareja")
        void inscribir() {
            Socio a = socioTenista(200, Nivel.INTERMEDIO, 0);
            Socio b = socioTenista(201, Nivel.INTERMEDIO, 0);
            Torneo sencillos = torneoTenis(TipoTorneo.RECREATIVO, Modalidad.SENCILLOS, 8);
            Torneo dobles = torneoTenis(TipoTorneo.RECREATIVO, Modalidad.DOBLES, 8);

            club.inscribirseEnTorneo(a.getCodigo(), sencillos, null);
            InscripcionTorneoIndividual pareja = club.inscribirseEnTorneo(a.getCodigo(), dobles,
                    Participante.deUsuario(b));
            assertEquals(1, sencillos.getInscripciones().size());
            assertEquals(2, pareja.getIntegrantes().size());
        }

        @Test
        @DisplayName("Se rechazan niveles distintos, socios sin la disciplina, repetidos y parejas incompletas")
        void rechazos() {
            Socio a = socioTenista(200, Nivel.INTERMEDIO, 0);
            Socio avanzado = socioTenista(201, Nivel.AVANZADO, 0);
            Torneo sencillos = torneoTenis(TipoTorneo.RECREATIVO, Modalidad.SENCILLOS, 8);
            Torneo dobles = torneoTenis(TipoTorneo.RECREATIVO, Modalidad.DOBLES, 8);
            club.inscribirseEnTorneo(a.getCodigo(), sencillos, null);

            assertThrows(ReglaNegocioException.class, () -> club.inscribirseEnTorneo(a.getCodigo(), sencillos, null));
            assertThrows(ReglaNegocioException.class,
                    () -> club.inscribirseEnTorneo(avanzado.getCodigo(), sencillos, null));
            assertThrows(ReglaNegocioException.class,
                    () -> club.inscribirseEnTorneo(DatosBase.SOCIO1, sencillos, null)); // no juega tenis
            assertThrows(ReglaNegocioException.class, () -> club.inscribirseEnTorneo(a.getCodigo(), dobles, null));
            assertThrows(ReglaNegocioException.class,
                    () -> club.inscribirseEnTorneo(a.getCodigo(), dobles, Participante.deUsuario(a)));
            assertThrows(ReglaNegocioException.class,
                    () -> club.inscribirseEnTorneo(a.getCodigo(), sencillos, estudiante("1"))); // sencillos con pareja
        }
    }

    @Nested
    @DisplayName("RF-T4: estudiantes y personas externas")
    class EstudiantesYExternos {

        @Test
        @DisplayName("El administrador inscribe estudiantes y externos; no se repite un documento")
        void inscribir() {
            Torneo t = torneoTenis(TipoTorneo.COMPETITIVO, Modalidad.SENCILLOS, 8);
            club.inscribirParticipantesEnTorneo(ADMIN, t, Arrays.asList(estudiante("100")));
            club.inscribirParticipantesEnTorneo(ADMIN, t,
                    Arrays.asList(Participante.externo("Ana Externa", "200")));
            assertEquals(2, t.getInscripciones().size());
            assertEquals(40000, t.totalRecaudado(), 0.01);
            assertThrows(ReglaNegocioException.class,
                    () -> club.inscribirParticipantesEnTorneo(ADMIN, t, Arrays.asList(estudiante("100"))));
            assertThrows(ReglaNegocioException.class, () -> club.inscribirParticipantesEnTorneo(DatosBase.SOCIO1, t,
                    Arrays.asList(estudiante("300"))));
        }

        @Test
        @DisplayName("Un socio puede hacer pareja con un estudiante en dobles")
        void parejaConEstudiante() {
            Socio a = socioTenista(200, Nivel.INTERMEDIO, 0);
            Torneo dobles = torneoTenis(TipoTorneo.RECREATIVO, Modalidad.DOBLES, 4);
            InscripcionTorneoIndividual ins = club.inscribirseEnTorneo(a.getCodigo(), dobles, estudiante("555"));
            assertEquals(TipoParticipante.ESTUDIANTE, ins.getIntegrantes().get(1).getTipo());
        }
    }

    @Nested
    @DisplayName("RF-T5: retirarse antes de que el torneo inicie")
    class Retiro {

        @Test
        @DisplayName("Socios y estudiantes se retiran y liberan su cupo; los externos no pueden")
        void retirarse() {
            Socio a = socioTenista(200, Nivel.INTERMEDIO, 0);
            Torneo t = torneoTenis(TipoTorneo.COMPETITIVO, Modalidad.SENCILLOS, 4);
            club.inscribirseEnTorneo(a.getCodigo(), t, null);
            InscripcionTorneo est = club.inscribirParticipantesEnTorneo(ADMIN, t, Arrays.asList(estudiante("1")));
            InscripcionTorneo ext = club.inscribirParticipantesEnTorneo(ADMIN, t,
                    Arrays.asList(Participante.externo("Externo", "2")));

            club.retirarseDeTorneo(a.getCodigo(), t);
            club.retirarParticipanteDeTorneo(ADMIN, t, est);
            assertEquals(1, t.getInscripciones().size());
            assertEquals(20000, t.totalRecaudado(), 0.01);
            assertThrows(ReglaNegocioException.class, () -> club.retirarParticipanteDeTorneo(ADMIN, t, ext));
            assertThrows(ReglaNegocioException.class, () -> club.retirarseDeTorneo(a.getCodigo(), t));
        }

        @Test
        @DisplayName("Despues de iniciar el torneo ya no es posible retirarse")
        void despuesDeIniciar() {
            Socio a = socioTenista(200, Nivel.INTERMEDIO, 0);
            Socio b = socioTenista(201, Nivel.INTERMEDIO, 0);
            Torneo t = torneoTenis(TipoTorneo.RECREATIVO, Modalidad.SENCILLOS, 4);
            club.inscribirseEnTorneo(a.getCodigo(), t, null);
            club.inscribirseEnTorneo(b.getCodigo(), t, null);
            club.iniciarTorneo(ADMIN, t);
            assertThrows(ReglaNegocioException.class, () -> club.retirarseDeTorneo(a.getCodigo(), t));
            assertThrows(ReglaNegocioException.class, () -> club.inscribirParticipantesEnTorneo(ADMIN, t,
                    Arrays.asList(estudiante("9"))));
        }
    }

    @Nested
    @DisplayName("RF-T6: cupos preferenciales (20% para los mejores del ranking)")
    class CuposPreferenciales {

        @Test
        @DisplayName("Con 10 cupos se reservan 2; los demas no pueden tomarlos")
        void reserva() {
            Torneo t = torneoTenis(TipoTorneo.RECREATIVO, Modalidad.SENCILLOS, 10);
            assertEquals(2, t.cuposPreferenciales());
            for (int i = 0; i < 8; i++) {
                club.inscribirParticipantesEnTorneo(ADMIN, t, Arrays.asList(estudiante("e" + i)));
            }
            assertEquals(0, t.cuposRegularesDisponibles(LocalDate.now()));
            assertThrows(ReglaNegocioException.class,
                    () -> club.inscribirParticipantesEnTorneo(ADMIN, t, Arrays.asList(estudiante("x"))));
        }

        @Test
        @DisplayName("Los mejores del ranking toman un cupo preferencial aunque los regulares esten llenos")
        void mejoresDelRanking() {
            Socio mejor = socioTenista(200, Nivel.INTERMEDIO, 5);
            Socio segundo = socioTenista(201, Nivel.INTERMEDIO, 3);
            Socio tercero = socioTenista(202, Nivel.INTERMEDIO, 1);
            Torneo t = torneoTenis(TipoTorneo.RECREATIVO, Modalidad.SENCILLOS, 5); // ceil(1.0) = 1 preferencial
            assertEquals(1, t.cuposPreferenciales());
            for (int i = 0; i < 4; i++) {
                club.inscribirParticipantesEnTorneo(ADMIN, t, Arrays.asList(estudiante("e" + i)));
            }
            assertThrows(ReglaNegocioException.class, () -> club.inscribirseEnTorneo(segundo.getCodigo(), t, null));
            InscripcionTorneo ins = club.inscribirseEnTorneo(mejor.getCodigo(), t, null);
            assertTrue(ins.isPreferencial());
            assertEquals(5, t.getInscripciones().size());
            assertThrows(ReglaNegocioException.class, () -> club.inscribirseEnTorneo(tercero.getCodigo(), t, null));
        }

        @Test
        @DisplayName("Si los cupos preferenciales no se llenan, se liberan como regulares")
        void liberacion() {
            Torneo t = torneoTenis(TipoTorneo.RECREATIVO, Modalidad.SENCILLOS, 5);
            for (int i = 0; i < 4; i++) {
                club.inscribirParticipantesEnTorneo(ADMIN, t, Arrays.asList(estudiante("e" + i)));
            }
            assertThrows(ReglaNegocioException.class,
                    () -> club.inscribirParticipantesEnTorneo(ADMIN, t, Arrays.asList(estudiante("x"))));
            club.liberarCuposPreferenciales(ADMIN, t);
            club.inscribirParticipantesEnTorneo(ADMIN, t, Arrays.asList(estudiante("x")));
            assertEquals(5, t.getInscripciones().size());
        }

        @Test
        @DisplayName("Los cupos se liberan solos desde dos dias antes del inicio")
        void liberacionAutomatica() {
            Torneo t = club.crearTorneo(ADMIN, "Pronto", TipoTorneo.RECREATIVO, Deporte.TENIS, null,
                    Nivel.INTERMEDIO, Modalidad.SENCILLOS, 5, LocalDate.now().plusDays(1), 0);
            assertTrue(t.cuposPreferencialesLiberados(LocalDate.now()));
            for (int i = 0; i < 5; i++) {
                club.inscribirParticipantesEnTorneo(ADMIN, t, Arrays.asList(estudiante("e" + i)));
            }
            assertEquals(5, t.getInscripciones().size());
        }

        @Test
        @DisplayName("En deportes de conjunto el equipo con mejor desempeno tiene cupo preferencial")
        void equipos() {
            Equipo azules = equipoFutbol("Azules", 100);
            Equipo rojos = equipoFutbol("Rojos", 200);
            club.registrarPartidoInterno(DatosBase.ENTRENADOR1, azules, rojos, LocalDate.now(), 3, 0, null);
            Torneo t = club.crearTorneo(ADMIN, "Futbol", TipoTorneo.RECREATIVO, Deporte.FUTBOL, Categoria.MAYORES,
                    null, null, 4, enUnMes, 0);
            assertTrue(club.inscribirEquipoEnTorneo(ADMIN, t, azules).isPreferencial());
            assertFalse(club.inscribirEquipoEnTorneo(ADMIN, t, rojos).isPreferencial());
        }
    }

    @Nested
    @DisplayName("RF-T7: participacion de empleados")
    class Empleados {

        @Test
        @DisplayName("Un empleado se inscribe si no esta de turno; en competitivos no paga")
        void inscripcion() {
            Entrenador carlos = usuario(DatosBase.ENTRENADOR1);
            Torneo t = torneoTenis(TipoTorneo.COMPETITIVO, Modalidad.SENCILLOS, 8);
            club.inscribirseEnTorneo(carlos.getCodigo(), t, null);
            assertEquals(0, t.totalRecaudado(), 0.01);

            Entrenador laura = usuario(DatosBase.ENTRENADOR2);
            new Turno(laura, Club.nombreDia(t.getFechaInicio()), LocalTime.of(8, 0), LocalTime.of(12, 0));
            assertThrows(ReglaNegocioException.class, () -> club.inscribirseEnTorneo(laura.getCodigo(), t, null));
        }

        @Test
        @DisplayName("Los empleados no pueden inscribir equipos como jugadores ni entrar a torneos de conjunto")
        void soloIndividuales() {
            Torneo t = club.crearTorneo(ADMIN, "Futbol", TipoTorneo.RECREATIVO, Deporte.FUTBOL, Categoria.MAYORES,
                    null, null, 4, enUnMes, 0);
            assertThrows(ReglaNegocioException.class, () -> club.inscribirseEnTorneo(DatosBase.FISIO, t, null));
        }

        @Test
        @DisplayName("Si gana un empleado en un torneo competitivo no recibe premio en efectivo")
        void sinPremio() {
            Socio a = socioTenista(200, Nivel.INTERMEDIO, 0);
            Torneo t = torneoTenis(TipoTorneo.COMPETITIVO, Modalidad.SENCILLOS, 4);
            club.inscribirseEnTorneo(DatosBase.FISIO, t, null);   // ranking 0
            club.inscribirseEnTorneo(a.getCodigo(), t, null);     // ranking 1000: va de local
            club.iniciarTorneo(ADMIN, t);
            EncuentroTorneo fin = t.getEncuentrosPendientes().get(0);
            club.registrarResultadoTorneo(ADMIN, t, fin, 0, 2); // gana el visitante: el fisioterapeuta
            assertEquals("Mateo Gil", t.getCampeon().getNombre());
            assertEquals(0, t.getPremioEntregado(), 0.01);
            assertTrue(t.getResumenPremio().contains("no reciben premio"));
        }
    }

    @Nested
    @DisplayName("RF-T8: iniciar el torneo y generar el cuadro")
    class Iniciar {

        @Test
        @DisplayName("Con 5 inscritos se arma un cuadro de 8: los 3 mejores pasan directo")
        void cuadroConByes() {
            List<Socio> socios = new ArrayList<>();
            for (int i = 0; i < 5; i++) {
                socios.add(socioTenista(200 + i, Nivel.INTERMEDIO, 5 - i));
            }
            Torneo t = torneoTenis(TipoTorneo.RECREATIVO, Modalidad.SENCILLOS, 8);
            for (Socio s : socios) {
                club.inscribirseEnTorneo(s.getCodigo(), t, null);
            }
            club.iniciarTorneo(ADMIN, t);
            assertEquals(EstadoTorneo.EN_CURSO, t.getEstado());
            assertEquals(3, t.getRondas());
            assertEquals(7, t.getEncuentros().size());
            long byes = t.getEncuentros().stream().filter(EncuentroTorneo::esBye).count();
            assertEquals(3, byes);
            // Siembra clasica (1v8, 4v5, 2v7, 3v6): juegan ya el 4.o contra el 5.o y el 2.o contra el 3.o;
            // el 1.o espera al ganador de 4v5, asi que el 1 y el 2 solo pueden cruzarse en la final
            List<EncuentroTorneo> pendientes = t.getEncuentrosPendientes();
            assertEquals(2, pendientes.size());
            assertEquals("Tenista203 Prueba", pendientes.get(0).getLocal().getNombre());
            assertEquals("Tenista204 Prueba", pendientes.get(0).getVisitante().getNombre());
            assertEquals("Tenista201 Prueba", pendientes.get(1).getLocal().getNombre());
            assertEquals("Tenista202 Prueba", pendientes.get(1).getVisitante().getNombre());
        }

        @Test
        @DisplayName("No se inicia con menos de 2 inscritos, ni dos veces, ni sin ser administrador")
        void rechazos() {
            Torneo t = torneoTenis(TipoTorneo.RECREATIVO, Modalidad.SENCILLOS, 8);
            club.inscribirParticipantesEnTorneo(ADMIN, t, Arrays.asList(estudiante("1")));
            assertThrows(ReglaNegocioException.class, () -> club.iniciarTorneo(ADMIN, t));
            club.inscribirParticipantesEnTorneo(ADMIN, t, Arrays.asList(estudiante("2")));
            assertThrows(ReglaNegocioException.class, () -> club.iniciarTorneo(DatosBase.ENTRENADOR1, t));
            club.iniciarTorneo(ADMIN, t);
            assertThrows(ReglaNegocioException.class, () -> club.iniciarTorneo(ADMIN, t));
        }
    }

    @Nested
    @DisplayName("RF-T9: registrar resultados y finalizar")
    class Resultados {

        @Test
        @DisplayName("Los ganadores avanzan hasta la final y se calculan las posiciones")
        void avanzar() {
            Torneo t = torneoTenis(TipoTorneo.RECREATIVO, Modalidad.SENCILLOS, 8);
            for (int i = 1; i <= 4; i++) {
                club.inscribirParticipantesEnTorneo(ADMIN, t, Arrays.asList(estudiante("" + i)));
            }
            club.iniciarTorneo(ADMIN, t);
            assertEquals(2, t.getEncuentrosPendientes().size());
            jugarTodo(t);
            assertEquals(EstadoTorneo.FINALIZADO, t.getEstado());
            InscripcionTorneo campeon = t.getCampeon();
            assertNotNull(campeon);
            assertEquals(1, t.posicionDe(campeon));
            List<InscripcionTorneo> tabla = t.getClasificacion();
            assertEquals(1, t.posicionDe(tabla.get(0)));
            assertEquals(2, t.posicionDe(tabla.get(1)));
            assertEquals(3, t.posicionDe(tabla.get(2)));
            assertEquals(3, t.posicionDe(tabla.get(3)));
        }

        @Test
        @DisplayName("No se admiten empates, resultados repetidos ni registros de un socio")
        void rechazos() {
            Torneo t = torneoTenis(TipoTorneo.RECREATIVO, Modalidad.SENCILLOS, 4);
            club.inscribirParticipantesEnTorneo(ADMIN, t, Arrays.asList(estudiante("1")));
            club.inscribirParticipantesEnTorneo(ADMIN, t, Arrays.asList(estudiante("2")));
            club.iniciarTorneo(ADMIN, t);
            EncuentroTorneo e = t.getEncuentrosPendientes().get(0);
            assertThrows(ReglaNegocioException.class, () -> club.registrarResultadoTorneo(ADMIN, t, e, 1, 1));
            assertThrows(ReglaNegocioException.class,
                    () -> club.registrarResultadoTorneo(DatosBase.SOCIO1, t, e, 2, 1));
            club.registrarResultadoTorneo(DatosBase.ENTRENADOR1, t, e, 2, 1);
            assertThrows(ReglaNegocioException.class, () -> club.registrarResultadoTorneo(ADMIN, t, e, 3, 1));
        }
    }

    @Nested
    @DisplayName("RF-T10: premios")
    class Premios {

        @Test
        @DisplayName("Competitivo: el campeon recibe el 70% de lo recaudado")
        void efectivo() {
            Torneo t = torneoTenis(TipoTorneo.COMPETITIVO, Modalidad.SENCILLOS, 8);
            for (int i = 1; i <= 4; i++) {
                club.inscribirParticipantesEnTorneo(ADMIN, t, Arrays.asList(estudiante("" + i)));
            }
            assertEquals(80000, t.totalRecaudado(), 0.01);
            club.iniciarTorneo(ADMIN, t);
            jugarTodo(t);
            assertEquals(56000, t.getPremioEntregado(), 0.01);
        }

        @Test
        @DisplayName("Recreativo de equipos: cada socio del equipo campeon recibe un bono del 15%")
        void bonoEquipo() {
            Equipo azules = equipoFutbol("Azules", 100);
            Equipo rojos = equipoFutbol("Rojos", 200);
            Torneo t = club.crearTorneo(ADMIN, "Futbol", TipoTorneo.RECREATIVO, Deporte.FUTBOL, Categoria.MAYORES,
                    null, null, 4, enUnMes, 0);
            club.inscribirEquipoEnTorneo(ADMIN, t, azules);
            club.inscribirEquipoEnTorneo(ADMIN, t, rojos);
            club.iniciarTorneo(ADMIN, t);
            jugarTodo(t);
            Equipo campeon = ((InscripcionTorneoEquipo) t.getCampeon()).getEquipo();
            Equipo perdedor = campeon == azules ? rojos : azules;
            Socio jugadorCampeon = usuario(campeon.getJugadores().get(0).getCodigo());
            Socio jugadorPerdedor = usuario(perdedor.getJugadores().get(0).getCodigo());
            assertEquals(1, jugadorCampeon.getBonosDisponibles().size());
            assertEquals(0.15, jugadorCampeon.getBonosDisponibles().get(0).getPorcentaje(), 0.001);
            assertTrue(jugadorPerdedor.getBonos().isEmpty());
        }

        @Test
        @DisplayName("Recreativo individual: si gana un estudiante no se emiten bonos")
        void sinSocios() {
            Torneo t = torneoTenis(TipoTorneo.RECREATIVO, Modalidad.SENCILLOS, 4);
            club.inscribirParticipantesEnTorneo(ADMIN, t, Arrays.asList(estudiante("1")));
            club.inscribirParticipantesEnTorneo(ADMIN, t, Arrays.asList(estudiante("2")));
            club.iniciarTorneo(ADMIN, t);
            jugarTodo(t);
            assertTrue(t.getResumenPremio().contains("no se emiten bonos"));
        }
    }

    @Nested
    @DisplayName("RF-T11: usar el bono de descuento")
    class UsarBono {

        private Socio ganador;

        @BeforeEach
        void ganarBono() {
            DatosTienda.cargar(club);
            ganador = socioTenista(200, Nivel.INTERMEDIO, 1);
            Torneo t = torneoTenis(TipoTorneo.RECREATIVO, Modalidad.SENCILLOS, 4);
            club.inscribirseEnTorneo(ganador.getCodigo(), t, null);
            club.inscribirParticipantesEnTorneo(ADMIN, t, Arrays.asList(estudiante("1")));
            club.iniciarTorneo(ADMIN, t);
            jugarTodo(t); // el socio tiene mejor ranking: es local y gana
            assertEquals(1, ganador.getBonosDisponibles().size());
        }

        private Map<ArticuloTienda, Integer> unBalon() {
            Map<ArticuloTienda, Integer> m = new LinkedHashMap<>();
            m.put(DatosTienda.balon, 1);
            return m;
        }

        @Test
        @DisplayName("En la tienda: 15% sobre el subtotal y el bono queda usado")
        void tienda() {
            BonoDescuento bono = ganador.getBonosDisponibles().get(0);
            VentaTienda v = club.comprarTienda(ganador.getCodigo(), unBalon(), null, bono);
            assertEquals(7500, v.getDescuento(), 0.01);              // 15% de 50000
            assertEquals((50000 - 7500) * 1.19, v.getTotal(), 0.01); // IVA sobre el valor con descuento
            assertTrue(bono.isUsado());
            assertSame(bono, v.getBonoUsado());
            assertThrows(ReglaNegocioException.class,
                    () -> club.comprarTienda(ganador.getCodigo(), unBalon(), null, bono));
        }

        @Test
        @DisplayName("En la cafeteria tambien sirve, pero no se acumula con puntos ni con codigos")
        void cafeteriaYNoAcumulable() {
            BonoDescuento bono = ganador.getBonosDisponibles().get(0);
            Map<Producto, Integer> pedido = new LinkedHashMap<>();
            pedido.put(DatosTienda.agua, 2);
            assertThrows(ReglaNegocioException.class,
                    () -> club.comprarTienda(ganador.getCodigo(), unBalon(), "DESC-CARLOS", bono));
            ganador.sumarPuntos(100);
            assertThrows(ReglaNegocioException.class,
                    () -> club.comprarCafeteria(ganador.getCodigo(), pedido, 0, 100, bono));
            assertFalse(bono.isUsado());

            VentaCafeteria v = club.comprarCafeteria(ganador.getCodigo(), pedido, 0, 0, bono);
            assertEquals(900, v.getDescuento(), 0.01);                 // 15% de 6000
            assertEquals((6000 - 900) * 1.08, v.getTotal(), 0.01);
            assertTrue(bono.isUsado());
        }

        @Test
        @DisplayName("Un socio no puede usar el bono de otro")
        void bonoAjeno() {
            BonoDescuento bono = ganador.getBonosDisponibles().get(0);
            assertThrows(ReglaNegocioException.class,
                    () -> club.comprarTienda(DatosBase.SOCIO1, unBalon(), null, bono));
        }
    }

    @Nested
    @DisplayName("RF-T12: consultar estado e historial y persistencia")
    class Consultas {

        @Test
        @DisplayName("Se filtran los torneos por estado y el historial se conserva al guardar")
        void estadoEHistorial() {
            Torneo abierto = torneoTenis(TipoTorneo.RECREATIVO, Modalidad.SENCILLOS, 4);
            Torneo jugado = torneoTenis(TipoTorneo.COMPETITIVO, Modalidad.SENCILLOS, 4);
            for (int i = 1; i <= 3; i++) {
                club.inscribirParticipantesEnTorneo(ADMIN, jugado, Arrays.asList(estudiante("" + i)));
            }
            club.iniciarTorneo(ADMIN, jugado);
            assertEquals(Arrays.asList(jugado), club.consultarTorneos(EstadoTorneo.EN_CURSO));
            jugarTodo(jugado);
            assertEquals(Arrays.asList(jugado), club.consultarTorneos(EstadoTorneo.FINALIZADO));
            assertEquals(Arrays.asList(abierto), club.consultarTorneos(EstadoTorneo.INSCRIPCIONES_ABIERTAS));
            assertEquals(2, club.consultarTorneos(null).size());

            Club recuperado = guardarYRecargar();
            Torneo t = recuperado.buscarTorneo(jugado.getId());
            assertEquals(EstadoTorneo.FINALIZADO, t.getEstado());
            assertEquals(3, t.getInscripciones().size());
            assertEquals(3, t.getEncuentros().size()); // 1 bye + semifinal + final
            assertNotNull(t.getCampeon());
            assertEquals(jugado.getPremioEntregado(), t.getPremioEntregado(), 0.01);
        }
    }
}
