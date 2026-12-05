package modelo;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.List;

/** Inscripcion de un equipo o de un jugador (o pareja) en un torneo interno. */
public abstract class InscripcionTorneo implements Serializable {

    private static final long serialVersionUID = 1L;

    private final LocalDate fecha;
    private boolean preferencial;
    private double tarifaPagada;
    /** Ranking usado para ordenar el cuadro (mayor = mejor). */
    private int ranking;

    protected InscripcionTorneo(LocalDate fecha) {
        this.fecha = fecha;
    }

    public abstract String getNombre();

    /** Socios que reciben el bono si esta inscripcion gana un torneo recreativo. */
    public abstract List<Socio> sociosBeneficiarios(Club club);

    /** Cuantas personas de la inscripcion pagan la tarifa (los empleados no pagan). */
    public abstract int personasQuePagan();

    /** Cuantas personas de la inscripcion pueden recibir premio en efectivo. */
    public abstract int personasConPremio();

    public abstract int totalPersonas();

    public LocalDate getFecha() { return fecha; }
    public boolean isPreferencial() { return preferencial; }
    public double getTarifaPagada() { return tarifaPagada; }
    public int getRanking() { return ranking; }

    void setPreferencial(boolean preferencial) { this.preferencial = preferencial; }
    void setTarifaPagada(double tarifa) { this.tarifaPagada = tarifa; }
    void setRanking(int ranking) { this.ranking = ranking; }

    @Override
    public String toString() {
        return getNombre();
    }
}
