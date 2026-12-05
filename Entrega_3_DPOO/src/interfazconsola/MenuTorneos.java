package interfazconsola;

import java.io.PrintStream;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import interfaz.Listas;
import modelo.*;

/** Torneos internos: crear, inscribir, retirar, jugar, consultar y bonos (RF-T1 a RF-T12). */
class MenuTorneos extends MenuBase {

    MenuTorneos(Club club, Usuario usuario, Entrada in, PrintStream out) {
        super(club, usuario, in, out);
    }

    // ------------------------------------------------------------------
    // Consultas (todos los roles)
    // ------------------------------------------------------------------

    void listar() {
        titulo("Torneos");
        EstadoTorneo filtro = null;
        if (in.siNo("Filtrar por estado")) {
            filtro = in.elegirEnum("Estado", EstadoTorneo.values());
        }
        lista(club.consultarTorneos(filtro), "No hay torneos con ese estado.");
    }

    Torneo elegirTorneo(EstadoTorneo estado) {
        return in.elegir("Torneos", club.consultarTorneos(estado), Torneo::toString);
    }

    void historial() {
        Torneo t = elegirTorneo(null);
        if (t == null) {
            return;
        }
        titulo("Torneo " + t.getNombre());
        out.println("  Tipo: " + t.getTipo() + " | " + t.getDeporte() + " " + t.descripcionCategoria());
        out.println("  Inicio: " + t.getFechaInicio() + " | Estado: " + t.getEstado());
        out.println("  Cupos: " + t.getInscripciones().size() + "/" + t.getCupos() + " (preferenciales: "
                + t.preferencialesOcupados() + "/" + t.cuposPreferenciales()
                + (t.cuposPreferencialesLiberados(LocalDate.now()) ? ", liberados" : ", se liberan el "
                        + t.getFechaLiberacionCupos()) + ")");
        if (t.getTipo() == TipoTorneo.COMPETITIVO) {
            out.println("  Tarifa: " + dinero(t.getTarifa()) + " | Recaudado: " + dinero(t.totalRecaudado())
                    + " | Bolsa de premio: " + dinero(t.bolsaPremio()));
        }
        out.println("  Participantes:");
        for (InscripcionTorneo i : t.getInscripciones()) {
            out.println("    - " + i.getNombre() + (i.isPreferencial() ? " [preferencial]" : "")
                    + " | ranking " + i.getRanking());
        }
        if (!t.getEncuentros().isEmpty()) {
            out.println("  Encuentros:");
            for (EncuentroTorneo e : t.getEncuentros()) {
                out.println("    " + t.nombreRonda(e.getRonda()) + " - " + e);
            }
        }
        if (t.getEstado() == EstadoTorneo.FINALIZADO) {
            out.println("  Posiciones:");
            for (InscripcionTorneo i : t.getClasificacion()) {
                out.println("    " + t.posicionDe(i) + ". " + i.getNombre());
            }
            out.println("  Premio: " + t.getResumenPremio());
        }
    }

    // ------------------------------------------------------------------
    // Administrador
    // ------------------------------------------------------------------

    void crear() {
        titulo("Crear torneo");
        String nombre = in.texto("Nombre");
        TipoTorneo tipo = in.elegirEnum("Tipo", TipoTorneo.values());
        Deporte deporte = in.elegirEnum("Deporte o disciplina", Deporte.values());
        if (tipo == null || deporte == null) {
            return;
        }
        Categoria categoria = null;
        Nivel nivel = null;
        Modalidad modalidad = null;
        if (Torneo.esDeConjunto(deporte)) {
            categoria = in.elegirEnum("Categoria", Categoria.values());
        } else {
            nivel = in.elegirEnum("Nivel", Nivel.values());
            modalidad = in.elegirEnum("Modalidad", Modalidad.values());
        }
        int cupos = in.entero("Cupos", 2, 128);
        LocalDate inicio = in.fecha("Fecha de inicio");
        while (inicio.isBefore(LocalDate.now())) {
            out.println("  La fecha de inicio no puede ser anterior a hoy.");
            inicio = in.fecha("Fecha de inicio");
        }
        double tarifa = tipo == TipoTorneo.COMPETITIVO ? in.decimal("Tarifa de inscripcion por persona/equipo", 1, 1e9)
                : 0;
        Torneo t = club.crearTorneo(usuario.getCodigo(), nombre, tipo, deporte, categoria, nivel, modalidad, cupos,
                inicio, tarifa);
        ok("Torneo creado: " + t + ". Cupos preferenciales: " + t.cuposPreferenciales());
    }

