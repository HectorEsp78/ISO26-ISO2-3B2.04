package es.uclm.esi.iso2.cliente.presentacion;

import es.uclm.esi.iso2.cliente.logica.FormatosListasEspera;
import es.uclm.esi.iso2.cliente.logica.GestorListasEsperaCliente;
import es.uclm.esi.iso2.cliente.logica.ResultadoListaEspera;
import es.uclm.esi.iso2.comun.dominio.EntradaListaEspera;
import es.uclm.esi.iso2.comun.dominio.EstadoListaEspera;
import es.uclm.esi.iso2.comun.dominio.FiltroListaEsperaDTO;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.Window;
import javafx.util.StringConverter;

import java.util.Optional;
import java.util.function.Function;

/**
 * Controlador JavaFX de la pantalla principal de administración de listas de espera
 * (frontera {@code PantallaListasEspera}, CU15).
 *
 * <p>Delega toda validación y comunicación en {@link GestorListasEsperaCliente} (DEC-059 y DEC-060).</p>
 */
public class PantallaListasEspera {

    private final GestorListasEsperaCliente gestor;

    @FXML private ComboBox<TipoPrueba> comboTipoPrueba;
    @FXML private ComboBox<Prioridad> comboPrioridad;
    @FXML private ComboBox<EstadoListaEspera> comboEstado;
    @FXML private TextField campoDni;
    @FXML private Button botonBuscar;
    @FXML private Button botonLimpiar;
    @FXML private TableView<EntradaListaEspera> tablaEntradas;
    @FXML private Label etiquetaDetalle;
    @FXML private Button botonAnadir;
    @FXML private Button botonCambiarPrioridad;
    @FXML private Button botonAsignarHueco;
    @FXML private Button botonRetirar;
    @FXML private Label mensaje;

    public PantallaListasEspera(GestorListasEsperaCliente gestor) {
        this.gestor = gestor;
    }

    @FXML
    private void initialize() {
        configurarComboOpcional(comboTipoPrueba, "Todos los tipos",
                t -> t.nombre() + " (" + FormatosListasEspera.duracion(t.duracionMinutos()) + ")");
        configurarComboOpcional(comboPrioridad, "Todas", FormatosListasEspera::prioridad);
        configurarComboOpcional(comboEstado, "Todos los estados", FormatosListasEspera::estado);

        comboPrioridad.getItems().add(null);
        comboPrioridad.getItems().addAll(Prioridad.values());
        comboPrioridad.getSelectionModel().selectFirst();

        comboEstado.getItems().add(null);
        comboEstado.getItems().addAll(EstadoListaEspera.values());
        comboEstado.setValue(EstadoListaEspera.EN_ESPERA);

        columna(tablaEntradas, "ID", 65, e -> String.valueOf(e.id()));
        columna(tablaEntradas, "Solicitud", 90, e -> FormatosListasEspera.codigoSolicitud(e.idSolicitud()));
        columna(tablaEntradas, "Paciente (DNI)", 120, EntradaListaEspera::dniPaciente);
        columna(tablaEntradas, "Tipo de prueba", 230, e -> gestor.nombreTipoPrueba(e.idTipoPrueba())
                + " (" + FormatosListasEspera.duracion(gestor.duracionTipoPrueba(e.idTipoPrueba())) + ")");
        columna(tablaEntradas, "Prioridad", 105, e -> FormatosListasEspera.prioridad(e.prioridad()));
        columna(tablaEntradas, "Fecha entrada", 145, e -> FormatosListasEspera.fechaHora(e.fechaEntrada()));
        columna(tablaEntradas, "Estado", 105, e -> FormatosListasEspera.estado(e.estado()));

        tablaEntradas.getSelectionModel().selectedItemProperty()
                .addListener((obs, antes, ahora) -> mostrarDetalle(ahora));

        mostrarDetalle(null);
        cargarCatalogosYLista();
    }

    private void cargarCatalogosYLista() {
        TareaListasEspera.ejecutar(gestor::cargarCatalogos, this::ocupado, r -> {
            comboTipoPrueba.getItems().clear();
            comboTipoPrueba.getItems().add(null);
            comboTipoPrueba.getItems().addAll(gestor.tiposPrueba());
            comboTipoPrueba.getSelectionModel().selectFirst();
            if (!r.exito()) {
                mostrarMensaje(r);
            }
            cargarEntradas();
        });
    }

