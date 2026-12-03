package Interfaz;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import Deportes.Competencia;
import Deportes.Deporte;
import Deportes.Equipo;
import Deportes.InscripcionEquipo;
import Modelo.AnalisisClub;
import Usuarios.Administrador;
import Usuarios.Socio;
import Usuarios.Usuario;

/**
 * Visualizaciones del club. Todas las gráficas se dibujan con los datos actuales del sistema
 * (nada es una imagen fija), se actualizan al cambiar un filtro y al volver a abrir el módulo.
 * <ol>
 *   <li>Pastel: victorias, derrotas y empates de un equipo o de un jugador.</li>
 *   <li>Barras: estadística de desempeño por jugador de un equipo.</li>
 *   <li>Barras: ingresos netos por día de la tienda y la cafetería.</li>
 *   <li>Líneas: asistencia (o nota) a los entrenamientos por semana.</li>
 *   <li>Complementaria (barras): puntos por equipo en una competencia o ranking individual.</li>
 * </ol>
 */
public class PanelGraficas extends PanelBase {

    private static final String TODOS = "Todos";
    private static final String[] TIPOS_PARTIDO = {"Todos", "Internos", "De competencia"};
    private static final DateTimeFormatter DIA_MES = DateTimeFormatter.ofPattern("dd/MM");

    /** Hace todos los cálculos de las gráficas; este panel solo pide los datos y los dibuja. */
    private final AnalisisClub analisis = new AnalisisClub(club(), tienda());

    /** Evita que los listeners de los combos disparen actualizaciones mientras se vuelven a llenar. */
    private boolean cargando;

    // ----- 1. Pastel -----
    private final GraficoPastel pastel = new GraficoPastel();
    private final JComboBox<String> pVer = new JComboBox<>(new String[]{"Equipo", "Jugador (deporte individual)"});
    private final JComboBox<String> pSujeto = new JComboBox<>();
    private final JComboBox<String> pTipo = new JComboBox<>(TIPOS_PARTIDO);
    private final JComboBox<String> pDeporte = new JComboBox<>();
    private final JTextField pDesde = new JTextField(9);
    private final JTextField pHasta = new JTextField(9);

    // ----- 2. Barras: desempeño por jugador -----
    private final GraficoBarras barrasJugadores = new GraficoBarras();
    private final JComboBox<String> bEquipo = new JComboBox<>();
    private final JComboBox<AnalisisClub.Metrica> bMetrica = new JComboBox<>();
    private final JComboBox<String> bTipo = new JComboBox<>(TIPOS_PARTIDO);
    private final JComboBox<String> bCompetencia = new JComboBox<>();
    private final JTextField bDesde = new JTextField(9);
    private final JTextField bHasta = new JTextField(9);

    // ----- 3. Barras: ingresos -----
    private final GraficoBarras barrasIngresos = new GraficoBarras();
    private final JTextField iInicio = new JTextField(9);
    private final JSpinner iDias = new JSpinner(new SpinnerNumberModel(5, 1, 31, 1));
    private final JComboBox<String> iTipo = new JComboBox<>(new String[]{"Tienda y cafetería", "Solo tienda deportiva", "Solo cafetería"});
    private final JComboBox<String> iCliente = new JComboBox<>(
            new String[]{"Todos los clientes", "Socios", "Entrenadores", "Fisioterapeutas", "Administradores", "Invitados"});

    // ----- 4. Líneas: asistencia semanal -----
    private final GraficoLineas lineas = new GraficoLineas();
    private final JComboBox<String> lEquipo = new JComboBox<>();
    private final JComboBox<String> lJugador = new JComboBox<>();
    private final JComboBox<String> lMetrica = new JComboBox<>(new String[]{"Asistencia (% de convocados)", "Nota promedio de desempeño"});
    private final JComboBox<Integer> lSemanas = new JComboBox<>(new Integer[]{4, 6, 8, 12});
    private final JTextField lHasta = new JTextField(9);

    // ----- 5. Complementaria: posiciones y ranking -----
    private final GraficoBarras barrasRanking = new GraficoBarras();
    private final JComboBox<String> rVer = new JComboBox<>(new String[]{"Puntos por equipo en una competencia", "Ranking individual de un deporte"});
    private final JComboBox<String> rObjetivo = new JComboBox<>();
    private final JComboBox<String> rNivel = new JComboBox<>(new String[]{TODOS, "Principiante", "Intermedio", "Avanzado"});