    void inscribirEquipo() {
        Torneo t = in.elegir("Torneos de deportes de conjunto con inscripciones abiertas",
                abiertos(true), Torneo::toString);
        if (t == null) {
            return;
        }
        Equipo e = in.elegir("Equipos de " + t.getDeporte() + " " + t.getCategoria(),
                equiposCompatibles(t), Equipo::getNombre);
        if (e != null) {
            InscripcionTorneo ins = club.inscribirEquipoEnTorneo(usuario.getCodigo(), t, e);
            ok("Equipo inscrito" + (ins.isPreferencial() ? " en un cupo preferencial" : ""));
        }
    }

    void retirarEquipo() {
        Torneo t = in.elegir("Torneos de deportes de conjunto con inscripciones abiertas",
                abiertos(true), Torneo::toString);
        if (t == null) {
            return;
        }
        InscripcionTorneo ins = in.elegir("Equipos inscritos", t.getInscripciones(), InscripcionTorneo::getNombre);
        if (ins != null) {
            club.retirarEquipoDeTorneo(usuario.getCodigo(), t, ((InscripcionTorneoEquipo) ins).getEquipo());
            ok("Equipo retirado");
        }
    }

    void inscribirExternos() {
        Torneo t = in.elegir("Torneos individuales con inscripciones abiertas", abiertos(false), Torneo::toString);
        if (t == null) {
            return;
        }
        List<Participante> integrantes = new ArrayList<>();
        for (int k = 1; k <= t.integrantesPorInscripcion(); k++) {
            out.println("Integrante " + k + ":");
            integrantes.add(leerParticipante(true));
        }
        InscripcionTorneo ins = club.inscribirParticipantesEnTorneo(usuario.getCodigo(), t, integrantes);
        ok("Inscrito: " + ins.getNombre() + (t.getTipo() == TipoTorneo.COMPETITIVO
                ? " | tarifa " + dinero(ins.getTarifaPagada()) : ""));
    }

    void retirarParticipante() {
        Torneo t = in.elegir("Torneos individuales con inscripciones abiertas", abiertos(false), Torneo::toString);
        if (t == null) {
            return;
        }
        InscripcionTorneo ins = in.elegir("Inscritos", t.getInscripciones(), InscripcionTorneo::getNombre);
        if (ins != null) {
            club.retirarParticipanteDeTorneo(usuario.getCodigo(), t, ins);
            ok("Participante retirado");
        }
    }

    void liberarCupos() {
        Torneo t = elegirTorneo(EstadoTorneo.INSCRIPCIONES_ABIERTAS);
        if (t != null) {
            club.liberarCuposPreferenciales(usuario.getCodigo(), t);
            ok("Los cupos preferenciales no usados ahora son regulares");
        }
    }

    void iniciar() {
        Torneo t = elegirTorneo(EstadoTorneo.INSCRIPCIONES_ABIERTAS);
        if (t != null) {
            club.iniciarTorneo(usuario.getCodigo(), t);
            ok("Torneo iniciado. Encuentros por jugar:");
            lista(t.getEncuentrosPendientes(), "(ninguno)");
        }
    }

    void registrarResultado() {
        Torneo t = elegirTorneo(EstadoTorneo.EN_CURSO);
        if (t == null) {
            return;
        }
        EncuentroTorneo e = in.elegir("Encuentros pendientes", t.getEncuentrosPendientes(),
                x -> t.nombreRonda(x.getRonda()) + ": " + x.getLocal().getNombre() + " vs "
                        + x.getVisitante().getNombre());
        if (e == null) {
            return;
        }
        int a = in.entero("Marcador de " + e.getLocal().getNombre(), 0, 999);
        int b = in.entero("Marcador de " + e.getVisitante().getNombre(), 0, 999);
        club.registrarResultadoTorneo(usuario.getCodigo(), t, e, a, b);
        ok("Resultado registrado. Gana " + e.getGanador().getNombre());
        if (t.getEstado() == EstadoTorneo.FINALIZADO) {
            ok("Torneo finalizado. Campeon: " + t.getCampeon().getNombre() + ". " + t.getResumenPremio());
        }
    }

