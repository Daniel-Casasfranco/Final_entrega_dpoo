package interfazconsola;

import java.io.PrintStream;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import interfaz.Listas;
import interfaz.graficas.DatosGraficas;
import modelo.*;

/** Disciplinas individuales del socio: inscripcion, ranking y practicas. */
class MenuPracticas extends MenuBase {

    MenuPracticas(Club club, Usuario usuario, Entrada in, PrintStream out) {
        super(club, usuario, in, out);
    }

    private Socio socio() {
        return (Socio) usuario;
    }

    private Deporte elegirDisciplina() {
        return in.elegir("Disciplinas", Arrays.asList(Listas.DISCIPLINAS_INDIVIDUALES), Deporte::name);
    }

    void inscribirme() {
        Deporte d = elegirDisciplina();
        Nivel n = d == null ? null : in.elegirEnum("Nivel", Nivel.values());
        if (n != null) {
            new InscripcionDisciplina(socio(), d, n);
            club.guardar();
            ok("Inscrito en " + d + " con nivel " + n + " (ranking inicial 1000)");
        }
    }

    void ranking() {
        Deporte d = elegirDisciplina();
        if (d == null) {
            return;
        }
        List<InscripcionDisciplina> lista = new ArrayList<>();
        for (Socio s : DatosGraficas.sociosDeDisciplina(club, d)) {
            lista.add(DatosGraficas.inscripcion(s, d));
        }
        lista.sort((a, b) -> Integer.compare(b.getPuntajeRanking(), a.getPuntajeRanking()));
        titulo("Ranking de " + d);
        int puesto = 1;
        for (InscripcionDisciplina i : lista) {
            out.println("  " + puesto++ + ". " + nombre(i.getSocio()) + " | " + i.getNivel() + " | "
                    + i.getPuntajeRanking() + (i.getSocio() == usuario ? "  <- usted" : ""));
        }
    }

    void programar() {
        Deporte d = elegirDisciplina();
        if (d == null) {
            return;
        }
        InscripcionDisciplina propia = DatosGraficas.inscripcion(socio(), d);
        if (propia == null) {
            throw new ReglaNegocioException("Primero inscribase en " + d);
        }
        Modalidad m = in.elegirEnum("Modalidad", Modalidad.values());
        if (m == null) {
            return;
        }
        List<InscripcionDisciplina> otros = new ArrayList<>();
        for (Socio s : DatosGraficas.sociosDeDisciplina(club, d)) {
            if (s != usuario) {
                otros.add(DatosGraficas.inscripcion(s, d));
            }
        }
        List<InscripcionDisciplina> participantes = new ArrayList<>();
        participantes.add(propia);
        int faltan = m == Modalidad.SENCILLOS ? 1 : 3;
        for (int k = 0; k < faltan; k++) {
            String rol = m == Modalidad.SENCILLOS ? "Rival" : k == 0 ? "Su pareja" : "Rival " + k;
            InscripcionDisciplina i = in.elegir(rol, otros, x -> nombre(x.getSocio()) + " (" + x.getNivel() + ")");
            if (i == null) {
                return;
            }
            otros.remove(i);
            participantes.add(i);
        }
        club.programarPractica(participantes, m, in.fecha("Fecha", LocalDate.now()));
        ok("Practica programada");
    }

    /** Lo usan los socios que jugaron la practica y los entrenadores (HU-09, RF-25). */
    void registrarResultado() {
        List<PartidoPractica> pendientes = new ArrayList<>();
        for (Partido p : club.getPartidos()) {
            if (p instanceof PartidoPractica && !((PartidoPractica) p).resuelto()) {
                // El entrenador ve todas las practicas pendientes (HU-09); el socio, solo las suyas
                boolean participa = usuario instanceof Entrenador;
                for (InscripcionDisciplina i : ((PartidoPractica) p).getParticipantes()) {
                    participa |= i.getSocio() == usuario;
                }
                if (participa) {
                    pendientes.add((PartidoPractica) p);
                }
            }
        }
        PartidoPractica p = in.elegir("Practicas sin resultado", pendientes,
                x -> x.getFecha() + " " + x.getDeporte() + " " + x.getModalidad());
        if (p == null) {
            return;
        }
        boolean mesa = p.getDeporte() == Deporte.TENIS_DE_MESA;
        Map<InscripcionDisciplina, Map<String, Integer>> datos = new HashMap<>();
        for (InscripcionDisciplina i : p.getParticipantes()) {
            out.println(nombre(i.getSocio()) + ":");
            Map<String, Integer> v = new HashMap<>();
            v.put("sets", in.entero("Sets ganados", 0, 7));
            if (mesa) {
                v.put("puntosTotales", in.entero("Puntos totales", 0, 999));
            } else {
                v.put("games", in.entero("Games", 0, 99));
                v.put("aces", in.entero("Aces", 0, 99));
                v.put("erroresNoForzados", in.entero("Errores no forzados", 0, 999));
            }
            datos.put(i, v);
        }
        club.registrarPractica(p, datos);
        StringBuilder rankings = new StringBuilder();
        for (InscripcionDisciplina i : p.getParticipantes()) {
            rankings.append(" | ").append(nombre(i.getSocio())).append(": ").append(i.getPuntajeRanking());
        }
        ok("Resultado registrado. Ranking actualizado" + rankings);
    }

    void vincularEntrenador() {
        Entrenador e = in.elegir("Entrenadores", Listas.entrenadores(club), Listas::nombre);
        if (e != null) {
            club.vincularSocioEntrenador(usuario.getCodigo(), e.getCodigo());
            ok("Cuenta vinculada como entrenador");
        }
    }
}