    public PanelGraficas(ControladorGUI controlador) {
        super(controlador);
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Resultados (pastel)", panelPastel());
        if (usuario() instanceof Socio) {
            // El socio ve solo sus propios resultados y el ranking del club
            tabs.addTab("Posiciones y ranking", panelRanking());
        } else {
            tabs.addTab("Desempeño por jugador (barras)", panelBarrasJugadores());
            // Los ingresos de la tienda y la cafetería solo los ve el administrador
            if (usuario() == null || usuario() instanceof Administrador) {
                tabs.addTab("Ingresos (barras)", panelIngresos());
            }
            tabs.addTab("Asistencia semanal (líneas)", panelLineas());
            tabs.addTab("Posiciones y ranking", panelRanking());
        }
        lSemanas.setSelectedItem(8);
        add(tabs, BorderLayout.CENTER);
        refrescar();
    }

    // =====================================================================================
    // Refresco general
    // =====================================================================================

    @Override
    protected void refrescar() {
        cargando = true;
        try {
            llenar(pSujeto, sujetosPastel(), null);
            llenar(pDeporte, nombresDeportes(true), TODOS);
            llenar(bEquipo, nombresEquipos(), null);
            llenar(bCompetencia, nombresCompetencias(), "Todas");
            llenar(lEquipo, nombresEquipos(), "Todos los equipos");
            llenarMetricas();
            llenarJugadoresLinea();
            llenarObjetivoRanking();
        } finally {
            cargando = false;
        }
        habilitarCampos();
        actualizarTodas();
    }

    /** Vuelve a llenar un combo conservando, si todavía existe, lo que estaba elegido. */
    private void llenar(JComboBox<String> combo, List<String> opciones, String primera) {
        Object actual = combo.getSelectedItem();
        combo.removeAllItems();
        if (primera != null) {
            combo.addItem(primera);
        }
        for (String o : opciones) {
            combo.addItem(o);
        }
        if (actual != null) {
            combo.setSelectedItem(actual);
        }
    }

    private void actualizarTodas() {
        silencioso(this::actualizarPastel);
        silencioso(this::actualizarBarrasJugadores);
        silencioso(this::actualizarIngresos);
        silencioso(this::actualizarLineas);
        silencioso(this::actualizarRanking);
    }

    /** Ejecuta la actualización mostrando un mensaje si un filtro es inválido (fecha mal escrita, etc.). */
    private void conAviso(Runnable r) {
        if (cargando) {
            return;
        }
        try {
            r.run();
        } catch (IllegalArgumentException ex) {
            UtilGUI.error(this, ex.getMessage());
        }
    }

    /** Igual que conAviso pero sin mensajes: se usa al abrir el módulo para no molestar con avisos. */
    private void silencioso(Runnable r) {
        try {
            r.run();
        } catch (IllegalArgumentException ex) {
            // el filtro tiene un valor inválido; el aviso se muestra cuando la persona pulsa "Actualizar"
        }
    }

    private void habilitarCampos() {
        boolean jugador = pVer.getSelectedIndex() == 1;
        pTipo.setEnabled(!jugador);
        pDeporte.setEnabled(jugador);
        bCompetencia.setEnabled(bTipo.getSelectedIndex() == 2);
        rNivel.setEnabled(rVer.getSelectedIndex() == 1);
    }

    // =====================================================================================
    // Utilidades de interfaz
    // =====================================================================================

    private static JPanel filtros(Component[]... filas) {
        JPanel p = new JPanel(new java.awt.GridLayout(0, 1));
        for (Component[] fila : filas) {
            JPanel f = new JPanel(new WrapLayout(FlowLayout.LEFT, 8, 4));
            for (Component c : fila) {
                f.add(c);
            }
            p.add(f);
        }
        return p;
    }

    private static Component[] fila(Component... c) {
        return c;
    }

    private JPanel contenedor(JPanel filtros, Component grafico, String nota) {
        JPanel p = new JPanel(new BorderLayout(8, 8));
        p.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        p.add(filtros, BorderLayout.NORTH);
        p.add(grafico, BorderLayout.CENTER);
        if (nota != null) {
            // JTextArea para que la nota se ajuste al ancho de la ventana en lugar de cortarse
            JTextArea l = new JTextArea(nota);
            l.setEditable(false);
            l.setFocusable(false);
            l.setLineWrap(true);
            l.setWrapStyleWord(true);
            l.setOpaque(false);
            l.setForeground(java.awt.Color.GRAY);
            l.setFont(l.getFont().deriveFont(11f));
            p.add(l, BorderLayout.SOUTH);
        }
        return p;
    }

