package igu;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.stage.Screen;
import modelo.EstadoRecordatorio;
import modelo.Recordatorio;
import notificaciones.NotificacionesEscritorio;
import observador.EventoRecordatorio;
import servicios.GestorRecordatorios;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public class MarcoPrincipal {
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm");
    private static final Locale LOCALE = Locale.forLanguageTag("es-AR");

    private final Stage stage;
    private final GestorRecordatorios gestor;
    private final Runnable accionSalida;
    private final NotificacionesEscritorio notificacionesEscritorio;
    private final ObservableList<Recordatorio> recordatoriosVisibles = FXCollections.observableArrayList();
    private final TableView<Recordatorio> tabla = new TableView<>(recordatoriosVisibles);
    private final TextField campoTitulo = new TextField();
    private final TextArea campoDescripcion = new TextArea();
    private final DatePicker campoFecha = new DatePicker(LocalDate.now());
    private final TextField campoHora = new TextField(LocalTime.now().withSecond(0).withNano(0).format(FORMATO_HORA));
    private final TextField campoAnticipacion = new TextField("15");
    private final Label errorFormulario = new Label();
    private final Label mesCalendario = new Label();
    private final Label etiquetaFiltroFecha = new Label();
    private final Label contadorRecordatorios = new Label();
    private final Label estadoSincronizacion = new Label("Esperando la primera sincronización");
    private final Label estadoNotificacion = new Label("Sin notificaciones emitidas");
    private final Label estadoSonido = new Label("Sin tonos emitidos");
    private final Label flujoEvento = new Label("El gestor está esperando eventos");
    private final Label flujoNotificacion = new Label("Sin notificaciones enviadas");
    private final Label flujoActualizacion = new Label("La lista está sincronizada");
    private final ComboBox<String> filtroEstado = new ComboBox<>();
    private final Button botonFiltroFecha = new Button();
    private final GridPane cuadriculaCalendario = new GridPane();

    private YearMonth mesVisible = YearMonth.now();
    private LocalDate fechaSeleccionada = LocalDate.now();
    private boolean mostrarTodosLosDias = true;
    private int eventosRecibidos;

    public MarcoPrincipal(Stage stage, GestorRecordatorios gestor, Runnable accionSalida) {
        this.stage = stage;
        this.gestor = gestor;
        this.accionSalida = accionSalida;
        this.notificacionesEscritorio = new NotificacionesEscritorio(
                this::show, this.accionSalida);

        stage.setTitle("Gestor de Recordatorios");
        javafx.geometry.Rectangle2D areaPantalla = Screen.getPrimary().getVisualBounds();
        double anchoMinimo = Math.min(780, areaPantalla.getWidth());
        double altoMinimo = Math.min(520, areaPantalla.getHeight());
        stage.setMinWidth(anchoMinimo);
        stage.setMinHeight(altoMinimo);
        stage.setWidth(Math.max(anchoMinimo, Math.min(1366, areaPantalla.getWidth() * 0.94)));
        stage.setHeight(Math.max(altoMinimo, Math.min(820, areaPantalla.getHeight() * 0.94)));
        stage.setOnCloseRequest(evento -> {
            if (notificacionesEscritorio.hasTrayIcon()) {
                evento.consume();
                stage.hide();
            } else {
                this.accionSalida.run();
            }
        });

        BorderPane raiz = new BorderPane();
        raiz.getStyleClass().add("app-root");
        raiz.setPadding(new Insets(14));
        raiz.setCenter(createMainContent());
        Scene escena = new Scene(raiz, stage.getWidth(), stage.getHeight());
        escena.getStylesheets().add(getClass().getResource("/styles.css").toExternalForm());
        stage.setScene(escena);

        configureTable();
        renderCalendar();
        refresh();
    }

    public NotificacionesEscritorio getDesktopNotifications() {
        return notificacionesEscritorio;
    }

    public void show() {
        stage.show();
        stage.toFront();
    }

    public void refresh() {
        List<Recordatorio> todos = gestor.getRecordatorios();
        long pendientes = todos.stream()
                .filter(recordatorio -> recordatorio.getDisplayStatus(LocalDateTime.now())
                        == EstadoRecordatorio.PENDIENTE)
                .count();
        long vencidos = todos.stream()
                .filter(recordatorio -> recordatorio.getDisplayStatus(LocalDateTime.now())
                        == EstadoRecordatorio.VENCIDO)
                .count();
        contadorRecordatorios.setText(pendientes + " pendientes  ·  " + vencidos + " vencidos");

        String estadoSeleccionado = filtroEstado.getValue();
        List<Recordatorio> filtrados = new ArrayList<>();
        for (Recordatorio recordatorio : todos) {
            EstadoRecordatorio estado = recordatorio.getDisplayStatus(LocalDateTime.now());
            if (!mostrarTodosLosDias && !recordatorio.getDueDateTime().toLocalDate().equals(fechaSeleccionada)) {
                continue;
            }
            if (estadoSeleccionado != null && !estadoSeleccionado.equals("Todos los estados")
                    && !estadoSeleccionado.equals(nombreEstado(estado))) {
                continue;
            }
            filtrados.add(recordatorio);
        }
        recordatoriosVisibles.setAll(filtrados);
        estadoSincronizacion.setText(todos.size() + " recordatorio(s) sincronizado(s)");
    }

    public void handleEvent(EventoRecordatorio evento) {
        refresh();
        eventosRecibidos++;
        String tipo = evento.eventType() == observador.TipoEventoRecordatorio.NOTIFICACION_ANTICIPADA
                ? "Aviso anticipado"
                : "Recordatorio vencido";
        String tituloCorto = evento.title().length() > 30
                ? evento.title().substring(0, 27) + "..."
                : evento.title();

        estadoNotificacion.setText(tipo + ": " + tituloCorto);
        estadoSonido.setText("Alerta sonora activada");
        flujoEvento.setText("El gestor detectó: " + tituloCorto);
        flujoNotificacion.setText("Notificación enviada · evento " + eventosRecibidos);
        flujoActualizacion.setText("Lista actualizada en tiempo real");
    }

    private HBox createMainContent() {
        VBox columnaIzquierda = new VBox(14, createCalendarCard(), createFormCard());
        columnaIzquierda.setPrefWidth(340);
        columnaIzquierda.setMinWidth(280);
        ScrollPane panelIzquierdo = createSideScrollPane(columnaIzquierda, 340);
        panelIzquierdo.setMinWidth(280);

        VBox columnaCentral = createRegistryColumn();
        HBox.setHgrow(columnaCentral, Priority.ALWAYS);

        VBox columnaDerecha = createObserverColumn();
        columnaDerecha.setPrefWidth(250);
        columnaDerecha.setMinWidth(230);
        ScrollPane panelDerecho = createSideScrollPane(columnaDerecha, 250);
        panelDerecho.setMinWidth(230);

        HBox contenido = new HBox(20, panelIzquierdo, columnaCentral, panelDerecho);
        contenido.setAlignment(Pos.TOP_LEFT);
        contenido.widthProperty().addListener((observable, anterior, ancho) -> {
            boolean mostrarObserver = ancho.doubleValue() >= 1180;
            panelDerecho.setVisible(mostrarObserver);
            panelDerecho.setManaged(mostrarObserver);

            if (ancho.doubleValue() < 900) {
                panelIzquierdo.setPrefWidth(300);
            } else {
                panelIzquierdo.setPrefWidth(340);
            }
        });
        return contenido;
    }

    private ScrollPane createSideScrollPane(VBox contenido, double anchoPreferido) {
        ScrollPane panel = new ScrollPane(contenido);
        panel.getStyleClass().add("side-scroll-pane");
        panel.setFitToWidth(true);
        panel.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        panel.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        panel.setPrefViewportWidth(anchoPreferido);
        panel.setMaxWidth(Double.MAX_VALUE);
        return panel;
    }

    private VBox createCalendarCard() {
        Label titulo = new Label("Calendario");
        titulo.getStyleClass().add("section-title");
        Label ayuda = new Label("Selecciona un día para filtrar el registro");
        ayuda.getStyleClass().add("subtle-text");

        Button anterior = new Button("‹");
        anterior.getStyleClass().add("calendar-nav");
        anterior.setOnAction(evento -> {
            mesVisible = mesVisible.minusMonths(1);
            renderCalendar();
        });
        Button siguiente = new Button("›");
        siguiente.getStyleClass().add("calendar-nav");
        siguiente.setOnAction(evento -> {
            mesVisible = mesVisible.plusMonths(1);
            renderCalendar();
        });

        mesCalendario.getStyleClass().add("calendar-month");
        HBox barraMes = new HBox(anterior, mesCalendario, siguiente);
        barraMes.setAlignment(Pos.CENTER);
        HBox.setHgrow(mesCalendario, Priority.ALWAYS);
        mesCalendario.setMaxWidth(Double.MAX_VALUE);
        mesCalendario.setAlignment(Pos.CENTER);

        cuadriculaCalendario.getStyleClass().add("calendar-grid");
        cuadriculaCalendario.setHgap(4);
        cuadriculaCalendario.setVgap(5);
        for (int columna = 0; columna < 7; columna++) {
            ColumnConstraints restriccion = new ColumnConstraints();
            restriccion.setPercentWidth(100.0 / 7);
            cuadriculaCalendario.getColumnConstraints().add(restriccion);
        }

        VBox tarjeta = new VBox(11, titulo, ayuda, barraMes, cuadriculaCalendario);
        tarjeta.getStyleClass().add("card");
        tarjeta.getStyleClass().add("calendar-card");
        return tarjeta;
    }

    private void renderCalendar() {
        mesCalendario.setText(mesVisible.format(
                DateTimeFormatter.ofPattern("MMMM yyyy", LOCALE)));
        mesCalendario.setText(capitalizar(mesCalendario.getText()));
        cuadriculaCalendario.getChildren().clear();

        String[] diasSemana = {"L", "M", "X", "J", "V", "S", "D"};
        for (int columna = 0; columna < diasSemana.length; columna++) {
            Label dia = new Label(diasSemana[columna]);
            dia.getStyleClass().add("weekday-label");
            dia.setMaxWidth(Double.MAX_VALUE);
            dia.setAlignment(Pos.CENTER);
            cuadriculaCalendario.add(dia, columna, 0);
        }

        LocalDate primerDia = mesVisible.atDay(1);
        int desplazamiento = primerDia.getDayOfWeek().getValue() - 1;
        LocalDate inicio = primerDia.minusDays(desplazamiento);
        for (int indice = 0; indice < 42; indice++) {
            LocalDate fecha = inicio.plusDays(indice);
            Button dia = new Button(Integer.toString(fecha.getDayOfMonth()));
            dia.getStyleClass().add("calendar-day");
            if (!YearMonth.from(fecha).equals(mesVisible)) {
                dia.getStyleClass().add("outside-month");
            }
            if (fecha.equals(LocalDate.now())) {
                dia.getStyleClass().add("today");
            }
            if (fecha.equals(fechaSeleccionada)) {
                dia.getStyleClass().add("selected-day");
            }
            dia.setMaxWidth(Double.MAX_VALUE);
            dia.setOnAction(evento -> {
                fechaSeleccionada = fecha;
                mesVisible = YearMonth.from(fecha);
                mostrarTodosLosDias = false;
                updateDateFilterButton();
                renderCalendar();
                refresh();
            });
            cuadriculaCalendario.add(dia, indice % 7, indice / 7 + 1);
        }
    }

    private VBox createFormCard() {
        Label titulo = new Label("Nuevo recordatorio");
        titulo.getStyleClass().add("section-title");

        Label etiquetaTitulo = fieldLabel("TÍTULO");
        campoTitulo.setPromptText("Ej. Entregar informe final");
        campoTitulo.getStyleClass().add("form-input");

        Label etiquetaDescripcion = fieldLabel("DESCRIPCIÓN");
        campoDescripcion.setPromptText("Añade contexto o indicaciones...");
        campoDescripcion.getStyleClass().add("form-input");
        campoDescripcion.setPrefRowCount(2);

        Label etiquetaFecha = fieldLabel("FECHA");
        campoFecha.setMaxWidth(Double.MAX_VALUE);
        campoFecha.getStyleClass().add("form-input");

        Label etiquetaHora = fieldLabel("HORA");
        campoHora.setPromptText("HH:mm");
        campoHora.getStyleClass().add("form-input");

        Label etiquetaAnticipacion = fieldLabel("AVISO ANTICIPADO (MIN)");
        campoAnticipacion.getStyleClass().add("form-input");

        GridPane fechaHora = new GridPane();
        fechaHora.setHgap(10);
        ColumnConstraints columnaFecha = new ColumnConstraints();
        columnaFecha.setPercentWidth(52);
        ColumnConstraints columnaHora = new ColumnConstraints();
        columnaHora.setPercentWidth(48);
        fechaHora.getColumnConstraints().addAll(columnaFecha, columnaHora);
        fechaHora.add(etiquetaFecha, 0, 0);
        fechaHora.add(etiquetaHora, 1, 0);
        fechaHora.add(campoFecha, 0, 1);
        fechaHora.add(campoHora, 1, 1);

        errorFormulario.getStyleClass().add("form-error");
        errorFormulario.setWrapText(true);

        Button guardar = new Button("Guardar recordatorio");
        guardar.getStyleClass().add("primary-button");
        guardar.setMaxWidth(Double.MAX_VALUE);
        guardar.setOnAction(evento -> saveRecordatorio());

        Button cancelar = new Button("Cancelar edición");
        cancelar.getStyleClass().add("link-button");
        cancelar.setMaxWidth(Double.MAX_VALUE);
        cancelar.setOnAction(evento -> clearForm());

        VBox tarjeta = new VBox(9, titulo, etiquetaTitulo, campoTitulo,
                etiquetaDescripcion, campoDescripcion, fechaHora,
                etiquetaAnticipacion, campoAnticipacion, errorFormulario, guardar, cancelar);
        tarjeta.getStyleClass().add("card");
        tarjeta.getStyleClass().add("form-card");
        return tarjeta;
    }

    private VBox createRegistryColumn() {
        Label titulo = new Label("Registro de recordatorios");
        titulo.getStyleClass().add("section-title");
        contadorRecordatorios.getStyleClass().add("count-badge");
        Region espacio = new Region();
        HBox.setHgrow(espacio, Priority.ALWAYS);
        HBox encabezado = new HBox(10, titulo, espacio, contadorRecordatorios);
        encabezado.setAlignment(Pos.CENTER_LEFT);

        Label vista = new Label("Vista");
        vista.getStyleClass().add("subtle-text");
        filtroEstado.getItems().addAll(
                "Todos los estados", "Pendientes", "Vencidos", "Completados");
        filtroEstado.setValue("Todos los estados");
        filtroEstado.getStyleClass().add("status-filter");
        filtroEstado.setOnAction(evento -> refresh());

        updateDateFilterButton();
        botonFiltroFecha.getStyleClass().add("soft-button");
        botonFiltroFecha.setOnAction(evento -> {
            mostrarTodosLosDias = !mostrarTodosLosDias;
            updateDateFilterButton();
            refresh();
        });
        HBox filtros = new HBox(9, vista, filtroEstado, botonFiltroFecha);
        filtros.setAlignment(Pos.CENTER_LEFT);
        filtros.getStyleClass().add("filter-bar");

        VBox tablaCard = new VBox(tabla);
        tablaCard.getStyleClass().add("card");
        VBox.setVgrow(tabla, Priority.ALWAYS);
        VBox.setVgrow(tablaCard, Priority.ALWAYS);

        Button reprogramar = new Button("Reprogramar");
        reprogramar.getStyleClass().add("soft-button");
        reprogramar.setOnAction(evento -> rescheduleSelected());
        Button completar = new Button("Marcar completado");
        completar.getStyleClass().add("primary-button");
        completar.setOnAction(evento -> completeSelected());
        Button eliminar = new Button("Eliminar");
        eliminar.getStyleClass().add("danger-button");
        eliminar.setOnAction(evento -> deleteSelected());
        HBox acciones = new HBox(9, reprogramar, completar, eliminar);
        acciones.setAlignment(Pos.CENTER_RIGHT);

        VBox columna = new VBox(12, encabezado, filtros, tablaCard, acciones);
        columna.getStyleClass().add("registry-column");
        VBox.setVgrow(tablaCard, Priority.ALWAYS);
        return columna;
    }

    private VBox createObserverColumn() {
        Label titulo = new Label("Panel Observer");
        titulo.getStyleClass().add("section-title");
        Label subtitulo = new Label("Reacciones del Sujeto en tiempo real");
        subtitulo.getStyleClass().add("subtle-text");

        VBox registroCard = createObserverCard("01", "Registro de pendientes",
                "Sincroniza lista y calendario", estadoSincronizacion);
        VBox notificacionCard = createObserverCard("02", "Notificación de escritorio",
                "Toast visual en pantalla", estadoNotificacion);
        VBox sonidoCard = createObserverCard("03", "Alerta sonora",
                "Beep + indicador visual", estadoSonido);

        Label flujoTitulo = new Label("FLUJO DE EVENTOS");
        flujoTitulo.getStyleClass().add("flow-title");
        VBox flujoCard = new VBox(10,
                flujoTitulo,
                createFlowRow("1", flujoEvento),
                createFlowRow("2", flujoNotificacion),
                createFlowRow("3", flujoActualizacion));
        flujoCard.getStyleClass().add("flow-card");

        VBox columna = new VBox(10, titulo, subtitulo, registroCard,
                notificacionCard, sonidoCard, flujoCard);
        columna.getStyleClass().add("observer-column");
        return columna;
    }

    private VBox createObserverCard(String numero, String titulo, String subtitulo, Label estado) {
        Label indicador = new Label(numero);
        indicador.getStyleClass().add("observer-number");
        Label tituloLabel = new Label(titulo);
        tituloLabel.getStyleClass().add("observer-title");
        Label subtituloLabel = new Label(subtitulo);
        subtituloLabel.getStyleClass().add("subtle-text");
        VBox textos = new VBox(3, tituloLabel, subtituloLabel);
        HBox encabezado = new HBox(10, indicador, textos);
        encabezado.setAlignment(Pos.CENTER_LEFT);
        estado.getStyleClass().add("observer-status");
        estado.setWrapText(true);
        VBox tarjeta = new VBox(10, encabezado, estado);
        tarjeta.getStyleClass().add("card");
        tarjeta.getStyleClass().add("observer-card");
        return tarjeta;
    }

    private HBox createFlowRow(String numero, Label detalle) {
        Label indicador = new Label(numero);
        indicador.getStyleClass().add("flow-number");
        detalle.getStyleClass().add("flow-detail");
        HBox fila = new HBox(9, indicador, detalle);
        fila.setAlignment(Pos.CENTER_LEFT);
        return fila;
    }

    private void configureTable() {
        tabla.getStyleClass().add("reminders-table");
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tabla.setPlaceholder(new Label("No hay recordatorios en esta vista"));
        tabla.getSelectionModel().selectedItemProperty().addListener((observable, anterior, seleccionado) -> {
            if (seleccionado != null) {
                loadSelectedRecordatorio(seleccionado);
            }
        });

        TableColumn<Recordatorio, String> titulo = new TableColumn<>("RECORDATORIO");
        titulo.setCellValueFactory(celda -> new SimpleStringProperty(celda.getValue().getTitle()));
        titulo.setPrefWidth(175);

        TableColumn<Recordatorio, String> vencimiento = new TableColumn<>("VENCIMIENTO");
        vencimiento.setCellValueFactory(celda -> new SimpleStringProperty(
                celda.getValue().getDueDateTime().format(
                        DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))));
        vencimiento.setPrefWidth(145);

        TableColumn<Recordatorio, String> estado = new TableColumn<>("ESTADO");
        estado.setCellValueFactory(celda -> new SimpleStringProperty(
                nombreEstado(celda.getValue().getDisplayStatus(LocalDateTime.now()))));
        estado.setCellFactory(columna -> new TableCell<>() {
            @Override
            protected void updateItem(String valor, boolean vacio) {
                super.updateItem(valor, vacio);
                getStyleClass().removeAll("status-pending", "status-overdue", "status-completed");
                if (vacio || valor == null) {
                    setText(null);
                } else {
                    setText(valor);
                    getStyleClass().add(switch (valor) {
                        case "Vencido" -> "status-overdue";
                        case "Completado" -> "status-completed";
                        default -> "status-pending";
                    });
                }
            }
        });
        estado.setPrefWidth(100);

        TableColumn<Recordatorio, String> detalle = new TableColumn<>("DETALLE");
        detalle.setCellValueFactory(celda -> {
            Recordatorio recordatorio = celda.getValue();
            String valor = recordatorio.getDescription().isBlank()
                    ? textoAnticipacion(recordatorio)
                    : recordatorio.getDescription();
            return new SimpleStringProperty(valor);
        });
        detalle.setPrefWidth(150);
        tabla.getColumns().setAll(titulo, vencimiento, estado, detalle);
    }

    private void saveRecordatorio() {
        try {
            String titulo = campoTitulo.getText().trim();
            String descripcion = campoDescripcion.getText().trim();
            if (titulo.isEmpty() || titulo.length() > 100) {
                throw new IllegalArgumentException("El título debe tener entre 1 y 100 caracteres.");
            }
            if (descripcion.length() > 500) {
                throw new IllegalArgumentException("La descripción no puede superar 500 caracteres.");
            }
            if (campoFecha.getValue() == null) {
                throw new IllegalArgumentException("Selecciona una fecha válida.");
            }

            LocalDate fecha = campoFecha.getValue();
            LocalTime hora = LocalTime.parse(campoHora.getText().trim(), FORMATO_HORA);
            LocalDateTime vencimiento = LocalDateTime.of(fecha, hora);
            int anticipacion;
            try {
                anticipacion = Integer.parseInt(campoAnticipacion.getText().trim());
            } catch (NumberFormatException excepcion) {
                throw new IllegalArgumentException("Los minutos de anticipación deben ser un número.");
            }
            if (anticipacion < 0 || anticipacion > 10080) {
                throw new IllegalArgumentException("Los minutos deben estar entre 0 y 10080.");
            }

            Recordatorio seleccionado = tabla.getSelectionModel().getSelectedItem();
            if (seleccionado == null) {
                Recordatorio recordatorio = new Recordatorio(UUID.randomUUID().toString(), titulo,
                        descripcion, vencimiento, anticipacion, EstadoRecordatorio.PENDIENTE, false, false);
                gestor.addRecordatorio(recordatorio);
            } else {
                Recordatorio actualizado = new Recordatorio(seleccionado.getId(), titulo, descripcion,
                        vencimiento, anticipacion, seleccionado.getStatus(), false, false);
                gestor.updateRecordatorio(actualizado);
            }
            clearForm();
            refresh();
        } catch (DateTimeParseException excepcion) {
            mostrarError("Ingresa la hora con formato HH:mm.");
        } catch (IllegalArgumentException excepcion) {
            mostrarError(excepcion.getMessage());
        }
    }

    private void loadSelectedRecordatorio(Recordatorio recordatorio) {
        campoTitulo.setText(recordatorio.getTitle());
        campoDescripcion.setText(recordatorio.getDescription());
        campoFecha.setValue(recordatorio.getDueDateTime().toLocalDate());
        campoHora.setText(recordatorio.getDueDateTime().format(FORMATO_HORA));
        campoAnticipacion.setText(Integer.toString(recordatorio.getAdvanceMinutes()));
        errorFormulario.setText("");
    }

    private void rescheduleSelected() {
        Recordatorio recordatorio = tabla.getSelectionModel().getSelectedItem();
        if (recordatorio == null) {
            mostrarError("Selecciona un recordatorio para reprogramarlo.");
            return;
        }
        loadSelectedRecordatorio(recordatorio);
        campoFecha.requestFocus();
        errorFormulario.setText("Cambia la fecha u hora y pulsa «Guardar recordatorio».");
    }

    private void completeSelected() {
        Recordatorio recordatorio = tabla.getSelectionModel().getSelectedItem();
        if (recordatorio == null) {
            mostrarError("Selecciona un recordatorio.");
            return;
        }
        gestor.markCompleted(recordatorio.getId());
        clearForm();
        refresh();
    }

    private void deleteSelected() {
        Recordatorio recordatorio = tabla.getSelectionModel().getSelectedItem();
        if (recordatorio == null) {
            mostrarError("Selecciona un recordatorio.");
            return;
        }
        Alert confirmacion = new Alert(Alert.AlertType.CONFIRMATION,
                "¿Eliminar el recordatorio seleccionado?");
        confirmacion.setTitle("Confirmar eliminación");
        confirmacion.setHeaderText(null);
        confirmacion.initOwner(stage);
        if (confirmacion.showAndWait().orElse(null) == javafx.scene.control.ButtonType.OK) {
            gestor.deleteRecordatorio(recordatorio.getId());
            clearForm();
            refresh();
        }
    }

    private void clearForm() {
        tabla.getSelectionModel().clearSelection();
        campoTitulo.clear();
        campoDescripcion.clear();
        campoFecha.setValue(fechaSeleccionada);
        campoHora.setText(LocalTime.now().withSecond(0).withNano(0).format(FORMATO_HORA));
        campoAnticipacion.setText("15");
        errorFormulario.setText("");
    }

    private void mostrarError(String mensaje) {
        errorFormulario.setText(mensaje);
    }

    private void updateDateFilterButton() {
        botonFiltroFecha.setText(mostrarTodosLosDias
                ? "Todos los días"
                : fechaSeleccionada.format(DateTimeFormatter.ofPattern("dd MMM", LOCALE)));
    }

    private static Label fieldLabel(String texto) {
        Label etiqueta = new Label(texto);
        etiqueta.getStyleClass().add("field-label");
        return etiqueta;
    }

    private static String nombreEstado(EstadoRecordatorio estado) {
        return switch (estado) {
            case PENDIENTE -> "Pendiente";
            case VENCIDO -> "Vencido";
            case COMPLETADO -> "Completado";
        };
    }

    private static String textoAnticipacion(Recordatorio recordatorio) {
        return recordatorio.getAdvanceMinutes() == 0
                ? "Aviso desactivado"
                : "Aviso " + recordatorio.getAdvanceMinutes() + " min antes";
    }

    private static String capitalizar(String texto) {
        if (texto.isEmpty()) {
            return texto;
        }
        return texto.substring(0, 1).toUpperCase(LOCALE) + texto.substring(1);
    }
}
