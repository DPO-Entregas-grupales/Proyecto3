package Modelo;

import java.text.Normalizer;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;

import Deportes.Competencia;
import Deportes.Deporte;
import Deportes.Equipo;
import Deportes.InscripcionCompetencia;
import Deportes.InscripcionIndividual;
import Estadisticas.Estadistica;
import Estadisticas.EstadisticaBaloncesto;
import Estadisticas.EstadisticaFutbol;
import Estadisticas.EstadisticaVoleibol;
import Partidos.Partido;
import Partidos.PartidoCompetencia;
import Partidos.PartidoIndividual;
import Partidos.PartidoInterno;
import SesionEntrenamiento.AsistenciaEvaluacion;
import SesionEntrenamiento.SesionEntrenamiento;
import Tienda.Venta;
import Usuarios.Administrador;
import Usuarios.Entrenador;
import Usuarios.Fisioterapeuta;
import Usuarios.Invitado;
import Usuarios.Socio;
import Usuarios.Usuario;

/**
 * Calcula los datos que muestran las gráficas de la interfaz. No dibuja nada ni depende de Swing:
 * recibe filtros, lee el club y la tienda, y devuelve números y etiquetas. Así los cálculos se
 * pueden probar con JUnit y la interfaz solo se encarga de pintarlos.
 */
public class AnalisisClub {

    // Filtro de tipo de partido
    public static final int PARTIDOS_TODOS = 0;
    public static final int PARTIDOS_INTERNOS = 1;
    public static final int PARTIDOS_COMPETENCIA = 2;

    // Filtro de tipo de venta
    public static final int VENTAS_TODAS = 0;
    public static final int VENTAS_TIENDA = 1;
    public static final int VENTAS_CAFETERIA = 2;

    // Filtro de cliente
    public static final int CLIENTE_TODOS = 0;
    public static final int CLIENTE_SOCIOS = 1;
    public static final int CLIENTE_ENTRENADORES = 2;
    public static final int CLIENTE_FISIOTERAPEUTAS = 3;
    public static final int CLIENTE_ADMINISTRADORES = 4;
    public static final int CLIENTE_INVITADOS = 5;

    public static final String VICTORIAS = "Victorias";
    public static final String DERROTAS = "Derrotas";
    public static final String EMPATES = "Empates";

    /** Pares etiqueta y valor listos para graficar, en el orden en que se deben mostrar. */
    public static class Serie {
        private final List<String> etiquetas = new ArrayList<>();
        private final List<Double> valores = new ArrayList<>();

        public void agregar(String etiqueta, double valor) {
            etiquetas.add(etiqueta);
            valores.add(valor);
        }

        public List<String> getEtiquetas() {
            return etiquetas;
        }

        public List<Double> getValores() {
            return valores;
        }
    }

    /** Ingresos netos por día, uno para la tienda deportiva y otro para la cafetería. */
    public static class IngresosDiarios {
        private final LocalDate inicio;
        private final double[] tienda;
        private final double[] cafeteria;

        public IngresosDiarios(LocalDate inicio, double[] tienda, double[] cafeteria) {
            this.inicio = inicio;
            this.tienda = tienda;
            this.cafeteria = cafeteria;
        }

        public LocalDate getInicio() {
            return inicio;
        }

        public int getDias() {
            return tienda.length;
        }

        public double[] getTienda() {
            return tienda;
        }

        public double[] getCafeteria() {
            return cafeteria;
        }
    }

    /** Asistencia y notas por semana. Las semanas sin datos quedan en NaN. */
    public static class AsistenciaSemanal {
        private final LocalDate inicio;
        private final double[] porcentajeAsistio;
        private final double[] porcentajeTarde;
        private final double[] porcentajeFalto;
        private final double[] notaPromedio;

        public AsistenciaSemanal(LocalDate inicio, double[] asistio, double[] tarde, double[] falto, double[] notas) {
            this.inicio = inicio;
            this.porcentajeAsistio = asistio;
            this.porcentajeTarde = tarde;
            this.porcentajeFalto = falto;
            this.notaPromedio = notas;
        }

        public LocalDate getInicio() {
            return inicio;
        }

        public int getSemanas() {
            return notaPromedio.length;
        }

        public double[] getPorcentajeAsistio() {
            return porcentajeAsistio;
        }

        public double[] getPorcentajeTarde() {
            return porcentajeTarde;
        }

        public double[] getPorcentajeFalto() {
            return porcentajeFalto;
        }

