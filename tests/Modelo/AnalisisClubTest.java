package Modelo;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import Deportes.Equipo;
import Tienda.ItemVenta;
import Tienda.Venta;
import Usuarios.Entrenador;

@DisplayName("Cálculo de los datos de las gráficas (AnalisisClub)")
public class AnalisisClubTest {

    private ClubDeportivoSeneca club;
    private Tienda tienda;
    private AnalisisClub analisis;

    @BeforeEach
    void setUp() {
        club = new ClubDeportivoSeneca();
        tienda = new Tienda();
        analisis = new AnalisisClub(club, tienda);

        club.crearEntrenador("ENT-1", "Carlos", "DT", "carlos.dt", "123", 0, "EMP-1");
        for (int i = 1; i <= 3; i++) {
            club.crearSocio("SOC-" + i, "Socio" + i, "Apellido" + i, "soc" + i, "123", 0, 20, true);
        }
        club.crearDeporte("Fútbol", 2, Arrays.asList("Portero", "Delantero"), true, 3, 0, 1);
        club.crearDeporte("Tenis", 1, Collections.emptyList(), false, 2, 0, 0);
        club.crearDeporte("Pádel", 2, Collections.emptyList(), false, 2, 0, 0);
        club.crearEquipo("Halcones", 5, 21, "Fútbol", true);
        club.crearEquipo("Cóndores", 5, 21, "Fútbol", true);
        club.crearInscripcionEquipo("SOC-1", "Halcones", "Portero", 1, 0);
        club.crearInscripcionEquipo("SOC-2", "Halcones", "Delantero", 9, 0);

        // Halcones juega 3 partidos internos finalizados (gana, empata, pierde) y 1 de competencia (gana)
        club.crearPartidoInterno("P1", "2026-11-01", "2-1", "Finalizado", "Halcones", "Cóndores");
        club.crearPartidoInterno("P2", "2026-11-08", "1-1", "Finalizado", "Halcones", "Cóndores");
        club.crearPartidoInterno("P3", "2026-11-15", "0-3", "Finalizado", "Halcones", "Cóndores");
        club.crearPartidoInterno("P4", "2026-11-20", "5-0", "Programado", "Halcones", "Cóndores");
        club.crearPartidoCompetencia("P5", "2026-11-10", "3-0", "Finalizado", "Halcones", "Rival FC", "Cancha 1");
        club.crearPartidoInterno("P6", "2026-11-12", "", "Finalizado", "Halcones", "Cóndores");

        // Partidos individuales: SOC-1 gana uno y pierde otro de Tenis, y gana uno de Pádel
        club.crearPartidoIndividual("I1", "2026-11-02", "2-0", "Finalizado", "SOC-1", "SOC-2", "Tenis");
        club.crearPartidoIndividual("I2", "2026-11-03", "1-2", "Finalizado", "SOC-1", "SOC-2", "Tenis");
        club.crearPartidoIndividual("I3", "2026-11-04", "2-1", "Finalizado", "SOC-1", "SOC-3", "Pádel");
    }

    // ---------- utilidades ----------

    @Test
    @DisplayName("Lee fechas, rangos y marcadores y tolera datos inválidos")
    void testUtilidades() {
        assertEquals(LocalDate.of(2026, 11, 5), AnalisisClub.leerFecha("2026-11-05"));
        assertNull(AnalisisClub.leerFecha("05/11/2026"));
        assertNull(AnalisisClub.leerFecha(null));

        LocalDate f = LocalDate.of(2026, 11, 10);
        assertTrue(AnalisisClub.enRango(f, null, null));
        assertTrue(AnalisisClub.enRango(f, LocalDate.of(2026, 11, 10), LocalDate.of(2026, 11, 10)));
        assertFalse(AnalisisClub.enRango(f, LocalDate.of(2026, 11, 11), null));
        assertFalse(AnalisisClub.enRango(f, null, LocalDate.of(2026, 11, 9)));
        assertFalse(AnalisisClub.enRango(null, LocalDate.of(2026, 11, 1), null));

        assertArrayEquals(new int[] {2, 1}, AnalisisClub.leerMarcador("2-1"));
        assertNull(AnalisisClub.leerMarcador("abc"));
        assertNull(AnalisisClub.leerMarcador("1-2-3"));
        assertNull(AnalisisClub.leerMarcador(null));
    }

