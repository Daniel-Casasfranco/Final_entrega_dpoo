package interfaz;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;

import modelo.Administrador;
import modelo.Categoria;
import modelo.Club;
import modelo.Deporte;
import modelo.EncuentroTorneo;
import modelo.EstadoTorneo;
import modelo.InscripcionTorneo;
import modelo.InscripcionTorneoEquipo;
import modelo.Modalidad;
import modelo.Nivel;
import modelo.Participante;
import modelo.ReglaNegocioException;
import modelo.TipoTorneo;
import modelo.Torneo;
import modelo.Usuario;

/**
 * Gestion de torneos internos. El administrador los crea, inscribe equipos, estudiantes
 * y externos, libera cupos, los inicia y registra resultados; un entrenador inscribe
 * equipos y registra resultados.
 */
public class PanelTorneos extends PanelClub {

    private static final long serialVersionUID = 1L;

    private final boolean admin;
    private final VistaTorneos vista;

    // Crear
    private final JTextField campoNombre = UI.campo("");
    private final JComboBox<TipoTorneo> comboTipo = UI.combo(Arrays.asList(TipoTorneo.values()), Listas::texto);
    private final JComboBox<Deporte> comboDeporte = UI.combo(Arrays.asList(Deporte.values()), Listas::texto);
    private final JComboBox<Categoria> comboCategoria = UI.combo(Arrays.asList(Categoria.values()), Listas::texto);
    private final JComboBox<Nivel> comboNivel = UI.combo(Arrays.asList(Nivel.values()), Listas::texto);
    private final JComboBox<Modalidad> comboModalidad = UI.combo(Arrays.asList(Modalidad.values()), Listas::texto);
    private final JTextField campoCupos = UI.campo("8");
    private final JTextField campoFecha = UI.campo(LocalDate.now().plusWeeks(2).toString());
    private final JTextField campoTarifa = UI.campo("0");

    // Inscripciones
    private final JComboBox<modelo.Equipo> comboEquipo = UI.combo(new ArrayList<modelo.Equipo>(),
            e -> e.getNombre() + " (" + Listas.texto(e.getCategoria()) + ")");
    private final JComboBox<InscripcionTorneo> comboInscritos =
            UI.combo(new ArrayList<InscripcionTorneo>(), InscripcionTorneo::getNombre);
    private final FormularioParticipante persona1 = new FormularioParticipante("Participante");
    private final FormularioParticipante persona2 = new FormularioParticipante("Pareja (solo dobles)");

    // Desarrollo
    private final JComboBox<EncuentroTorneo> comboEncuentros = UI.combo(new ArrayList<EncuentroTorneo>(),
            e -> e.getLocal().getNombre() + " vs " + e.getVisitante().getNombre());
    private final JTextField campoMarcador1 = UI.campo("");
    private final JTextField campoMarcador2 = UI.campo("");