        public double[] getNotaPromedio() {
            return notaPromedio;
        }
    }

    /** Una estadística que se puede graficar: de qué clase es y cómo se lee su valor. */
    public static class Metrica {
        private final String nombre;
        private final Class<? extends Estadistica> clase;
        private final ToIntFunction<Estadistica> lector;

        Metrica(String nombre, Class<? extends Estadistica> clase, ToIntFunction<Estadistica> lector) {
            this.nombre = nombre;
            this.clase = clase;
            this.lector = lector;
        }

        public String getNombre() {
            return nombre;
        }

        public Class<? extends Estadistica> getClase() {
            return clase;
        }

        public int leer(Estadistica e) {
            return lector.applyAsInt(e);
        }

        @Override
        public String toString() {
            return nombre;
        }
    }

    private static <T extends Estadistica> Metrica metrica(String nombre, Class<T> clase, ToIntFunction<T> lector) {
        return new Metrica(nombre, clase, e -> lector.applyAsInt(clase.cast(e)));
    }

    private static final List<Metrica> METRICAS = List.of(
            metrica("Goles", EstadisticaFutbol.class, EstadisticaFutbol::getGoles),
            metrica("Asistencias", EstadisticaFutbol.class, EstadisticaFutbol::getAsistencias),
            metrica("Tarjetas amarillas", EstadisticaFutbol.class, EstadisticaFutbol::getTarjetasAmarillas),
            metrica("Tarjetas rojas", EstadisticaFutbol.class, EstadisticaFutbol::getTarjetasRojas),
            metrica("Puntos", EstadisticaBaloncesto.class, EstadisticaBaloncesto::getPuntos),
            metrica("Rebotes", EstadisticaBaloncesto.class, EstadisticaBaloncesto::getRebotes),
            metrica("Aces", EstadisticaVoleibol.class, EstadisticaVoleibol::getAces),
            metrica("Bloqueos", EstadisticaVoleibol.class, EstadisticaVoleibol::getBloqueos));

    private final ClubDeportivoSeneca club;
    private final Tienda tienda;

    public AnalisisClub(ClubDeportivoSeneca club, Tienda tienda) {
        this.club = club;
        this.tienda = tienda;
    }

    // =====================================================================================
    // Utilidades de fechas y marcadores
    // =====================================================================================