    // ---------- 1. pastel ----------

    @Test
    @DisplayName("Pastel de equipo: cuenta victorias, derrotas y empates de partidos finalizados")
    void testResultadosEquipo() {
        Map<String, Double> r = analisis.resultadosEquipo("Halcones", AnalisisClub.PARTIDOS_TODOS, null, null);
        assertEquals(2.0, r.get(AnalisisClub.VICTORIAS), 0.0001);
        assertEquals(1.0, r.get(AnalisisClub.DERROTAS), 0.0001);
        assertEquals(1.0, r.get(AnalisisClub.EMPATES), 0.0001);

        // el visitante interno se lee al revés: Cóndores perdió 2-1, empató y ganó 3-0
        Map<String, Double> c = analisis.resultadosEquipo("Cóndores", AnalisisClub.PARTIDOS_TODOS, null, null);
        assertEquals(1.0, c.get(AnalisisClub.VICTORIAS), 0.0001);
        assertEquals(1.0, c.get(AnalisisClub.DERROTAS), 0.0001);
        assertEquals(1.0, c.get(AnalisisClub.EMPATES), 0.0001);
    }

    @Test
    @DisplayName("Pastel de equipo: filtra por tipo de partido y por rango de fechas")
    void testResultadosEquipoConFiltros() {
        Map<String, Double> internos = analisis.resultadosEquipo("Halcones", AnalisisClub.PARTIDOS_INTERNOS, null, null);
        assertEquals(1.0, internos.get(AnalisisClub.VICTORIAS), 0.0001);
        assertEquals(1.0, internos.get(AnalisisClub.DERROTAS), 0.0001);
        assertEquals(1.0, internos.get(AnalisisClub.EMPATES), 0.0001);

        Map<String, Double> competencia = analisis.resultadosEquipo("Halcones", AnalisisClub.PARTIDOS_COMPETENCIA, null, null);
        assertEquals(1.0, competencia.get(AnalisisClub.VICTORIAS), 0.0001);
        assertEquals(0.0, competencia.get(AnalisisClub.DERROTAS), 0.0001);

        Map<String, Double> desde = analisis.resultadosEquipo("Halcones", AnalisisClub.PARTIDOS_TODOS,
                LocalDate.of(2026, 11, 9), null);
        assertEquals(1.0, desde.get(AnalisisClub.VICTORIAS), 0.0001);
        assertEquals(1.0, desde.get(AnalisisClub.DERROTAS), 0.0001);
        assertEquals(0.0, desde.get(AnalisisClub.EMPATES), 0.0001);
    }

    @Test
    @DisplayName("Pastel de equipo: un equipo sin partidos queda en cero")
    void testResultadosEquipoSinPartidos() {
        Map<String, Double> r = analisis.resultadosEquipo("Inexistente", AnalisisClub.PARTIDOS_TODOS, null, null);
        assertEquals(0.0, r.get(AnalisisClub.VICTORIAS), 0.0001);
        assertEquals(0.0, r.get(AnalisisClub.DERROTAS), 0.0001);
        assertEquals(0.0, r.get(AnalisisClub.EMPATES), 0.0001);
    }

    @Test
    @DisplayName("Pastel de jugador: resultados individuales por deporte")
    void testResultadosJugador() {
        Map<String, Double> todos = analisis.resultadosJugador("SOC-1", null, null, null);
        assertEquals(2.0, todos.get(AnalisisClub.VICTORIAS), 0.0001);
        assertEquals(1.0, todos.get(AnalisisClub.DERROTAS), 0.0001);

        Map<String, Double> tenis = analisis.resultadosJugador("SOC-1", "Tenis", null, null);
        assertEquals(1.0, tenis.get(AnalisisClub.VICTORIAS), 0.0001);
        assertEquals(1.0, tenis.get(AnalisisClub.DERROTAS), 0.0001);

        // el segundo jugador ve el marcador al revés
        Map<String, Double> rival = analisis.resultadosJugador("SOC-2", "Tenis", null, null);
        assertEquals(1.0, rival.get(AnalisisClub.VICTORIAS), 0.0001);
        assertEquals(1.0, rival.get(AnalisisClub.DERROTAS), 0.0001);

        Map<String, Double> rango = analisis.resultadosJugador("SOC-1", null, LocalDate.of(2026, 11, 4), null);
        assertEquals(1.0, rango.get(AnalisisClub.VICTORIAS), 0.0001);
        assertEquals(0.0, rango.get(AnalisisClub.DERROTAS), 0.0001);
    }