    /** Flujo 6.1: consulta y muestra la lista filtrada y ordenada (RN-04). */
    @FXML
    public void cargarEntradas() {
        campoDni.getStyleClass().remove("campo-error");
        TipoPrueba tipo = comboTipoPrueba.getValue();
        FiltroListaEsperaDTO filtro = new FiltroListaEsperaDTO(
                tipo == null ? null : tipo.id(),
                comboPrioridad.getValue(),
                comboEstado.getValue(),
                campoDni.getText());
        TareaListasEspera.ejecutar(() -> gestor.buscar(filtro), this::ocupado, r -> {
            if (r.exito()) {
                tablaEntradas.getItems().setAll(r.valor());
                if (r.valor().isEmpty()) {
                    tablaEntradas.setPlaceholder(new Label(r.mensaje()));
                    informar(r.mensaje());
                } else {
                    mostrarMensaje(r);
                }
            } else {
                campoDni.getStyleClass().add("campo-error");
                mostrarMensaje(r);
            }
            mostrarDetalle(tablaEntradas.getSelectionModel().getSelectedItem());
        });
    }

    @FXML
    private void limpiarFiltros() {
        comboTipoPrueba.setValue(null);
        comboPrioridad.setValue(null);
        comboEstado.setValue(EstadoListaEspera.EN_ESPERA);
        campoDni.clear();
        cargarEntradas();
    }

    /** Flujo 6.2: abre el formulario modal para añadir una entrada en lista de espera. */
    @FXML
    public void onAnadirEntrada() {
        Optional<EntradaListaEspera> creada = FormularioEntradaEspera.abrir(ventana(), gestor);
        creada.ifPresent(entrada -> {
            cargarEntradas();
            mostrarOk("Entrada nº " + entrada.id() + " registrada en lista de espera ("
                    + FormatosListasEspera.codigoSolicitud(entrada.idSolicitud()) + ").");
        });
    }

    /** Flujo 6.3: abre el diálogo modal para cambiar prioridad conservando antigüedad. */
    @FXML
    public void onCambiarPrioridad() {
        EntradaListaEspera seleccionada = tablaEntradas.getSelectionModel().getSelectedItem();
        if (!gestor.puedeGestionar(seleccionada)) {
            return;
        }
        Optional<EntradaListaEspera> actualizada = DialogoCambiarPrioridad.abrir(ventana(), gestor, seleccionada);
        actualizada.ifPresent(entrada -> {
            cargarEntradas();
            mostrarOk("Prioridad de la entrada nº " + entrada.id() + " actualizada a "
                    + FormatosListasEspera.prioridad(entrada.prioridad()) + ".");
        });
    }

    /** Flujo 6.4: abre el diálogo modal para consultar huecos y asignar cita atómicamente. */
    @FXML
    public void onAsignarHueco() {
        EntradaListaEspera seleccionada = tablaEntradas.getSelectionModel().getSelectedItem();
        if (!gestor.puedeGestionar(seleccionada)) {
            return;
        }
        DialogoAsignarHueco.abrir(ventana(), gestor, seleccionada).ifPresent(res -> {
            cargarEntradas();
            mostrarOk("Cita nº " + res.cita().id() + " asignada ("
                    + FormatosListasEspera.fechaHora(res.cita().inicio()) + " · "
                    + gestor.nombreRecurso(res.cita().idRecurso()) + ").");
        });
    }

    /** Flujo 6.5: solicita motivo obligatorio y confirmación para retirar lógicamente la entrada. */
    @FXML
    public void onRetirarEntrada() {
        EntradaListaEspera seleccionada = tablaEntradas.getSelectionModel().getSelectedItem();
        if (!gestor.puedeGestionar(seleccionada)) {
            return;
        }
        Optional<String> motivo = pedirMotivoRetirada(seleccionada);
        if (motivo.isEmpty()) {
            informar("Retirada cancelada. La entrada no ha sufrido cambios.");
            return;
        }
        TareaListasEspera.ejecutar(() -> gestor.retirar(seleccionada.id(), motivo.get()), this::ocupado, r -> {
            if (r.exito()) {
                cargarEntradas();
                mostrarOk(r.mensaje());
            } else {
                mostrarMensaje(r);
            }
        });
    }

