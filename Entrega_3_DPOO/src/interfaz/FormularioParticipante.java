package interfaz;

import java.awt.BorderLayout;
import java.util.Arrays;

import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JTextField;

import modelo.Club;
import modelo.Participante;
import modelo.ReglaNegocioException;
import modelo.TipoParticipante;
import modelo.Usuario;

/**
 * Formulario para indicar una persona de un torneo individual: un usuario del club (por
 * su codigo) o un estudiante o externo (por nombre y documento).
 */
public class FormularioParticipante extends JPanel {

    private static final long serialVersionUID = 1L;

    private final JComboBox<TipoParticipante> comboTipo =
            UI.combo(Arrays.asList(TipoParticipante.values()), Listas::texto);
    private final JTextField campoCodigo = UI.campo("");
    private final JTextField campoNombre = UI.campo("");
    private final JTextField campoDocumento = UI.campo("");

    public FormularioParticipante(String titulo) {
        super(new BorderLayout());
        comboTipo.addActionListener(e -> habilitar());
        add(UI.seccion(titulo, UI.formulario("Tipo:", comboTipo, "Codigo (socio o empleado):", campoCodigo,
                "Nombre (estudiante o externo):", campoNombre, "Documento:", campoDocumento)));
        habilitar();
    }

    private void habilitar() {
        TipoParticipante t = (TipoParticipante) comboTipo.getSelectedItem();
        boolean delClub = t == TipoParticipante.SOCIO || t == TipoParticipante.EMPLEADO;
        campoCodigo.setEnabled(delClub);
        campoNombre.setEnabled(!delClub);
        campoDocumento.setEnabled(!delClub);
    }

    public Participante leer(Club club) {
        TipoParticipante tipo = UI.seleccionado(comboTipo, "el tipo de participante");
        if (tipo == TipoParticipante.SOCIO || tipo == TipoParticipante.EMPLEADO) {
            int codigo = UI.entero(campoCodigo, "Codigo");
            for (Usuario u : club.getUsuarios()) {
                if (u.getCodigo() == codigo) {
                    Participante p = Participante.deUsuario(u);
                    if (p.getTipo() != tipo) {
                        throw new ReglaNegocioException("El codigo " + codigo + " no es de un "
                                + Listas.texto(tipo).toLowerCase());
                    }
                    return p;
                }
            }
            throw new ReglaNegocioException("No existe un usuario con el codigo " + codigo);
        }
        String nombre = UI.texto(campoNombre, "Nombre");
        String documento = UI.texto(campoDocumento, "Documento");
        return tipo == TipoParticipante.ESTUDIANTE ? Participante.estudiante(nombre, documento)
                : Participante.externo(nombre, documento);
    }

    public void limpiar() {
        campoCodigo.setText("");
        campoNombre.setText("");
        campoDocumento.setText("");
    }
}
