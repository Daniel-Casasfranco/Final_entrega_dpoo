package modelo;

import java.io.Serializable;

/**
 * Un partido del cuadro de eliminacion. Si {@code visitante} es null, el local pasa
 * directo a la siguiente ronda (bye).
 */
public class EncuentroTorneo implements Serializable {

    private static final long serialVersionUID = 1L;

    private final int ronda;
    private final int numero;
    private InscripcionTorneo local;
    private InscripcionTorneo visitante;
    private Integer marcadorLocal;
    private Integer marcadorVisitante;
    private InscripcionTorneo ganador;

    public EncuentroTorneo(int ronda, int numero) {
        this.ronda = ronda;
        this.numero = numero;
    }

    void asignar(InscripcionTorneo local, InscripcionTorneo visitante) {
        this.local = local;
        this.visitante = visitante;
    }

    void pasarDirecto() {
        this.ganador = local != null ? local : visitante;
    }

    void registrarResultado(int marcador1, int marcador2) {
        if (ganador != null) {
            throw new ReglaNegocioException("El encuentro ya tiene resultado");
        }
        if (local == null || visitante == null) {
            throw new ReglaNegocioException("El encuentro aun no tiene sus dos participantes");
        }
        if (marcador1 < 0 || marcador2 < 0) {
            throw new ReglaNegocioException("El marcador no puede ser negativo");
        }
        if (marcador1 == marcador2) {
            throw new ReglaNegocioException("En un cuadro de eliminacion debe haber un ganador");
        }
        this.marcadorLocal = marcador1;
        this.marcadorVisitante = marcador2;
        this.ganador = marcador1 > marcador2 ? local : visitante;
    }

    public boolean esBye() {
        return ganador != null && marcadorLocal == null;
    }

    public boolean pendiente() {
        return ganador == null && local != null && visitante != null;
    }

    public InscripcionTorneo getPerdedor() {
        if (ganador == null || esBye()) {
            return null;
        }
        return ganador == local ? visitante : local;
    }

    public int getRonda() { return ronda; }
    public int getNumero() { return numero; }
    public InscripcionTorneo getLocal() { return local; }
    public InscripcionTorneo getVisitante() { return visitante; }
    public Integer getMarcadorLocal() { return marcadorLocal; }
    public Integer getMarcadorVisitante() { return marcadorVisitante; }
    public InscripcionTorneo getGanador() { return ganador; }

    @Override
    public String toString() {
        String a = local == null ? "(por definir)" : local.getNombre();
        String b = visitante == null ? (esBye() ? "(pasa directo)" : "(por definir)") : visitante.getNombre();
        String marcador = marcadorLocal == null ? "" : " " + marcadorLocal + " - " + marcadorVisitante;
        return "Ronda " + ronda + " #" + numero + ": " + a + " vs " + b + marcador
                + (ganador != null && !esBye() ? " | gana " + ganador.getNombre() : "");
    }
}
