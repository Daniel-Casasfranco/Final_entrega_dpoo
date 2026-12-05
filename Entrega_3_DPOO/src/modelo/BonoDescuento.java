package modelo;

import java.io.Serializable;
import java.time.LocalDate;

/** Bono ganado en un torneo recreativo. Se usa una vez en la tienda o la cafeteria. */
public class BonoDescuento implements Serializable {

    private static final long serialVersionUID = 1L;

    private final Socio socio;
    private final String torneo;
    private final double porcentaje;
    private final LocalDate fechaEmision;
    private boolean usado;

    public BonoDescuento(Socio socio, String torneo, double porcentaje, LocalDate fechaEmision) {
        if (porcentaje <= 0 || porcentaje >= 1) {
            throw new IllegalArgumentException("El porcentaje del bono debe estar entre 0 y 1");
        }
        this.socio = socio;
        this.torneo = torneo;
        this.porcentaje = porcentaje;
        this.fechaEmision = fechaEmision;
    }

    void marcarUsado() {
        this.usado = true;
    }

    public Socio getSocio() { return socio; }
    public String getTorneo() { return torneo; }
    public double getPorcentaje() { return porcentaje; }
    public LocalDate getFechaEmision() { return fechaEmision; }
    public boolean isUsado() { return usado; }

    @Override
    public String toString() {
        return Math.round(porcentaje * 100) + "% - torneo " + torneo + (usado ? " (usado)" : "");
    }
}
