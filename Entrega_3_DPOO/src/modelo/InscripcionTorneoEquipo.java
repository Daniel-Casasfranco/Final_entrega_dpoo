package modelo;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class InscripcionTorneoEquipo extends InscripcionTorneo {

    private static final long serialVersionUID = 1L;

    private final Equipo equipo;

    public InscripcionTorneoEquipo(Equipo equipo, LocalDate fecha) {
        super(fecha);
        this.equipo = equipo;
    }

    public Equipo getEquipo() {
        return equipo;
    }

    @Override
    public String getNombre() {
        return equipo.getNombre();
    }

    @Override
    public List<Socio> sociosBeneficiarios(Club club) {
        List<Socio> socios = new ArrayList<>();
        for (Jugador j : equipo.getJugadores()) {
            for (Usuario u : club.getUsuarios()) {
                if (u instanceof Socio && u.getCodigo() == j.getCodigo() && !socios.contains(u)) {
                    socios.add((Socio) u);
                }
            }
        }
        return socios;
    }

    @Override
    public int personasQuePagan() {
        return 1; // la tarifa de un equipo se cobra una sola vez
    }

    @Override
    public int personasConPremio() {
        return 1;
    }

    @Override
    public int totalPersonas() {
        return 1;
    }
}
