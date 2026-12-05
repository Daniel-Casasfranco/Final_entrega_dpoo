package modelo;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Torneo interno del club, recreativo o competitivo, de un deporte de conjunto (se
 * inscriben equipos) o de una disciplina individual (se inscriben jugadores o parejas).
 * Se juega como un cuadro de eliminacion directa.
 */
public class Torneo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Parte de los cupos reservada para los mejores del ranking. */
    public static final double PORCENTAJE_PREFERENCIAL = 0.20;
    /** Parte de lo recaudado que se entrega como premio en un torneo competitivo. */
    public static final double PORCENTAJE_PREMIO = 0.70;
    /** Descuento del bono que reciben los ganadores de un torneo recreativo. */
    public static final double PORCENTAJE_BONO = 0.15;
    /** Dias antes del inicio en que los cupos preferenciales no usados se liberan. */
    public static final int DIAS_LIBERACION = 2;

    private final int id;
    private final String nombre;
    private final TipoTorneo tipo;
    private final Deporte deporte;
    private final Categoria categoria;
    private final Nivel nivel;
    private final Modalidad modalidad;
    private final int cupos;
    private final LocalDate fechaInicio;
    private final double tarifa;

    private final List<InscripcionTorneo> inscripciones = new ArrayList<>();
    private final List<EncuentroTorneo> encuentros = new ArrayList<>();
    private EstadoTorneo estado = EstadoTorneo.INSCRIPCIONES_ABIERTAS;
    private boolean cuposLiberados;
    private int rondas;
    private double premioEntregado;
    private String resumenPremio = "";

    public Torneo(int id, String nombre, TipoTorneo tipo, Deporte deporte, Categoria categoria, Nivel nivel,
            Modalidad modalidad, int cupos, LocalDate fechaInicio, double tarifa) {
        if (nombre == null || nombre.trim().isEmpty()) {
            throw new ReglaNegocioException("El torneo debe tener nombre");
        }
        if (tipo == null || deporte == null || fechaInicio == null) {
            throw new ReglaNegocioException("Faltan datos del torneo");
        }
        if (cupos < 2) {
            throw new ReglaNegocioException("Un torneo necesita al menos 2 cupos");
        }
        if (esDeConjunto(deporte)) {
            if (categoria == null) {
                throw new ReglaNegocioException("Un torneo de deporte de conjunto debe tener categoria");
            }
        } else if (nivel == null || modalidad == null) {
            throw new ReglaNegocioException("Un torneo individual debe tener nivel y modalidad");
        }
        if (tipo == TipoTorneo.COMPETITIVO && tarifa <= 0) {
            throw new ReglaNegocioException("Un torneo competitivo debe tener tarifa de inscripcion");
        }
        if (tipo == TipoTorneo.RECREATIVO && tarifa != 0) {
            throw new ReglaNegocioException("Un torneo recreativo no tiene costo de inscripcion");
        }
        this.id = id;
        this.nombre = nombre.trim();
        this.tipo = tipo;
        this.deporte = deporte;
        this.categoria = esDeConjunto(deporte) ? categoria : null;
        this.nivel = esDeConjunto(deporte) ? null : nivel;
        this.modalidad = esDeConjunto(deporte) ? null : modalidad;
        this.cupos = cupos;
        this.fechaInicio = fechaInicio;
        this.tarifa = tarifa;
    }

    public static boolean esDeConjunto(Deporte deporte) {
        return deporte == Deporte.FUTBOL || deporte == Deporte.BALONCESTO || deporte == Deporte.VOLEIBOL;
    }

    public boolean esDeConjunto() {
        return esDeConjunto(deporte);
    }

    /** Personas por inscripcion en un torneo individual: 1 en sencillos, 2 en dobles. */
    public int integrantesPorInscripcion() {
        return modalidad == Modalidad.DOBLES ? 2 : 1;
    }

    // ------------------------------------------------------------------
    // Cupos
    // ------------------------------------------------------------------

    public int cuposPreferenciales() {
        return (int) Math.ceil(cupos * PORCENTAJE_PREFERENCIAL);
    }

    public LocalDate getFechaLiberacionCupos() {
        return fechaInicio.minusDays(DIAS_LIBERACION);
    }

    public boolean cuposPreferencialesLiberados(LocalDate hoy) {
        return cuposLiberados || !hoy.isBefore(getFechaLiberacionCupos());
    }

    public int preferencialesOcupados() {
        int n = 0;
        for (InscripcionTorneo i : inscripciones) {
            if (i.isPreferencial()) {
                n++;
            }
        }
        return n;
    }

    public int regularesOcupados() {
        return inscripciones.size() - preferencialesOcupados();
    }

    /** Cupos que puede tomar alguien que no esta entre los mejores del ranking. */
    public int cuposRegularesDisponibles(LocalDate hoy) {
        if (cuposPreferencialesLiberados(hoy)) {
            return cupos - inscripciones.size();
        }
        return Math.max(0, cupos - cuposPreferenciales() - regularesOcupados());
    }

    /** Cupos reservados que aun no se han tomado (0 si ya se liberaron). */
    public int cuposPreferencialesDisponibles(LocalDate hoy) {
        if (cuposPreferencialesLiberados(hoy)) {
            return 0;
        }
        return cuposPreferenciales() - preferencialesOcupados();
    }

    void liberarCupos() {
        if (estado != EstadoTorneo.INSCRIPCIONES_ABIERTAS) {
            throw new ReglaNegocioException("El torneo ya inicio");
        }
        cuposLiberados = true;
    }

    // ------------------------------------------------------------------
    // Inscripcion y retiro (las validaciones de personas las hace Club)
    // ------------------------------------------------------------------

    void agregar(InscripcionTorneo inscripcion, boolean candidatoPreferencial, int ranking, LocalDate hoy) {
        if (estado != EstadoTorneo.INSCRIPCIONES_ABIERTAS) {
            throw new ReglaNegocioException("Las inscripciones del torneo estan cerradas");
        }
        if (inscripciones.size() >= cupos) {
            throw new ReglaNegocioException("El torneo no tiene cupos disponibles");
        }
        boolean usaPreferencial = candidatoPreferencial && preferencialesOcupados() < cuposPreferenciales();
        if (!usaPreferencial && cuposRegularesDisponibles(hoy) <= 0) {
            throw new ReglaNegocioException("Los cupos regulares estan llenos; los "
                    + cuposPreferencialesDisponibles(hoy) + " restantes estan reservados para los mejores del ranking"
                    + " hasta el " + getFechaLiberacionCupos());
        }
        inscripcion.setPreferencial(usaPreferencial);
        inscripcion.setRanking(ranking);
        inscripcion.setTarifaPagada(tipo == TipoTorneo.COMPETITIVO ? tarifa * inscripcion.personasQuePagan() : 0);
        inscripciones.add(inscripcion);
    }

    void retirar(InscripcionTorneo inscripcion) {
        if (estado != EstadoTorneo.INSCRIPCIONES_ABIERTAS) {
            throw new ReglaNegocioException("Solo es posible retirarse antes de que el torneo inicie");
        }
        if (!inscripciones.remove(inscripcion)) {
            throw new ReglaNegocioException("La inscripcion no pertenece a este torneo");
        }
    }

    public double totalRecaudado() {
        double total = 0;
        for (InscripcionTorneo i : inscripciones) {
            total += i.getTarifaPagada();
        }
        return total;
    }

    /** Premio en efectivo del campeon de un torneo competitivo, segun lo recaudado. */
    public double bolsaPremio() {
        return tipo == TipoTorneo.COMPETITIVO ? Math.round(totalRecaudado() * PORCENTAJE_PREMIO) : 0;
    }

    // ------------------------------------------------------------------
    // Cuadro de eliminacion
    // ------------------------------------------------------------------

    /**
     * Genera el cuadro. Los participantes se ordenan por ranking: el mejor juega contra el
     * peor, el segundo contra el penultimo, etc. Si no son potencia de 2, los mejores pasan
     * directo a la segunda ronda.
     */
    void iniciar() {
        if (estado != EstadoTorneo.INSCRIPCIONES_ABIERTAS) {
            throw new ReglaNegocioException("El torneo ya fue iniciado");
        }
        if (inscripciones.size() < 2) {
            throw new ReglaNegocioException("Se necesitan al menos 2 inscritos para iniciar el torneo");
        }
        List<InscripcionTorneo> sembrados = new ArrayList<>(inscripciones);
        sembrados.sort(Comparator.comparingInt(InscripcionTorneo::getRanking).reversed());

        int tamano = 1;
        rondas = 0;
        while (tamano < sembrados.size()) {
            tamano *= 2;
            rondas++;
        }
        encuentros.clear();
        for (int r = 1; r <= rondas; r++) {
            int partidos = tamano >> r;
            for (int n = 1; n <= partidos; n++) {
                encuentros.add(new EncuentroTorneo(r, n));
            }
        }
        // Orden clasico de un cuadro: 1v8, 4v5, 2v7, 3v6... asi el 1 y el 2 solo se cruzan en la final
        List<Integer> orden = ordenSiembra(tamano);
        for (int k = 0; k < tamano / 2; k++) {
            int s1 = orden.get(2 * k) - 1;
            int s2 = orden.get(2 * k + 1) - 1;
            InscripcionTorneo a = sembrados.get(s1); // s1 siempre es el mejor de los dos y existe
            InscripcionTorneo b = s2 < sembrados.size() ? sembrados.get(s2) : null;
            EncuentroTorneo e = buscar(1, k + 1);
            e.asignar(a, b);
            if (b == null) {
                e.pasarDirecto();
                avanzar(e);
            }
        }
        estado = EstadoTorneo.EN_CURSO;
    }

    /** Posiciones de siembra en el cuadro: para 8 devuelve [1, 8, 4, 5, 2, 7, 3, 6]. */
    static List<Integer> ordenSiembra(int tamano) {
        List<Integer> orden = new ArrayList<>();
        orden.add(1);
        for (int n = 1; n < tamano; n *= 2) {
            List<Integer> siguiente = new ArrayList<>();
            for (int s : orden) {
                siguiente.add(s);
                siguiente.add(2 * n + 1 - s);
            }
            orden = siguiente;
        }
        return orden;
    }

    private EncuentroTorneo buscar(int ronda, int numero) {
        for (EncuentroTorneo e : encuentros) {
            if (e.getRonda() == ronda && e.getNumero() == numero) {
                return e;
            }
        }
        return null;
    }

    private void avanzar(EncuentroTorneo e) {
        if (e.getRonda() == rondas) {
            return;
        }
        EncuentroTorneo siguiente = buscar(e.getRonda() + 1, (e.getNumero() + 1) / 2);
        if (e.getNumero() % 2 == 1) {
            siguiente.asignar(e.getGanador(), siguiente.getVisitante());
        } else {
            siguiente.asignar(siguiente.getLocal(), e.getGanador());
        }
    }

    /** Registra el marcador de un encuentro. Devuelve true si con el se termina el torneo. */
    boolean registrarResultado(EncuentroTorneo encuentro, int marcador1, int marcador2) {
        if (estado != EstadoTorneo.EN_CURSO) {
            throw new ReglaNegocioException("El torneo no esta en curso");
        }
        if (!encuentros.contains(encuentro)) {
            throw new ReglaNegocioException("El encuentro no pertenece al torneo");
        }
        encuentro.registrarResultado(marcador1, marcador2);
        if (encuentro.getRonda() == rondas) {
            estado = EstadoTorneo.FINALIZADO;
            return true;
        }
        avanzar(encuentro);
        return false;
    }

    void registrarPremio(double premio, String resumen) {
        this.premioEntregado = premio;
        this.resumenPremio = resumen;
    }

    public List<EncuentroTorneo> getEncuentrosPendientes() {
        List<EncuentroTorneo> pendientes = new ArrayList<>();
        for (EncuentroTorneo e : encuentros) {
            if (e.pendiente()) {
                pendientes.add(e);
            }
        }
        return pendientes;
    }

    public InscripcionTorneo getCampeon() {
        if (estado != EstadoTorneo.FINALIZADO) {
            return null;
        }
        return buscar(rondas, 1).getGanador();
    }

    /**
     * Posicion final: 1 el campeon, 2 el finalista, 3 los que perdieron en semifinal,
     * 5 los de cuartos, etc. Devuelve 0 si aun no se sabe.
     */
    public int posicionDe(InscripcionTorneo inscripcion) {
        if (inscripcion == getCampeon()) {
            return 1;
        }
        for (EncuentroTorneo e : encuentros) {
            if (e.getPerdedor() == inscripcion) {
                return (1 << (rondas - e.getRonda())) + 1;
            }
        }
        return 0;
    }

    /** Inscritos ordenados por posicion (los que siguen en juego van al final). */
    public List<InscripcionTorneo> getClasificacion() {
        List<InscripcionTorneo> lista = new ArrayList<>(inscripciones);
        lista.sort(Comparator.comparingInt((InscripcionTorneo i) -> {
            int p = posicionDe(i);
            return p == 0 ? Integer.MAX_VALUE : p;
        }));
        return lista;
    }

    public String nombreRonda(int ronda) {
        int faltan = rondas - ronda;
        switch (faltan) {
            case 0: return "Final";
            case 1: return "Semifinal";
            case 2: return "Cuartos de final";
            case 3: return "Octavos de final";
            default: return "Ronda " + ronda;
        }
    }

    // ------------------------------------------------------------------

    public int getId() { return id; }
    public String getNombre() { return nombre; }
    public TipoTorneo getTipo() { return tipo; }
    public Deporte getDeporte() { return deporte; }
    public Categoria getCategoria() { return categoria; }
    public Nivel getNivel() { return nivel; }
    public Modalidad getModalidad() { return modalidad; }
    public int getCupos() { return cupos; }
    public LocalDate getFechaInicio() { return fechaInicio; }
    public double getTarifa() { return tarifa; }
    public EstadoTorneo getEstado() { return estado; }
    public int getRondas() { return rondas; }
    public double getPremioEntregado() { return premioEntregado; }
    public String getResumenPremio() { return resumenPremio; }
    public List<InscripcionTorneo> getInscripciones() { return new ArrayList<>(inscripciones); }
    public List<EncuentroTorneo> getEncuentros() { return new ArrayList<>(encuentros); }

    public String descripcionCategoria() {
        if (esDeConjunto()) {
            return categoria.name();
        }
        return nivel.name() + " - " + modalidad.name();
    }

    @Override
    public String toString() {
        return "#" + id + " " + nombre + " | " + tipo + " | " + deporte + " " + descripcionCategoria()
                + " | inicia " + fechaInicio + " | " + inscripciones.size() + "/" + cupos + " | " + estado;
    }
}