    // ---------- 2. barras de desempeño ----------

    private AnalisisClub.Metrica metrica(Equipo equipo, String nombre) {
        for (AnalisisClub.Metrica m : analisis.metricasDisponibles(equipo)) {
            if (m.getNombre().equals(nombre)) {
                return m;
            }
        }
        return null;
    }

    @Test
    @DisplayName("Ofrece solo las estadísticas del deporte del equipo")
    void testMetricasDisponibles() {
        Equipo halcones = club.getEquipos().get("Halcones");
        assertNotNull(metrica(halcones, "Goles"));
        assertNotNull(metrica(halcones, "Tarjetas rojas"));
        assertNull(metrica(halcones, "Puntos"));
        assertTrue(analisis.metricasDisponibles(null).isEmpty());
    }

    @Test
    @DisplayName("Barras: suma la estadística de cada jugador y respeta los filtros")
    void testEstadisticaPorJugador() {
        club.crearEstadisticaFutbol("E1", "SOC-1", "P1", 2, 0, 0, 0);
        club.crearEstadisticaFutbol("E2", "SOC-1", "P5", 1, 0, 0, 0);
        club.crearEstadisticaFutbol("E3", "SOC-2", "P1", 4, 0, 0, 0);
        club.crearEstadisticaFutbol("E4", "SOC-3", "P1", 9, 0, 0, 0); // no es del equipo

        Equipo halcones = club.getEquipos().get("Halcones");
        AnalisisClub.Metrica goles = metrica(halcones, "Goles");

        AnalisisClub.Serie todos = analisis.estadisticaPorJugador(halcones, goles, AnalisisClub.PARTIDOS_TODOS, null, null, null);
        assertEquals(2, todos.getEtiquetas().size());
        assertEquals(3.0, todos.getValores().get(todos.getEtiquetas().indexOf("Socio1 Apellido1")), 0.0001);
        assertEquals(4.0, todos.getValores().get(todos.getEtiquetas().indexOf("Socio2 Apellido2")), 0.0001);

        AnalisisClub.Serie internos = analisis.estadisticaPorJugador(halcones, goles, AnalisisClub.PARTIDOS_INTERNOS, null, null, null);
        assertEquals(2.0, internos.getValores().get(internos.getEtiquetas().indexOf("Socio1 Apellido1")), 0.0001);

        AnalisisClub.Serie competencia = analisis.estadisticaPorJugador(halcones, goles, AnalisisClub.PARTIDOS_COMPETENCIA, null, null, null);
        assertEquals(1.0, competencia.getValores().get(competencia.getEtiquetas().indexOf("Socio1 Apellido1")), 0.0001);
        assertEquals(0.0, competencia.getValores().get(competencia.getEtiquetas().indexOf("Socio2 Apellido2")), 0.0001);

        AnalisisClub.Serie fechas = analisis.estadisticaPorJugador(halcones, goles, AnalisisClub.PARTIDOS_TODOS, null,
                LocalDate.of(2026, 11, 5), null);
        assertEquals(1.0, fechas.getValores().get(fechas.getEtiquetas().indexOf("Socio1 Apellido1")), 0.0001);
        assertEquals(0.0, fechas.getValores().get(fechas.getEtiquetas().indexOf("Socio2 Apellido2")), 0.0001);
    }

    // ---------- 3. barras de ingresos ----------

    private void crearVenta(String id, String fecha, String idUsuario, String tipo, double subtotal, double descuento) {
        tienda.crearVenta(id, fecha, 10, idUsuario, null, Collections.<ItemVenta>emptyList(), club, tipo);
        Venta v = tienda.getVentas().get(tienda.getVentas().size() - 1);
        v.setSubTotal(subtotal);
        v.setDescuento(descuento);
    }