    /** Convierte un texto AAAA-MM-DD en fecha. Devuelve null si el texto no tiene ese formato. */
    public static LocalDate leerFecha(String texto) {
        if (texto == null) {
            return null;
        }
        try {
            return LocalDate.parse(texto.trim());
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /** Una fecha cae en el rango si no hay límites, o si está entre los límites que sí se dieron. */
    public static boolean enRango(LocalDate fecha, LocalDate desde, LocalDate hasta) {
        if (desde == null && hasta == null) {
            return true;
        }
        if (fecha == null) {
            return false;
        }
        if (desde != null && fecha.isBefore(desde)) {
            return false;
        }
        if (hasta != null && fecha.isAfter(hasta)) {
            return false;
        }
        return true;
    }

    /** Convierte "2-1" en {2, 1}. Devuelve null si el texto no tiene ese formato. */
    public static int[] leerMarcador(String marcador) {
        if (marcador == null) {
            return null;
        }
        String[] partes = marcador.trim().split("-");
        if (partes.length != 2) {
            return null;
        }
        try {
            return new int[] {Integer.parseInt(partes[0].trim()), Integer.parseInt(partes[1].trim())};
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static boolean esFinalizado(Partido p) {
        return "Finalizado".equalsIgnoreCase(p.getEstadoPartido());
    }

    private static String sinTildes(String s) {
        return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase();
    }

    private static String nombreCompleto(Usuario u) {
        return u.getNombre() + " " + u.getApellido();
    }

    /** Suma un resultado (victoria, derrota o empate) según los puntos propios y los del rival. */
    private static void contar(Map<String, Double> resultados, int propios, int rival) {
        String clave = EMPATES;
        if (propios > rival) {
            clave = VICTORIAS;
        } else if (propios < rival) {
            clave = DERROTAS;
        }
        resultados.put(clave, resultados.get(clave) + 1);
    }

    private static Map<String, Double> resultadosVacios() {
        Map<String, Double> r = new LinkedHashMap<>();
        r.put(VICTORIAS, 0.0);
        r.put(DERROTAS, 0.0);
        r.put(EMPATES, 0.0);
        return r;
    }

    // =====================================================================================
    // 1. Pastel: victorias, derrotas y empates
    // =====================================================================================

    /** Resultados de un equipo en partidos finalizados. tipoPartido usa las constantes PARTIDOS_. */
    public Map<String, Double> resultadosEquipo(String nombreEquipo, int tipoPartido, LocalDate desde, LocalDate hasta) {
        Map<String, Double> resultados = resultadosVacios();
        for (Partido p : club.getPartidos().values()) {
            if (!esFinalizado(p) || !enRango(leerFecha(p.getFecha()), desde, hasta)) {
                continue;
            }
            // El marcador es "a-b": primero el equipo 1 (partido interno) o el del club (competencia)
            boolean primero;
            boolean esInterno = p instanceof PartidoInterno;
            boolean esCompetencia = p instanceof PartidoCompetencia;
            if (esInterno && tipoPartido != PARTIDOS_COMPETENCIA) {
                PartidoInterno interno = (PartidoInterno) p;
                if (interno.getEquipo1().getNombreEquipo().equals(nombreEquipo)) {
                    primero = true;
                } else if (interno.getEquipo2().getNombreEquipo().equals(nombreEquipo)) {
                    primero = false;
                } else {
                    continue;
                }
            } else if (esCompetencia && tipoPartido != PARTIDOS_INTERNOS
                    && ((PartidoCompetencia) p).getEquipo().getNombreEquipo().equals(nombreEquipo)) {
                primero = true;
            } else {
                continue;
            }
            int[] m = leerMarcador(p.getMarcadorFinal());
            if (m == null) {
                continue;
            }
            if (primero) {
                contar(resultados, m[0], m[1]);
            } else {
                contar(resultados, m[1], m[0]);
            }
        }
        return resultados;
    }

    /** Resultados de un jugador en partidos individuales finalizados. deporte null significa todos. */
    public Map<String, Double> resultadosJugador(String idJugador, String deporte, LocalDate desde, LocalDate hasta) {
        Map<String, Double> resultados = resultadosVacios();
        for (Partido p : club.getPartidos().values()) {
            if (!(p instanceof PartidoIndividual) || !esFinalizado(p) || !enRango(leerFecha(p.getFecha()), desde, hasta)) {
                continue;
            }
            PartidoIndividual pi = (PartidoIndividual) p;
            if (deporte != null && (pi.getDeporte() == null || !deporte.equals(pi.getDeporte().getNombreDeporte()))) {
                continue;
            }
            // El marcador individual es "sets del socio 1 - sets del socio 2"
            boolean esUno = pi.getSocio1() != null && pi.getSocio1().getIdUsuario().equals(idJugador);
            boolean esDos = pi.getSocio2() != null && pi.getSocio2().getIdUsuario().equals(idJugador);
            int[] m = leerMarcador(p.getMarcadorFinal());
            if ((!esUno && !esDos) || m == null) {
                continue;
            }
            if (esUno) {
                contar(resultados, m[0], m[1]);
            } else {
                contar(resultados, m[1], m[0]);
            }
        }
        return resultados;
    }

    // =====================================================================================
    // 2. Barras: estadística por jugador de un equipo
    // =====================================================================================

    /** Estadísticas que tiene sentido graficar para un equipo: las de su deporte y las que ya tiene registradas. */
    public List<Metrica> metricasDisponibles(Equipo equipo) {
        List<Metrica> r = new ArrayList<>();
        if (equipo == null) {
            return r;
        }
        String deporte = sinTildes(equipo.getDeporteEquipo().getNombreDeporte());
        for (Metrica m : METRICAS) {
            boolean porDeporte = false;
            if (m.getClase() == EstadisticaFutbol.class) {
                porDeporte = deporte.contains("futbol") || deporte.contains("futsal");
            } else if (m.getClase() == EstadisticaBaloncesto.class) {
                porDeporte = deporte.contains("baloncesto") || deporte.contains("basket");
            } else if (m.getClase() == EstadisticaVoleibol.class) {
                porDeporte = deporte.contains("voleibol") || deporte.contains("voley");
            }
            if (porDeporte || equipoTieneEstadisticas(equipo, m.getClase())) {
                r.add(m);
            }
        }
        return r;
    }

    private boolean equipoTieneEstadisticas(Equipo equipo, Class<? extends Estadistica> clase) {
        for (Estadistica e : club.getEstadisticas()) {
            if (clase.isInstance(e) && equipo.getSocios().contains(e.getSocio())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Suma de una estadística por cada jugador del equipo en los partidos que cumplen los filtros.
     * competencia null significa todas las competencias (solo aplica si el tipo es PARTIDOS_COMPETENCIA).
     */
    public Serie estadisticaPorJugador(Equipo equipo, Metrica metrica, int tipoPartido, String competencia,
            LocalDate desde, LocalDate hasta) {
        Map<Socio, Integer> totales = new LinkedHashMap<>();
        for (Socio s : equipo.getSocios()) {
            totales.put(s, 0);
        }
        for (Estadistica e : club.getEstadisticas()) {
            Partido p = e.getPartido();
            if (!metrica.getClase().isInstance(e) || !totales.containsKey(e.getSocio()) || p == null
                    || !enRango(leerFecha(p.getFecha()), desde, hasta)) {
                continue;
            }
            if (tipoPartido == PARTIDOS_INTERNOS && !(p instanceof PartidoInterno)) {
                continue;
            }
            if (tipoPartido == PARTIDOS_COMPETENCIA) {
                if (!(p instanceof PartidoCompetencia)) {
                    continue;
                }
                Competencia c = ((PartidoCompetencia) p).getCompetencia();
                if (competencia != null && (c == null || !competencia.equals(c.getNombreCompetencia()))) {
                    continue;
                }
            }
            totales.merge(e.getSocio(), metrica.leer(e), Integer::sum);
        }
        Serie serie = new Serie();
        for (Map.Entry<Socio, Integer> entrada : totales.entrySet()) {
            serie.agregar(nombreCompleto(entrada.getKey()), entrada.getValue());
        }
        return serie;
    }

    // =====================================================================================
    // 3. Barras: ingresos netos de la tienda y la cafetería
    // =====================================================================================

    /** Fecha de la última venta registrada, o null si no hay ventas. */
    public LocalDate fechaUltimaVenta() {
        LocalDate ultima = null;
        for (Venta v : tienda.getVentas()) {
            LocalDate f = leerFecha(v.getFecha());
            if (f != null && (ultima == null || f.isAfter(ultima))) {
                ultima = f;
            }
        }
        return ultima;
    }

    private static boolean clienteCoincide(Usuario u, int filtro) {
        if (filtro == CLIENTE_SOCIOS) {
            return u instanceof Socio;
        }
        if (filtro == CLIENTE_ENTRENADORES) {
            return u instanceof Entrenador;
        }
        if (filtro == CLIENTE_FISIOTERAPEUTAS) {
            return u instanceof Fisioterapeuta;
        }
        if (filtro == CLIENTE_ADMINISTRADORES) {
            return u instanceof Administrador;
        }
        if (filtro == CLIENTE_INVITADOS) {
            return u instanceof Invitado;
        }
        return true;
    }

    /**
     * Ingresos netos por día en una ventana de varios días. En la tienda deportiva el ingreso es
     * subtotal menos descuento. En la cafetería es el subtotal, sin impuesto al consumo ni propina.
     * Ninguno incluye el IVA.
     */
    public IngresosDiarios ingresosDiarios(LocalDate inicio, int dias, int filtroCliente) {
        double[] deTienda = new double[dias];
        double[] deCafeteria = new double[dias];
        for (Venta v : tienda.getVentas()) {
            LocalDate f = leerFecha(v.getFecha());
            if (f == null || f.isBefore(inicio) || !f.isBefore(inicio.plusDays(dias))) {
                continue;
            }
            if (v.getUsuario() != null && !clienteCoincide(v.getUsuario(), filtroCliente)) {
                continue;
            }
            if (v.getUsuario() == null && filtroCliente != CLIENTE_TODOS) {
                continue;
            }
            int i = (int) ChronoUnit.DAYS.between(inicio, f);
            if (Venta.CAFETERIA.equalsIgnoreCase(v.getTipo())) {
                deCafeteria[i] += v.getSubTotal();
            } else {
                deTienda[i] += v.getSubTotal() - v.getDescuento();
            }
        }
        return new IngresosDiarios(inicio, deTienda, deCafeteria);
    }

    // =====================================================================================
    // 4. Líneas: asistencia semanal a los entrenamientos
    // =====================================================================================

    /** Fecha de la última sesión con asistencia registrada, o null si no hay. */
    public LocalDate fechaUltimaSesion() {
        LocalDate ultima = null;
        for (AsistenciaEvaluacion a : club.getAsistenciaEvaluaciones()) {
            LocalDate f = fechaSesion(a);
            if (f != null && (ultima == null || f.isAfter(ultima))) {
                ultima = f;
            }
        }
        return ultima;
    }

    private static LocalDate fechaSesion(AsistenciaEvaluacion a) {
        SesionEntrenamiento s = a.getSesionEntrenamiento();
        if (s == null) {
            return null;
        }
        return leerFecha(s.getFecha());
    }

    /**
     * Asistencia y nota promedio por semana. equipo null significa todos los equipos e idJugador null
     * significa todos los jugadores. La última semana termina en la fecha fin.
     */
    public AsistenciaSemanal asistenciaSemanal(Equipo equipo, String idJugador, int semanas, LocalDate fin) {
        LocalDate inicio = fin.minusDays(7L * semanas - 1);
        int[][] conteo = new int[semanas][3]; // asistió, llegó tarde, faltó
        double[] sumaNotas = new double[semanas];
        int[] nNotas = new int[semanas];
        for (AsistenciaEvaluacion a : club.getAsistenciaEvaluaciones()) {
            LocalDate f = fechaSesion(a);
            if (f == null || f.isBefore(inicio) || f.isAfter(fin) || a.getSocio() == null) {
                continue;
            }
            if (equipo != null && !equipo.getSocios().contains(a.getSocio())) {
                continue;
            }
            if (idJugador != null && !idJugador.equals(a.getSocio().getIdUsuario())) {
                continue;
            }
            int semana = (int) (ChronoUnit.DAYS.between(inicio, f) / 7);
            String estado = a.getEstadoAsistencia();
            if ("Asistió".equals(estado)) {
                conteo[semana][0]++;
            } else if ("Llegó tarde".equals(estado)) {
                conteo[semana][1]++;
            } else if ("Faltó".equals(estado)) {
                conteo[semana][2]++;
            }
            if (a.getNotaDesempeno() > 0) {
                sumaNotas[semana] += a.getNotaDesempeno();
                nNotas[semana]++;
            }
        }
        double[] asistio = new double[semanas];
        double[] tarde = new double[semanas];
        double[] falto = new double[semanas];
        double[] notas = new double[semanas];
        for (int s = 0; s < semanas; s++) {
            int total = conteo[s][0] + conteo[s][1] + conteo[s][2];
            if (total == 0) {
                asistio[s] = Double.NaN;
                tarde[s] = Double.NaN;
                falto[s] = Double.NaN;
            } else {
                asistio[s] = 100.0 * conteo[s][0] / total;
                tarde[s] = 100.0 * conteo[s][1] / total;
                falto[s] = 100.0 * conteo[s][2] / total;
            }
            if (nNotas[s] == 0) {
                notas[s] = Double.NaN;
            } else {
                notas[s] = sumaNotas[s] / nNotas[s];
            }
        }
        return new AsistenciaSemanal(inicio, asistio, tarde, falto, notas);
    }

    // =====================================================================================
    // 5. Complementaria: posiciones de una competencia y ranking individual
    // =====================================================================================

    /** Puntos acumulados por cada equipo inscrito en la competencia, del que más tiene al que menos. */
    public Serie puntosPorEquipo(Competencia competencia) {
        Serie serie = new Serie();
        if (competencia == null) {
            return serie;
        }
        List<InscripcionCompetencia> orden = new ArrayList<>(competencia.getInscripcionesCompetencia());
        orden.sort((a, b) -> Integer.compare(b.getPuntosAcumulados(), a.getPuntosAcumulados()));
        for (InscripcionCompetencia i : orden) {
            serie.agregar(i.getEquipo().getNombreEquipo(), i.getPuntosAcumulados());
        }
        return serie;
    }

    /** Puntaje de ranking de los jugadores de un deporte individual. nivel null significa todos los niveles. */
    public Serie rankingIndividual(Deporte deporte, String nivel) {
        Serie serie = new Serie();
        if (deporte == null) {
            return serie;
        }
        List<InscripcionIndividual> orden = new ArrayList<>();
        for (InscripcionIndividual i : club.getInscripcionesIndividual()) {
            if (i.getDeporteIndividual() == deporte && (nivel == null || nivel.equals(i.getNivel()))) {
                orden.add(i);
            }
        }
        orden.sort((a, b) -> Double.compare(b.getPuntajeRanking(), a.getPuntajeRanking()));
        for (InscripcionIndividual i : orden) {
            serie.agregar(nombreCompleto(i.getSocio()), i.getPuntajeRanking());
        }
        return serie;
    }
}
