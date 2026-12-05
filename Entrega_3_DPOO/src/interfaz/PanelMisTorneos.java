package interfaz;

import java.awt.BorderLayout;

import javax.swing.JCheckBox;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.table.DefaultTableModel;

import modelo.BonoDescuento;
import modelo.Club;
import modelo.InscripcionTorneo;
import modelo.Modalidad;
import modelo.ReglaNegocioException;
import modelo.Socio;
import modelo.TipoTorneo;
import modelo.Torneo;
import modelo.Usuario;

/**
 * Torneos para socios y empleados: consultar, inscribirse (con pareja en dobles),
 * retirarse antes del inicio y ver los bonos ganados.
 */
public class PanelMisTorneos extends PanelClub {

    private static final long serialVersionUID = 1L;

    private final VistaTorneos vista;
    private final JCheckBox conPareja = new JCheckBox("Inscribirme con esta pareja (torneos de dobles)");
    private final FormularioParticipante pareja = new FormularioParticipante("Mi pareja");
    private final DefaultTableModel modeloBonos = UI.modeloTabla("Torneo", "Descuento", "Emitido", "Estado");

    public PanelMisTorneos(Club club, Usuario usuario) {
        super(club, usuario);
        this.vista = new VistaTorneos(club);
        add(UI.titulo("Torneos internos"), BorderLayout.NORTH);

        JPanel acciones = new JPanel(new BorderLayout(6, 6));
        JPanel inscribir = new JPanel(new BorderLayout(4, 4));
        inscribir.add(conPareja, BorderLayout.NORTH);
        inscribir.add(pareja, BorderLayout.CENTER);
        inscribir.add(UI.formulario(UI.boton("Inscribirme en el torneo seleccionado", e -> inscribirme()),
                UI.boton("Retirarme del torneo seleccionado", e -> retirarme())), BorderLayout.SOUTH);
        acciones.add(UI.seccion("Inscripcion", inscribir), BorderLayout.NORTH);
        if (usuario instanceof Socio) {
            acciones.add(UI.seccion("Mis bonos de descuento (se usan en la tienda o la cafeteria)",
                    UI.scroll(UI.tabla(modeloBonos))), BorderLayout.CENTER);
        }

        JSplitPane division = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, vista, acciones);
        division.setResizeWeight(0.6);
        add(division, BorderLayout.CENTER);
    }

    private Torneo torneo() {
        Torneo t = vista.seleccionado();
        if (t == null) {
            throw new ReglaNegocioException("Seleccione un torneo en la tabla");
        }
        return t;
    }

    private void inscribirme() {
        InscripcionTorneo[] ins = new InscripcionTorneo[1];
        if (UI.ejecutar(this, () -> {
            Torneo t = torneo();
            boolean dobles = t.getModalidad() == Modalidad.DOBLES;
            ins[0] = club.inscribirseEnTorneo(usuario.getCodigo(), t,
                    dobles && conPareja.isSelected() ? pareja.leer(club) : null);
        }, null)) {
            Torneo t = vista.seleccionado();
            UI.info(this, "Inscripcion realizada" + (ins[0].isPreferencial() ? " en un cupo preferencial" : "")
                    + (t.getTipo() == TipoTorneo.COMPETITIVO ? "\nTarifa: " + UI.dinero(ins[0].getTarifaPagada())
                            : ""));
            pareja.limpiar();
            actualizar();
        }
    }

    private void retirarme() {
        if (UI.ejecutar(this, () -> club.retirarseDeTorneo(usuario.getCodigo(), torneo()),
                "Se retiro del torneo y libero su cupo")) {
            actualizar();
        }
    }

    @Override
    public void actualizar() {
        vista.actualizar();
        modeloBonos.setRowCount(0);
        if (usuario instanceof Socio) {
            for (BonoDescuento b : ((Socio) usuario).getBonos()) {
                modeloBonos.addRow(new Object[] {b.getTorneo(), Math.round(b.getPorcentaje() * 100) + "%",
                    b.getFechaEmision(), b.isUsado() ? "Usado" : "Disponible"});
            }
        }
    }
}
