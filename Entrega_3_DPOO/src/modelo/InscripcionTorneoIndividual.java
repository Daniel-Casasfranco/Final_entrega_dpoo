package modelo;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Un jugador (sencillos) o una pareja (dobles) inscritos en un torneo individual. */
public class InscripcionTorneoIndividual extends InscripcionTorneo {

    private static final long serialVersionUID = 1L;

    private final List<Participante> integrantes;

    public InscripcionTorneoIndividual(List<Participante> integrantes, LocalDate fecha) {
        super(fecha);
        this.integrantes = new ArrayList<>(integrantes);
    }

    public List<Participante> getIntegrantes() {
        return new ArrayList<>(integrantes);
    }

    public boolean incluye(Participante p) {
        for (Participante i : integrantes) {
            if (i.esMismaPersona(p)) {
                return true;
            }
        }
        return false;
    }

    public boolean incluyeUsuario(Usuario u) {
        for (Participante i : integrantes) {
            if (i.getUsuario() == u) {
                return true;
            }
        }
        return false;
    }

    public boolean tieneExterno() {
        for (Participante i : integrantes) {
            if (i.getTipo() == TipoParticipante.EXTERNO) {
                return true;
            }
        }
        return false;
    }

    @Override
    public String getNombre() {
        StringBuilder sb = new StringBuilder();
        for (Participante p : integrantes) {
            if (sb.length() > 0) {
                sb.append(" / ");
            }
            sb.append(p.getNombre());
        }
        return sb.toString();
    }

    @Override
    public List<Socio> sociosBeneficiarios(Club club) {
        List<Socio> socios = new ArrayList<>();
        for (Participante p : integrantes) {
            if (p.getTipo() == TipoParticipante.SOCIO) {
                socios.add((Socio) p.getUsuario());
            }
        }
        return socios;
    }

    @Override
    public int personasQuePagan() {
        int n = 0;
        for (Participante p : integrantes) {
            if (p.getTipo() != TipoParticipante.EMPLEADO) {
                n++;
            }
        }
        return n;
    }

    @Override
    public int personasConPremio() {
        return personasQuePagan();
    }

    @Override
    public int totalPersonas() {
        return integrantes.size();
    }
}
