package interfaz;

import java.awt.BorderLayout;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.table.DefaultTableModel;

import modelo.Club;
import modelo.EncuentroTorneo;
import modelo.EstadoTorneo;
import modelo.InscripcionTorneo;
import modelo.TipoTorneo;
import modelo.Torneo;

/**
 * Lista de torneos con filtro por estado y el historial detallado del torneo
 * seleccionado. La usan las pestanas de torneos de todos los roles.
 */
public class VistaTorneos extends JPanel {

    private static final long serialVersionUID = 1L;

    private final Club club;
    private final DefaultTableModel modelo =
            UI.modeloTabla("#", "Torneo", "Tipo", "Deporte", "Categoria / nivel", "Inicio", "Inscritos", "Estado");
    private final JTable tabla = UI.tabla(modelo);
    private final JTextArea detalle = UI.areaTexto();
    private final JComboBox<EstadoTorneo> filtro;
    private final List<Torneo> visibles = new ArrayList<>();
    private Runnable alSeleccionar = () -> { };

    public VistaTorneos(Club club) {
        super(new BorderLayout(6, 6));
        this.club = club;
        List<EstadoTorneo> estados = new ArrayList<>();
        estados.add(null);
        estados.addAll(Arrays.asList(EstadoTorneo.values()));
        filtro = UI.combo(estados, e -> e == null ? "Todos" : Listas.texto(e));
        filtro.addActionListener(e -> actualizar());
        tabla.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                mostrarDetalle();
                alSeleccionar.run();
            }
        });

        JPanel arriba = new JPanel(new BorderLayout(6, 6));
        arriba.add(UI.formulario("Estado:", filtro), BorderLayout.NORTH);
        arriba.add(UI.scroll(tabla), BorderLayout.CENTER);
        JSplitPane division = new JSplitPane(JSplitPane.VERTICAL_SPLIT, UI.seccion("Torneos", arriba),
                UI.seccion("Historial del torneo seleccionado", UI.scroll(detalle)));
        division.setResizeWeight(0.45);
        add(division, BorderLayout.CENTER);
    }

    public void setAlSeleccionar(Runnable accion) {
        this.alSeleccionar = accion;
    }

    public Torneo seleccionado() {
        int fila = UI.filaSeleccionada(tabla);
        return fila < 0 ? null : visibles.get(fila);
    }

    public void actualizar() {
        Torneo antes = seleccionado();
        visibles.clear();
        visibles.addAll(club.consultarTorneos((EstadoTorneo) filtro.getSelectedItem()));
        modelo.setRowCount(0);
        for (Torneo t : visibles) {
            modelo.addRow(new Object[] {t.getId(), t.getNombre(), Listas.texto(t.getTipo()),
                Listas.texto(t.getDeporte()), t.esDeConjunto() ? Listas.texto(t.getCategoria())
                        : Listas.texto(t.getNivel()) + " / " + Listas.texto(t.getModalidad()),
                t.getFechaInicio(), t.getInscripciones().size() + "/" + t.getCupos(), Listas.texto(t.getEstado())});
        }
        int fila = antes == null ? -1 : visibles.indexOf(antes);
        if (fila < 0 && !visibles.isEmpty()) {
            fila = 0;
        }
        if (fila >= 0) {
            int vista = tabla.convertRowIndexToView(fila);
            tabla.setRowSelectionInterval(vista, vista);
        }
        mostrarDetalle();
        alSeleccionar.run();
    }

    private void mostrarDetalle() {
        Torneo t = seleccionado();
        detalle.setText(t == null ? "" : historial(t));
        detalle.setCaretPosition(0);
    }

    /** Historial detallado: datos, cupos, participantes, encuentros, posiciones y premio. */
    public static String historial(Torneo t) {
        StringBuilder sb = new StringBuilder();
        sb.append(t.getNombre()).append("  (").append(Listas.texto(t.getEstado())).append(")\n");
        sb.append(Listas.texto(t.getTipo())).append(" | ").append(Listas.texto(t.getDeporte())).append(" ")
                .append(t.esDeConjunto() ? Listas.texto(t.getCategoria())
                        : Listas.texto(t.getNivel()) + ", " + Listas.texto(t.getModalidad()))
                .append(" | inicia ").append(t.getFechaInicio()).append('\n');
        sb.append("Cupos: ").append(t.getInscripciones().size()).append("/").append(t.getCupos())
                .append("  | preferenciales ocupados: ").append(t.preferencialesOcupados()).append("/")
                .append(t.cuposPreferenciales())
                .append(t.cuposPreferencialesLiberados(LocalDate.now()) ? " (liberados)"
                        : " (se liberan el " + t.getFechaLiberacionCupos() + ")")
                .append('\n');
        if (t.getTipo() == TipoTorneo.COMPETITIVO) {
            sb.append("Tarifa: ").append(UI.dinero(t.getTarifa())).append(" | recaudado: ")
                    .append(UI.dinero(t.totalRecaudado())).append(" | bolsa de premio: ")
                    .append(UI.dinero(t.bolsaPremio())).append('\n');
        }
        sb.append("\nPARTICIPANTES\n");
        for (InscripcionTorneo i : t.getInscripciones()) {
            sb.append("  - ").append(i.getNombre()).append(i.isPreferencial() ? "  [cupo preferencial]" : "")
                    .append("  | ranking ").append(i.getRanking()).append('\n');
        }
        if (!t.getEncuentros().isEmpty()) {
            sb.append("\nENCUENTROS\n");
            for (EncuentroTorneo e : t.getEncuentros()) {
                sb.append("  ").append(t.nombreRonda(e.getRonda())).append(": ").append(e).append('\n');
            }
        }
        if (t.getEstado() == EstadoTorneo.FINALIZADO) {
            sb.append("\nPOSICIONES\n");
            for (InscripcionTorneo i : t.getClasificacion()) {
                sb.append("  ").append(t.posicionDe(i)).append(". ").append(i.getNombre()).append('\n');
            }
            sb.append("\nPREMIO: ").append(t.getResumenPremio()).append('\n');
        }
        return sb.toString();
    }
}