    public PanelTorneos(Club club, Usuario usuario) {
        super(club, usuario);
        this.admin = usuario instanceof Administrador;
        this.vista = new VistaTorneos(club);
        vista.setAlSeleccionar(this::recargarAcciones);
        add(UI.titulo("Torneos internos"), BorderLayout.NORTH);

        JTabbedPane acciones = new JTabbedPane();
        if (admin) {
            comboTipo.addActionListener(e -> campoTarifa.setEnabled(comboTipo.getSelectedItem() == TipoTorneo.COMPETITIVO));
            campoTarifa.setEnabled(false);
            acciones.addTab("Crear", UI.formulario("Nombre:", campoNombre, "Tipo:", comboTipo,
                    "Deporte o disciplina:", comboDeporte, "Categoria (conjunto):", comboCategoria,
                    "Nivel (individual):", comboNivel, "Modalidad (individual):", comboModalidad,
                    "Cupos:", campoCupos, "Inicio (AAAA-MM-DD):", campoFecha,
                    "Tarifa (competitivo):", campoTarifa, UI.boton("Crear torneo", e -> crear())));
        }

        JPanel inscripciones = new JPanel(new BorderLayout(6, 6));
        inscripciones.add(UI.seccion("Equipos (torneos de conjunto)", UI.formulario("Equipo:", comboEquipo,
                UI.boton("Inscribir equipo", e -> inscribirEquipo()))), BorderLayout.NORTH);
        if (admin) {
            JPanel personas = new JPanel(new GridLayout(1, 2, 6, 0));
            personas.add(persona1);
            personas.add(persona2);
            JPanel individual = new JPanel(new BorderLayout());
            individual.add(personas, BorderLayout.CENTER);
            individual.add(UI.boton("Inscribir en el torneo seleccionado", e -> inscribirPersonas()),
                    BorderLayout.SOUTH);
            inscripciones.add(UI.seccion("Jugadores (torneos individuales)", individual), BorderLayout.CENTER);
        }
        inscripciones.add(UI.seccion("Retirar", UI.formulario("Inscrito:", comboInscritos,
                UI.boton("Retirar del torneo", e -> retirar()))), BorderLayout.SOUTH);
        acciones.addTab("Inscripciones", inscripciones);

        List<Object> desarrollo = new ArrayList<>();
        if (admin) {
            desarrollo.add(UI.boton("Liberar cupos preferenciales", e -> liberar()));
            desarrollo.add(UI.boton("Iniciar torneo (generar cuadro)", e -> iniciar()));
        }
        desarrollo.addAll(Arrays.asList("Encuentro pendiente:", comboEncuentros, "Marcador local:", campoMarcador1,
                "Marcador visitante:", campoMarcador2, UI.boton("Registrar resultado", e -> registrarResultado())));
        acciones.addTab("Desarrollo", UI.formulario(desarrollo.toArray()));

        JSplitPane division = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, vista, acciones);
        division.setResizeWeight(0.55);
        add(division, BorderLayout.CENTER);
    }

    private Torneo torneo() {
        Torneo t = vista.seleccionado();
        if (t == null) {
            throw new ReglaNegocioException("Seleccione un torneo en la tabla");
        }
        return t;
    }

    private void crear() {
        if (UI.ejecutar(this, () -> {
            Deporte d = UI.seleccionado(comboDeporte, "un deporte");
            boolean conjunto = Torneo.esDeConjunto(d);
            TipoTorneo tipo = UI.seleccionado(comboTipo, "un tipo");
            club.crearTorneo(usuario.getCodigo(), UI.texto(campoNombre, "Nombre"), tipo, d,
                    conjunto ? (Categoria) comboCategoria.getSelectedItem() : null,
                    conjunto ? null : (Nivel) comboNivel.getSelectedItem(),
                    conjunto ? null : (Modalidad) comboModalidad.getSelectedItem(),
                    UI.entero(campoCupos, "Cupos"), UI.fecha(campoFecha, "Inicio"),
                    tipo == TipoTorneo.COMPETITIVO ? UI.decimal(campoTarifa, "Tarifa") : 0);
        }, "Torneo creado")) {
            campoNombre.setText("");
            actualizar();
        }
    }

    private void inscribirEquipo() {
        InscripcionTorneo[] ins = new InscripcionTorneo[1];
        if (UI.ejecutar(this, () -> ins[0] = club.inscribirEquipoEnTorneo(usuario.getCodigo(), torneo(),
                UI.seleccionado(comboEquipo, "un equipo")), null)) {
            UI.info(this, "Equipo inscrito" + (ins[0].isPreferencial() ? " en un cupo preferencial" : ""));
            actualizar();
        }
    }

    private void inscribirPersonas() {
        if (UI.ejecutar(this, () -> {
            Torneo t = torneo();
            List<Participante> integrantes = new ArrayList<>();
            integrantes.add(persona1.leer(club));
            if (t.integrantesPorInscripcion() == 2) {
                integrantes.add(persona2.leer(club));
            }
            club.inscribirParticipantesEnTorneo(usuario.getCodigo(), t, integrantes);
        }, "Inscripcion realizada")) {
            persona1.limpiar();
            persona2.limpiar();
            actualizar();
        }
    }

    private void retirar() {
        if (UI.ejecutar(this, () -> {
            Torneo t = torneo();
            InscripcionTorneo i = UI.seleccionado(comboInscritos, "un inscrito");
            if (i instanceof InscripcionTorneoEquipo) {
                club.retirarEquipoDeTorneo(usuario.getCodigo(), t, ((InscripcionTorneoEquipo) i).getEquipo());
            } else {
                club.retirarParticipanteDeTorneo(usuario.getCodigo(), t, i);
            }
        }, "Inscripcion retirada")) {
            actualizar();
        }
    }

    private void liberar() {
        if (UI.ejecutar(this, () -> club.liberarCuposPreferenciales(usuario.getCodigo(), torneo()),
                "Los cupos preferenciales no usados ahora son regulares")) {
            actualizar();
        }
    }

    private void iniciar() {
        if (UI.ejecutar(this, () -> club.iniciarTorneo(usuario.getCodigo(), torneo()),
                "Torneo iniciado: el cuadro de eliminacion esta en el historial")) {
            actualizar();
        }
    }

    private void registrarResultado() {
        Torneo[] t = new Torneo[1];
        if (UI.ejecutar(this, () -> {
            t[0] = torneo();
            club.registrarResultadoTorneo(usuario.getCodigo(), t[0],
                    UI.seleccionado(comboEncuentros, "un encuentro"), UI.entero(campoMarcador1, "Marcador local"),
                    UI.entero(campoMarcador2, "Marcador visitante"));
        }, null)) {
            campoMarcador1.setText("");
            campoMarcador2.setText("");
            UI.info(this, t[0].getEstado() == EstadoTorneo.FINALIZADO
                    ? "Torneo finalizado. Campeon: " + t[0].getCampeon().getNombre() + "\n" + t[0].getResumenPremio()
                    : "Resultado registrado");
            actualizar();
        }
    }

    /** Recarga los combos segun el torneo seleccionado. */
    private void recargarAcciones() {
        Torneo t = vista.seleccionado();
        List<modelo.Equipo> equipos = new ArrayList<>();
        if (t != null && t.esDeConjunto()) {
            for (modelo.Equipo e : club.getEquipos()) {
                if (e.getDeporte() == t.getDeporte() && e.getCategoria() == t.getCategoria()) {
                    equipos.add(e);
                }
            }
        }
        UI.recargar(comboEquipo, equipos);
        UI.recargar(comboInscritos, t == null ? new ArrayList<InscripcionTorneo>() : t.getInscripciones());
        UI.recargar(comboEncuentros, t == null ? new ArrayList<EncuentroTorneo>() : t.getEncuentrosPendientes());
    }

    @Override
    public void actualizar() {
        vista.actualizar();
    }
}