    @Test
    @DisplayName("Ingresos: neto por día, sin impuestos y con descuento en la tienda")
    void testIngresosDiarios() {
        crearVenta("V1", "2026-11-01", "SOC-1", Venta.TIENDADEPORTIVA, 200000, 16000);
        crearVenta("V2", "2026-11-01", "ENT-1", Venta.CAFETERIA, 10000, 0);
        crearVenta("V3", "2026-11-03", "ENT-1", Venta.TIENDADEPORTIVA, 50000, 0);
        crearVenta("V4", "2026-11-20", "SOC-1", Venta.TIENDADEPORTIVA, 99999, 0); // fuera de la ventana

        LocalDate inicio = LocalDate.of(2026, 11, 1);
        AnalisisClub.IngresosDiarios todos = analisis.ingresosDiarios(inicio, 5, AnalisisClub.CLIENTE_TODOS);
        assertEquals(5, todos.getDias());
        assertEquals(184000.0, todos.getTienda()[0], 0.0001);
        assertEquals(0.0, todos.getTienda()[1], 0.0001);
        assertEquals(50000.0, todos.getTienda()[2], 0.0001);
        assertEquals(10000.0, todos.getCafeteria()[0], 0.0001);

        AnalisisClub.IngresosDiarios socios = analisis.ingresosDiarios(inicio, 5, AnalisisClub.CLIENTE_SOCIOS);
        assertEquals(184000.0, socios.getTienda()[0], 0.0001);
        assertEquals(0.0, socios.getTienda()[2], 0.0001);
        assertEquals(0.0, socios.getCafeteria()[0], 0.0001);

        AnalisisClub.IngresosDiarios entrenadores = analisis.ingresosDiarios(inicio, 5, AnalisisClub.CLIENTE_ENTRENADORES);
        assertEquals(50000.0, entrenadores.getTienda()[2], 0.0001);
        assertEquals(10000.0, entrenadores.getCafeteria()[0], 0.0001);

        assertEquals(LocalDate.of(2026, 11, 20), analisis.fechaUltimaVenta());
    }

    @Test
    @DisplayName("Ingresos: sin ventas no hay última fecha y todo queda en cero")
    void testIngresosSinVentas() {
        assertNull(analisis.fechaUltimaVenta());
        AnalisisClub.IngresosDiarios i = analisis.ingresosDiarios(LocalDate.of(2026, 11, 1), 5, AnalisisClub.CLIENTE_TODOS);
        for (int d = 0; d < 5; d++) {
            assertEquals(0.0, i.getTienda()[d], 0.0001);
            assertEquals(0.0, i.getCafeteria()[d], 0.0001);
        }
    }

    // ---------- 4. líneas de asistencia ----------

    private void crearAsistencias() {
        Entrenador dt = (Entrenador) club.getUsuarios().get("ENT-1");
        club.crearSesionEntrenamiento("S1", "2026-11-02", "10", 60, dt);
        club.crearSesionEntrenamiento("S2", "2026-11-09", "10", 60, dt);
        club.crearAsistenciaEvaluacion("Asistió", 4, "", "SOC-1", "S1");
        club.crearAsistenciaEvaluacion("Faltó", 0, "", "SOC-2", "S1");
        club.crearAsistenciaEvaluacion("Llegó tarde", 2, "", "SOC-1", "S2");
        club.crearAsistenciaEvaluacion("Asistió", 5, "", "SOC-2", "S2");
    }

    @Test
    @DisplayName("Líneas: porcentaje de asistencia y nota promedio por semana")
    void testAsistenciaSemanal() {
        crearAsistencias();
        Equipo halcones = club.getEquipos().get("Halcones");
        AnalisisClub.AsistenciaSemanal a = analisis.asistenciaSemanal(halcones, null, 2, LocalDate.of(2026, 11, 15));

        assertEquals(LocalDate.of(2026, 11, 2), a.getInicio());
        assertEquals(2, a.getSemanas());
        assertEquals(50.0, a.getPorcentajeAsistio()[0], 0.0001);
        assertEquals(50.0, a.getPorcentajeFalto()[0], 0.0001);
        assertEquals(50.0, a.getPorcentajeAsistio()[1], 0.0001);
        assertEquals(50.0, a.getPorcentajeTarde()[1], 0.0001);
        assertEquals(4.0, a.getNotaPromedio()[0], 0.0001); // la nota 0 de quien faltó no cuenta
        assertEquals(3.5, a.getNotaPromedio()[1], 0.0001);
    }

