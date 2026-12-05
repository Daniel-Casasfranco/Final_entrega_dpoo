package modelo;

import java.io.Serializable;

/**
 * Persona inscrita en un torneo individual. Puede ser un usuario del club (socio o
 * empleado) o alguien sin cuenta en el sistema: un estudiante de la universidad o una
 * persona externa, que se identifican por su documento.
 */
public class Participante implements Serializable {

    private static final long serialVersionUID = 1L;

    private final TipoParticipante tipo;
    private final Usuario usuario;
    private final String nombre;
    private final String documento;

    private Participante(TipoParticipante tipo, Usuario usuario, String nombre, String documento) {
        if (nombre == null || nombre.trim().isEmpty()) {
            throw new ReglaNegocioException("El participante debe tener nombre");
        }
        if (documento == null || documento.trim().isEmpty()) {
            throw new ReglaNegocioException("El participante debe tener documento");
        }
        this.tipo = tipo;
        this.usuario = usuario;
        this.nombre = nombre.trim();
        this.documento = documento.trim();
    }

    /** Participante que es usuario del club (socio o empleado). */
    public static Participante deUsuario(Usuario usuario) {
        if (usuario instanceof Socio) {
            return new Participante(TipoParticipante.SOCIO, usuario,
                    usuario.getNombre() + " " + usuario.getApellido(), "C" + usuario.getCodigo());
        }
        if (usuario instanceof Empleado) {
            return new Participante(TipoParticipante.EMPLEADO, usuario,
                    usuario.getNombre() + " " + usuario.getApellido(), "C" + usuario.getCodigo());
        }
        throw new ReglaNegocioException("Solo socios y empleados pueden participar en torneos");
    }

    public static Participante estudiante(String nombre, String documento) {
        return new Participante(TipoParticipante.ESTUDIANTE, null, nombre, documento);
    }

    public static Participante externo(String nombre, String documento) {
        return new Participante(TipoParticipante.EXTERNO, null, nombre, documento);
    }

    public boolean esMismaPersona(Participante otro) {
        if (otro == null) {
            return false;
        }
        if (usuario != null || otro.usuario != null) {
            return usuario == otro.usuario;
        }
        return documento.equalsIgnoreCase(otro.documento);
    }

    public TipoParticipante getTipo() { return tipo; }
    public Usuario getUsuario() { return usuario; }
    public String getNombre() { return nombre; }
    public String getDocumento() { return documento; }

    @Override
    public String toString() {
        return nombre + " (" + tipo.name().toLowerCase() + ")";
    }
}