    private <T> void alCambiar(JComboBox<T> combo, Runnable r) {
        combo.addActionListener(e -> conAviso(r));
    }

    private void alEnter(JTextField campo, Runnable r) {
        campo.addActionListener(e -> conAviso(r));
    }

    private static LocalDate fechaOpcional(JTextField campo, String nombre) {
        String t = campo.getText().trim();
        if (t.isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(t);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("La fecha \"" + nombre + "\" debe tener el formato AAAA-MM-DD.");
        }
    }

    private static String nombreCompleto(Usuario u) {
        return u.getNombre() + " " + u.getApellido();
    }

    /** Opciones del pastel: el administrador y los entrenadores ven todo, el socio solo lo suyo. */
    private List<String> sujetosPastel() {
        Usuario u = usuario();
        if (u instanceof Socio) {
            Socio socio = (Socio) u;
            List<String> propios = new ArrayList<>();
            if (pVer.getSelectedIndex() == 0) {
                for (InscripcionEquipo i : socio.getInscripcionesEquipos()) {
                    propios.add(i.getEquipo().getNombreEquipo());
                }
            } else if (!socio.getInscripcionesIndividuales().isEmpty()) {
                propios.add(opcion(socio));
            }
            return propios;
        }
        if (pVer.getSelectedIndex() == 0) {
            return nombresEquipos();
        }
        return jugadoresConRanking();
    }

    private List<String> jugadoresConRanking() {
        List<String> r = new ArrayList<>();
        for (Usuario u : club().getUsuarios().values()) {
            if (u instanceof Socio && !((Socio) u).getInscripcionesIndividuales().isEmpty()) {
                r.add(opcion(u));
            }
        }
        return r;
    }

    // =====================================================================================
    // 1. Pastel de resultados
    // =====================================================================================

    private JPanel panelPastel() {
        alCambiar(pVer, () -> {
            cargando = true;
            llenar(pSujeto, sujetosPastel(), null);
            cargando = false;
            habilitarCampos();
            actualizarPastel();
        });
        alCambiar(pSujeto, this::actualizarPastel);
        alCambiar(pTipo, this::actualizarPastel);
        alCambiar(pDeporte, this::actualizarPastel);
        alEnter(pDesde, this::actualizarPastel);
        alEnter(pHasta, this::actualizarPastel);
        JPanel f = filtros(
                fila(new JLabel("Ver resultados de:"), pVer, pSujeto, new JLabel("Partidos:"), pTipo, new JLabel("Deporte:"), pDeporte),
                fila(new JLabel("Desde (AAAA-MM-DD):"), pDesde, new JLabel("Hasta:"), pHasta,
                        UtilGUI.boton("Actualizar", this, this::actualizarPastel)));
        return contenedor(f, pastel, "Solo cuenta partidos finalizados. Los campos de fecha pueden quedar vacíos.");
    }

    private void actualizarPastel() {
        String sujeto = (String) pSujeto.getSelectedItem();
        if (sujeto == null) {
            String titulo = "Resultados por jugador";
            if (pVer.getSelectedIndex() == 0) {
                titulo = "Resultados por equipo";
            }
            pastel.setDatos(titulo, new LinkedHashMap<>());
            return;
        }
        LocalDate desde = fechaOpcional(pDesde, "Desde");
        LocalDate hasta = fechaOpcional(pHasta, "Hasta");
        Map<String, Double> datos;
        String nombre;
        if (pVer.getSelectedIndex() == 0) {
            datos = analisis.resultadosEquipo(sujeto, pTipo.getSelectedIndex(), desde, hasta);
            nombre = sujeto;
        } else {
            String deporte = (String) pDeporte.getSelectedItem();
            if (deporte == null || TODOS.equals(deporte)) {
                deporte = null;
            }
            datos = analisis.resultadosJugador(idDe(sujeto), deporte, desde, hasta);
            nombre = sujeto.substring(sujeto.indexOf(" - ") + 3);
        }
        int total = (int) (datos.get(AnalisisClub.VICTORIAS) + datos.get(AnalisisClub.DERROTAS) + datos.get(AnalisisClub.EMPATES));
        String sufijo = " partidos finalizados)";
        if (total == 1) {
            sufijo = " partido finalizado)";
        }
        pastel.setDatos("Resultados de " + nombre + " (" + total + sufijo, datos);
    }