    @Test
    @DisplayName("Líneas: filtra por jugador y deja NaN las semanas sin datos")
    void testAsistenciaSemanalPorJugador() {
        crearAsistencias();
        Equipo halcones = club.getEquipos().get("Halcones");
        AnalisisClub.AsistenciaSemanal a = analisis.asistenciaSemanal(halcones, "SOC-1", 3, LocalDate.of(2026, 11, 22));

        // las 3 semanas empiezan el 2, 9 y 16 de noviembre
        assertEquals(LocalDate.of(2026, 11, 2), a.getInicio());
        assertEquals(100.0, a.getPorcentajeAsistio()[0], 0.0001);
        assertEquals(100.0, a.getPorcentajeTarde()[1], 0.0001);
        assertTrue(Double.isNaN(a.getPorcentajeAsistio()[2]));
        assertTrue(Double.isNaN(a.getNotaPromedio()[2]));
    }

    @Test
    @DisplayName("Líneas: un jugador de otro equipo no cuenta en el equipo filtrado")
    void testAsistenciaSemanalOtroEquipo() {
        crearAsistencias();
        Entrenador dt = (Entrenador) club.getUsuarios().get("ENT-1");
        club.crearSesionEntrenamiento("S3", "2026-11-03", "10", 60, dt);
        club.crearAsistenciaEvaluacion("Faltó", 0, "", "SOC-3", "S3");

        Equipo halcones = club.getEquipos().get("Halcones");
        AnalisisClub.AsistenciaSemanal soloEquipo = analisis.asistenciaSemanal(halcones, null, 1, LocalDate.of(2026, 11, 8));
        assertEquals(50.0, soloEquipo.getPorcentajeFalto()[0], 0.0001);

        AnalisisClub.AsistenciaSemanal todos = analisis.asistenciaSemanal(null, null, 1, LocalDate.of(2026, 11, 8));
        assertEquals(100.0 * 2 / 3, todos.getPorcentajeFalto()[0], 0.0001);
    }

    @Test
    @DisplayName("Líneas: la última sesión sirve de fecha final por defecto")
    void testFechaUltimaSesion() {
        assertNull(analisis.fechaUltimaSesion());
        crearAsistencias();
        assertEquals(LocalDate.of(2026, 11, 9), analisis.fechaUltimaSesion());
    }

    // ---------- 5. complementaria ----------

    @Test
    @DisplayName("Complementaria: puntos por equipo ordenados de mayor a menor")
    void testPuntosPorEquipo() {
        club.crearCompetencia("ASCUN", "ASCUN", "2026", "Liga", "Grupos", 21);
        club.crearInscripcionCompetencia(5, "2", "Halcones", "ASCUN");
        club.crearInscripcionCompetencia(9, "1", "Cóndores", "ASCUN");

        AnalisisClub.Serie s = analisis.puntosPorEquipo(club.getCompetencias().get("ASCUN"));
        assertEquals(Arrays.asList("Cóndores", "Halcones"), s.getEtiquetas());
        assertEquals(Arrays.asList(9.0, 5.0), s.getValores());
        assertTrue(analisis.puntosPorEquipo(null).getEtiquetas().isEmpty());
    }

    @Test
    @DisplayName("Complementaria: ranking individual ordenado y filtrado por nivel")
    void testRankingIndividual() {
        club.crearInscripcionIndividual("SOC-1", "Tenis", "Intermedio", 12.5);
        club.crearInscripcionIndividual("SOC-2", "Tenis", "Principiante", 3.0);
        club.crearInscripcionIndividual("SOC-3", "Tenis", "Avanzado", 20.0);
        club.crearInscripcionIndividual("SOC-1", "Pádel", "Principiante", 99.0); // otro deporte

        List<String> orden = analisis.rankingIndividual(club.getDeportes().get("Tenis"), null).getEtiquetas();
        assertEquals(Arrays.asList("Socio3 Apellido3", "Socio1 Apellido1", "Socio2 Apellido2"), orden);

        AnalisisClub.Serie intermedio = analisis.rankingIndividual(club.getDeportes().get("Tenis"), "Intermedio");
        assertEquals(Arrays.asList("Socio1 Apellido1"), intermedio.getEtiquetas());
        assertEquals(12.5, intermedio.getValores().get(0), 0.0001);

        assertTrue(analisis.rankingIndividual(null, null).getEtiquetas().isEmpty());
    }
}