    // ------------------------------------------------------------------
    // Socios y empleados
    // ------------------------------------------------------------------

    void inscribirme() {
        Torneo t = in.elegir("Torneos individuales con inscripciones abiertas", abiertos(false), Torneo::toString);
        if (t == null) {
            return;
        }
        Participante pareja = null;
        if (t.getModalidad() == Modalidad.DOBLES) {
            out.println("Datos de su pareja:");
            pareja = leerParticipante(false);
        }
        InscripcionTorneo ins = club.inscribirseEnTorneo(usuario.getCodigo(), t, pareja);
        ok("Inscripcion realizada" + (ins.isPreferencial() ? " en un cupo preferencial" : "")
                + (t.getTipo() == TipoTorneo.COMPETITIVO ? " | tarifa " + dinero(ins.getTarifaPagada()) : ""));
    }

    void retirarme() {
        List<Torneo> mios = new ArrayList<>();
        for (Torneo t : club.consultarTorneos(EstadoTorneo.INSCRIPCIONES_ABIERTAS)) {
            for (InscripcionTorneo i : t.getInscripciones()) {
                if (i instanceof InscripcionTorneoIndividual
                        && ((InscripcionTorneoIndividual) i).incluyeUsuario(usuario)) {
                    mios.add(t);
                }
            }
        }
        Torneo t = in.elegir("Torneos en los que estoy inscrito", mios, Torneo::toString);
        if (t != null) {
            club.retirarseDeTorneo(usuario.getCodigo(), t);
            ok("Se retiro del torneo y libero su cupo");
        }
    }

    void misBonos() {
        titulo("Mis bonos de descuento");
        lista(((Socio) usuario).getBonos(), "No tiene bonos. Gane un torneo recreativo para obtener uno.");
    }

    // ------------------------------------------------------------------

    /** Pide los datos de una persona. Con {@code admin} puede ser cualquier tipo. */
    private Participante leerParticipante(boolean admin) {
        TipoParticipante tipo = in.elegirEnum("Tipo de participante", TipoParticipante.values());
        if (tipo == null) {
            throw new ReglaNegocioException("Inscripcion cancelada");
        }
        if (tipo == TipoParticipante.SOCIO || tipo == TipoParticipante.EMPLEADO) {
            int codigo = in.entero("Codigo del " + tipo.name().toLowerCase(), 1, Integer.MAX_VALUE);
            for (Usuario u : club.getUsuarios()) {
                if (u.getCodigo() == codigo) {
                    Participante p = Participante.deUsuario(u);
                    if (p.getTipo() != tipo) {
                        throw new ReglaNegocioException("El codigo " + codigo + " no es de un " + tipo.name().toLowerCase());
                    }
                    return p;
                }
            }
            throw new ReglaNegocioException("No existe un usuario con codigo " + codigo);
        }
        String nombre = in.texto("Nombre completo");
        String documento = in.texto("Documento");
        return tipo == TipoParticipante.ESTUDIANTE ? Participante.estudiante(nombre, documento)
                : Participante.externo(nombre, documento);
    }

    private List<Torneo> abiertos(boolean deConjunto) {
        List<Torneo> lista = new ArrayList<>();
        for (Torneo t : club.consultarTorneos(EstadoTorneo.INSCRIPCIONES_ABIERTAS)) {
            if (t.esDeConjunto() == deConjunto) {
                lista.add(t);
            }
        }
        return lista;
    }

    private List<Equipo> equiposCompatibles(Torneo t) {
        List<Equipo> lista = new ArrayList<>();
        for (Equipo e : Listas.equiposDe(club, t.getDeporte())) {
            if (e.getCategoria() == t.getCategoria()) {
                lista.add(e);
            }
        }
        return lista;
    }
}