    private Optional<String> pedirMotivoRetirada(EntradaListaEspera entrada) {
        Dialog<String> dialogo = new Dialog<>();
        dialogo.initOwner(ventana());
        dialogo.setTitle("Retirar entrada de la lista de espera");
        dialogo.setHeaderText("¿Confirma retirar la entrada nº " + entrada.id()
                + " (Paciente " + entrada.dniPaciente() + " · "
                + FormatosListasEspera.codigoSolicitud(entrada.idSolicitud()) + ")?");

        ButtonType confirmar = new ButtonType("Confirmar retirada", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelar = new ButtonType("Cancelar", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialogo.getDialogPane().getButtonTypes().addAll(confirmar, cancelar);

        TextArea areaMotivo = new TextArea();
        areaMotivo.setPromptText("Motivo de retirada obligatorio (1 a 255 caracteres)");
        areaMotivo.setPrefRowCount(3);
        areaMotivo.setWrapText(true);

        Label nota = new Label("Baja lógica: no borra el registro ni cancela la solicitud en CU06 (RN-08).");
        nota.getStyleClass().add("nota");
        nota.setWrapText(true);

        VBox contenido = new VBox(8, new Label("Motivo de la retirada *:"), areaMotivo, nota);
        contenido.setPrefWidth(420);
        dialogo.getDialogPane().setContent(contenido);
        dialogo.setResultConverter(boton -> boton == confirmar ? areaMotivo.getText() : null);
        return dialogo.showAndWait();
    }

    private void mostrarDetalle(EntradaListaEspera entrada) {
        if (entrada == null) {
            etiquetaDetalle.setText("Selecciona una entrada de la lista para ver su detalle.");
        } else {
            StringBuilder sb = new StringBuilder();
            sb.append("Detalle entrada ").append(entrada.id())
                    .append(" · Paciente: ").append(entrada.dniPaciente())
                    .append(" · ").append(FormatosListasEspera.codigoSolicitud(entrada.idSolicitud()))
                    .append(" · Prueba: ").append(gestor.nombreTipoPrueba(entrada.idTipoPrueba()))
                    .append(" · Prioridad: ").append(FormatosListasEspera.prioridad(entrada.prioridad()))
                    .append(" · Entrada: ").append(FormatosListasEspera.fechaHora(entrada.fechaEntrada()))
                    .append(" · Estado: ").append(FormatosListasEspera.estado(entrada.estado()))
                    .append("\nObservaciones: ").append(FormatosListasEspera.oGuion(entrada.observaciones()));
            if (!entrada.motivoCambioPrioridad().isBlank()) {
                sb.append(" · Último motivo cambio prioridad: ").append(entrada.motivoCambioPrioridad());
            }
            if (entrada.idCitaAsignada() != null) {
                sb.append(" · Cita asignada: nº ").append(entrada.idCitaAsignada());
            }
            if (!entrada.motivoRetirada().isBlank()) {
                sb.append(" · Motivo retirada: ").append(entrada.motivoRetirada());
            }
            if (entrada.fechaResolucion() != null) {
                sb.append(" · Resolución: ").append(FormatosListasEspera.fechaHora(entrada.fechaResolucion()));
            }
            etiquetaDetalle.setText(sb.toString());
        }
        actualizarBotones();
    }

    private void actualizarBotones() {
        EntradaListaEspera seleccionada = tablaEntradas.getSelectionModel().getSelectedItem();
        boolean gestionable = gestor.puedeGestionar(seleccionada);
        botonCambiarPrioridad.setDisable(!gestionable);
        botonAsignarHueco.setDisable(!gestionable);
        botonRetirar.setDisable(!gestionable);
    }

    private void ocupado(boolean ocupado) {
        comboTipoPrueba.setDisable(ocupado);
        comboPrioridad.setDisable(ocupado);
        comboEstado.setDisable(ocupado);
        campoDni.setDisable(ocupado);
        botonBuscar.setDisable(ocupado);
        botonLimpiar.setDisable(ocupado);
        botonAnadir.setDisable(ocupado);
        if (ocupado) {
            botonCambiarPrioridad.setDisable(true);
            botonAsignarHueco.setDisable(true);
            botonRetirar.setDisable(true);
            informar("Conectando con el servidor…");
        } else {
            actualizarBotones();
        }
    }

    private void mostrarMensaje(ResultadoListaEspera<?> r) {
        mensaje.setText(r.mensaje() == null ? "" : r.mensaje());
        estilo(r.exito() ? "mensaje-ok" : "mensaje-error");
    }

    private void mostrarOk(String texto) {
        mensaje.setText(texto);
        estilo("mensaje-ok");
    }

    private void informar(String texto) {
        mensaje.setText(texto);
        estilo("mensaje-info");
    }

    private void estilo(String clase) {
        mensaje.getStyleClass().removeAll("mensaje-ok", "mensaje-error", "mensaje-info");
        mensaje.getStyleClass().add(clase);
    }

    private Window ventana() {
        return tablaEntradas.getScene().getWindow();
    }

    private static void columna(TableView<EntradaListaEspera> tabla, String titulo, double ancho,
            Function<EntradaListaEspera, String> valor) {
        TableColumn<EntradaListaEspera, String> c = new TableColumn<>(titulo);
        c.setPrefWidth(ancho);
        c.setCellValueFactory(fila -> new ReadOnlyStringWrapper(valor.apply(fila.getValue())));
        tabla.getColumns().add(c);
    }

    private static <T> void configurarComboOpcional(ComboBox<T> combo, String textoTodos,
            Function<T, String> textoItem) {
        StringConverter<T> conversor = new StringConverter<>() {
            @Override
            public String toString(T objeto) {
                return objeto == null ? textoTodos : textoItem.apply(objeto);
            }

            @Override
            public T fromString(String s) {
                return null;
            }
        };
        combo.setConverter(conversor);
        combo.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? "" : conversor.toString(item));
            }
        });
    }
}