    // =====================================================================================
    // 2. Barras: estadística por jugador de un equipo
    // =====================================================================================

    private JPanel panelBarrasJugadores() {
        alCambiar(bEquipo, () -> {
            cargando = true;
            llenarMetricas();
            cargando = false;
            actualizarBarrasJugadores();
        });
        alCambiar(bMetrica, this::actualizarBarrasJugadores);
        alCambiar(bTipo, () -> {
            habilitarCampos();
            actualizarBarrasJugadores();
        });
        alCambiar(bCompetencia, this::actualizarBarrasJugadores);
        alEnter(bDesde, this::actualizarBarrasJugadores);
        alEnter(bHasta, this::actualizarBarrasJugadores);
        JPanel f = filtros(
                fila(new JLabel("Equipo:"), bEquipo, new JLabel("Estadística:"), bMetrica),
                fila(new JLabel("Partidos:"), bTipo, new JLabel("Competencia:"), bCompetencia,
                        new JLabel("Desde (AAAA-MM-DD):"), bDesde, new JLabel("Hasta:"), bHasta,
                        UtilGUI.boton("Actualizar", this, this::actualizarBarrasJugadores)));
        return contenedor(f, barrasJugadores, "Suma de la estadística de cada jugador del equipo en los partidos que cumplen los filtros.");
    }

    /** Estadísticas que tiene sentido graficar para el equipo elegido (las calcula el modelo). */
    private void llenarMetricas() {
        AnalisisClub.Metrica anterior = (AnalisisClub.Metrica) bMetrica.getSelectedItem();
        bMetrica.removeAllItems();
        Equipo equipo = club().getEquipos().get((String) bEquipo.getSelectedItem());
        for (AnalisisClub.Metrica m : analisis.metricasDisponibles(equipo)) {
            bMetrica.addItem(m);
        }
        if (anterior != null) {
            for (int i = 0; i < bMetrica.getItemCount(); i++) {
                if (bMetrica.getItemAt(i).getNombre().equals(anterior.getNombre())) {
                    bMetrica.setSelectedIndex(i);
                }
            }
        }
    }

    private void actualizarBarrasJugadores() {
        Equipo equipo = club().getEquipos().get((String) bEquipo.getSelectedItem());
        AnalisisClub.Metrica metrica = (AnalisisClub.Metrica) bMetrica.getSelectedItem();
        if (equipo == null || metrica == null) {
            barrasJugadores.setDatos("Desempeño por jugador", "", new ArrayList<>(), new LinkedHashMap<>());
            return;
        }
        LocalDate desde = fechaOpcional(bDesde, "Desde");
        LocalDate hasta = fechaOpcional(bHasta, "Hasta");
        String competencia = null;
        if (bCompetencia.getSelectedIndex() > 0) {
            competencia = (String) bCompetencia.getSelectedItem();
        }
        AnalisisClub.Serie datos = analisis.estadisticaPorJugador(equipo, metrica, bTipo.getSelectedIndex(), competencia, desde, hasta);
        Map<String, List<Double>> series = new LinkedHashMap<>();
        series.put(metrica.getNombre(), datos.getValores());
        barrasJugadores.setFormatoValor(GraficoBase::formatoNumero);
        barrasJugadores.setDatos(metrica.getNombre() + " por jugador - " + equipo.getNombreEquipo(), metrica.getNombre(),
                datos.getEtiquetas(), series);
    }

    // =====================================================================================
    // 3. Barras: ingresos de la tienda y la cafetería
    // =====================================================================================

    private JPanel panelIngresos() {
        alCambiar(iTipo, this::actualizarIngresos);
        alCambiar(iCliente, this::actualizarIngresos);
        alEnter(iInicio, this::actualizarIngresos);
        iDias.addChangeListener(e -> conAviso(this::actualizarIngresos));
        JPanel f = filtros(fila(new JLabel("Primer día (AAAA-MM-DD):"), iInicio, new JLabel("Días:"), iDias,
                new JLabel("Ventas:"), iTipo, new JLabel("Cliente:"), iCliente,
                UtilGUI.boton("Actualizar", this, this::actualizarIngresos)));
        return contenedor(f, barrasIngresos,
                "Ingreso neto = subtotal - descuento. No incluye el IVA (19 %) de la tienda, ni el impuesto (8 %) y la propina de la cafetería. "
                + "Si deja vacío el primer día se muestran los últimos días con ventas. El sistema no maneja mensualidades, por eso no aparecen.");
    }

