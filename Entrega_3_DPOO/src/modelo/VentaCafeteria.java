package modelo;

import java.util.Map;

public class VentaCafeteria extends Venta {

    private static final long serialVersionUID = 1L;

    private static final double TASA_CONSUMO = 0.08;

    private double impuestoConsumo;
    private double propina;  
    private double descuento;
   
    public VentaCafeteria(Socio socio, Map<Producto, Integer> productos, double porcentajePropina, int puntosUsar) {
        this(socio, productos, porcentajePropina, puntosUsar, 0);
    }

    /** Venta con un porcentaje de descuento (bono de torneo recreativo). */
    public VentaCafeteria(Socio socio, Map<Producto, Integer> productos, double porcentajePropina, int puntosUsar,
            double porcentajeDescuento) {
        super(socio, productos);
        this.puntosRedimidos = puntosUsar;
        this.descuento = redondear(subtotal * porcentajeDescuento);
        this.impuestoConsumo = redondear((subtotal - puntosUsar - descuento) * TASA_CONSUMO);
        this.propina = redondear(subtotal * porcentajePropina);
        terminar();
    }

    @Override
    public double calcularTotal() {
        return subtotal - puntosRedimidos - descuento + impuestoConsumo + propina;
    }

    public double getDescuento() { return descuento; }

    public double getImpuestoConsumo() { return impuestoConsumo; }
    public double getPropina() { return propina; }

    @Override
    public String toString() {
        return "CAFETERIA | " + super.toString() + " | puntos usados: " + puntosRedimidos
                + (descuento > 0 ? " | descuento bono: " + descuento : "") + " | impuesto consumo: " + impuestoConsumo + " | propina: " + propina;
    }
}