    private void actualizarIngresos() {
        int dias = (Integer) iDias.getValue();
        LocalDate inicio = fechaOpcional(iInicio, "Primer día");
        if (inicio == null) {
            // por defecto, la ventana termina en la última venta registrada (o en hoy si no hay ventas)
            LocalDate ultima = analisis.fechaUltimaVenta();
            if (ultima == null) {
                ultima = LocalDate.now();
            }
            inicio = ultima.minusDays(dias - 1L);
        }
        AnalisisClub.IngresosDiarios ingresos = analisis.ingresosDiarios(inicio, dias, iCliente.getSelectedIndex());
        boolean verTienda = iTipo.getSelectedIndex() != AnalisisClub.VENTAS_CAFETERIA;
        boolean verCafeteria = iTipo.getSelectedIndex() != AnalisisClub.VENTAS_TIENDA;
        List<String> categorias = new ArrayList<>();
        List<Double> vTienda = new ArrayList<>();
        List<Double> vCafeteria = new ArrayList<>();
        for (int i = 0; i < dias; i++) {
            categorias.add(inicio.plusDays(i).format(DIA_MES));
            if (verTienda) {
                vTienda.add(ingresos.getTienda()[i]);
            } else {
                vTienda.add(Double.NaN);
            }
            if (verCafeteria) {
                vCafeteria.add(ingresos.getCafeteria()[i]);
            } else {
                vCafeteria.add(Double.NaN);
            }
        }
        // Siempre las mismas dos series en el mismo orden: cada área conserva su color aunque se filtre la otra
        Map<String, List<Double>> series = new LinkedHashMap<>();
        series.put("Tienda deportiva", vTienda);
        series.put("Cafetería", vCafeteria);
        NumberFormat dinero = NumberFormat.getIntegerInstance(Locale.forLanguageTag("es-CO"));
        barrasIngresos.setFormatoValor(v -> "$" + dinero.format(Math.round(v)));
        barrasIngresos.setDatos("Ingresos netos del " + inicio.format(DIA_MES) + " al " + inicio.plusDays(dias - 1L).format(DIA_MES),
                "Pesos (COP), sin impuestos", categorias, series);
    }

    // =====================================================================================
    // 4. Líneas: asistencia semanal a los entrenamientos
    // =====================================================================================

    private JPanel panelLineas() {
        alCambiar(lEquipo, () -> {
            cargando = true;
            llenarJugadoresLinea();
            cargando = false;
            actualizarLineas();
        });
        alCambiar(lJugador, this::actualizarLineas);
        alCambiar(lMetrica, this::actualizarLineas);
        alCambiar(lSemanas, this::actualizarLineas);
        alEnter(lHasta, this::actualizarLineas);
        JPanel f = filtros(
                fila(new JLabel("Equipo:"), lEquipo, new JLabel("Jugador:"), lJugador, new JLabel("Medida:"), lMetrica),
                fila(new JLabel("Semanas:"), lSemanas, new JLabel("Hasta (AAAA-MM-DD):"), lHasta,
                        UtilGUI.boton("Actualizar", this, this::actualizarLineas)));
        return contenedor(f, lineas,
                "Cada punto resume los 7 días que empiezan en la fecha del eje. Si deja vacío \"Hasta\" termina en la última sesión registrada.");
    }

    private void llenarJugadoresLinea() {
        Equipo equipo = club().getEquipos().get((String) lEquipo.getSelectedItem());
        List<String> opciones = new ArrayList<>();
        if (equipo != null) {
            for (Socio s : equipo.getSocios()) {
                opciones.add(opcion(s));
            }
        }
        llenar(lJugador, opciones, "Todos los jugadores");
    }

    private void actualizarLineas() {
        int semanas = (Integer) lSemanas.getSelectedItem();
        LocalDate fin = fechaOpcional(lHasta, "Hasta");
        if (fin == null) {
            fin = analisis.fechaUltimaSesion();
            if (fin == null) {
                fin = LocalDate.now();
            }
        }
        Equipo equipo = club().getEquipos().get((String) lEquipo.getSelectedItem());
        String jugador = null;
        if (lJugador.getSelectedIndex() > 0) {
            jugador = idDe((String) lJugador.getSelectedItem());
        }
        AnalisisClub.AsistenciaSemanal datos = analisis.asistenciaSemanal(equipo, jugador, semanas, fin);

        List<String> categorias = new ArrayList<>();
        for (int s = 0; s < semanas; s++) {
            categorias.add(datos.getInicio().plusDays(7L * s).format(DIA_MES));
        }
        String sujeto = "todos los equipos";
        if (equipo != null) {
            sujeto = equipo.getNombreEquipo();
        }
        if (jugador != null) {
            sujeto = nombreCompleto(club().getUsuarios().get(jugador));
        }
        Map<String, List<Double>> series = new LinkedHashMap<>();
        if (lMetrica.getSelectedIndex() == 0) {
            series.put("Asistió", aLista(datos.getPorcentajeAsistio()));
            series.put("Llegó tarde", aLista(datos.getPorcentajeTarde()));
            series.put("Faltó", aLista(datos.getPorcentajeFalto()));
            lineas.setFormatoValor(v -> GraficoBase.formatoNumero(v) + " %");
            lineas.setDatos("Asistencia a entrenamientos - " + sujeto, "Porcentaje de las asistencias registradas en la semana", categorias, series);
        } else {
            series.put("Nota promedio", aLista(datos.getNotaPromedio()));
            lineas.setFormatoValor(GraficoBase::formatoNumero);
            lineas.setDatos("Nota de desempeño promedio - " + sujeto, "Nota de 1 a 5 (las asistencias sin nota no cuentan)", categorias, series);
        }
    }

    private static List<Double> aLista(double[] valores) {
        List<Double> lista = new ArrayList<>();
        for (double v : valores) {
            lista.add(v);
        }
        return lista;
    }

    // =====================================================================================
    // 5. Complementaria: posiciones de una competencia y ranking individual
    // =====================================================================================

    private JPanel panelRanking() {
        alCambiar(rVer, () -> {
            cargando = true;
            llenarObjetivoRanking();
            cargando = false;
            habilitarCampos();
            actualizarRanking();
        });
        alCambiar(rObjetivo, this::actualizarRanking);
        alCambiar(rNivel, this::actualizarRanking);
        JPanel f = filtros(fila(new JLabel("Ver:"), rVer, new JLabel("Competencia / deporte:"), rObjetivo,
                new JLabel("Nivel:"), rNivel, UtilGUI.boton("Actualizar", this, this::actualizarRanking)));
        return contenedor(f, barrasRanking, "Los puntos de una competencia se suman al registrar el marcador de un partido de competencia; el ranking individual cambia al registrar resultados de partidos individuales.");
    }

    private void llenarObjetivoRanking() {
        llenar(rObjetivo, rVer.getSelectedIndex() == 0 ? nombresCompetencias() : nombresDeportes(true), null);
    }

    private void actualizarRanking() {
        String objetivo = (String) rObjetivo.getSelectedItem();
        AnalisisClub.Serie datos;
        String titulo;
        String ejeY;
        String serie;
        if (rVer.getSelectedIndex() == 0) {
            Competencia c = null;
            if (objetivo != null) {
                c = club().getCompetencias().get(objetivo);
            }
            titulo = "Puntos por equipo";
            if (c != null) {
                titulo = titulo + " - " + c.getNombreCompetencia();
            }
            ejeY = "Puntos acumulados en la competencia";
            serie = "Puntos";
            datos = analisis.puntosPorEquipo(c);
        } else {
            Deporte d = null;
            if (objetivo != null) {
                d = club().getDeportes().get(objetivo);
            }
            titulo = "Ranking individual";
            if (d != null) {
                titulo = titulo + " - " + d.getNombreDeporte();
            }
            ejeY = "Puntaje de ranking";
            serie = "Puntaje";
            String nivel = null;
            if (rNivel.getSelectedIndex() > 0) {
                nivel = (String) rNivel.getSelectedItem();
            }
            datos = analisis.rankingIndividual(d, nivel);
        }
        Map<String, List<Double>> series = new LinkedHashMap<>();
        series.put(serie, datos.getValores());
        barrasRanking.setFormatoValor(GraficoBase::formatoNumero);
        barrasRanking.setDatos(titulo, ejeY, datos.getEtiquetas(), series);
    }
}
