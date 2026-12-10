package es.uclm.esi.iso2.cliente.presentacion;

import es.uclm.esi.iso2.cliente.logica.FormatosOperaciones;
import es.uclm.esi.iso2.cliente.logica.GestorOperacionesCliente;
import es.uclm.esi.iso2.cliente.logica.ResultadoOperaciones;
import es.uclm.esi.iso2.comun.dominio.CampoOperacion;
import es.uclm.esi.iso2.comun.dominio.OperacionEnCurso;
import es.uclm.esi.iso2.comun.dominio.ResumenOperacion;
import es.uclm.esi.iso2.comun.dominio.TipoOperacion;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputControl;
import javafx.scene.layout.GridPane;
import javafx.util.StringConverter;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;

/**
 * Controlador de la pantalla de CU22 (frontera PantallaOperaciones). Solo muestra lo que devuelve
 * {@link GestorOperacionesCliente} y recoge lo que escribe el usuario; no contiene lógica (DEC-059
 * y DEC-060). El formulario se construye con los datos que define cada {@link TipoOperacion}, de
 * modo que un tipo nuevo no obliga a cambiar esta pantalla (DEC-112).
 */
public class PantallaOperaciones {

    private static final String BORDE_ERROR = "-fx-border-color: #c0392b; -fx-border-radius: 3;";

    private final GestorOperacionesCliente gestor;
    private final Map<String, TextInputControl> campos = new LinkedHashMap<>();
    /** Operación que se está editando; {@code null} si es una nueva. */
    private Long idActual;
    private boolean cargando;

    @FXML private TableView<ResumenOperacion> tablaOperaciones;
    @FXML private ComboBox<TipoOperacion> comboTipo;
    @FXML private GridPane rejillaDatos;
    @FXML private Label tituloFormulario;
    @FXML private Button botonNueva;
    @FXML private Button botonActualizar;
    @FXML private Button botonGuardar;
    @FXML private Button botonConfirmar;
    @FXML private Button botonDescartar;
    @FXML private Label mensaje;

    public PantallaOperaciones(GestorOperacionesCliente gestor) {
        this.gestor = gestor;
    }

    @FXML
    private void initialize() {
        columna("Tipo", 170, r -> FormatosOperaciones.tipo(r.tipo()));
        columna("Datos", 170, r -> FormatosOperaciones.descripcion(r.descripcion()));
        columna("Guardada", 120, r -> FormatosOperaciones.fechaHora(r.actualizada()));
        columna("Caduca", 120, r -> FormatosOperaciones.fechaHora(r.caduca()));
        tablaOperaciones.setPlaceholder(new Label("Cargando tus operaciones…"));
        tablaOperaciones.getSelectionModel().selectedItemProperty().addListener((o, antes, ahora) -> {
            if (ahora != null && !cargando) {
                recuperar(ahora.id());
            }
        });

        comboTipo.setItems(FXCollections.observableArrayList(TipoOperacion.values()));
        comboTipo.setConverter(new StringConverter<>() {
            @Override
            public String toString(TipoOperacion tipo) {
                return tipo == null ? "" : FormatosOperaciones.tipo(tipo);
            }

            @Override
            public TipoOperacion fromString(String texto) {
                return null;
            }
        });
        comboTipo.valueProperty().addListener((o, antes, ahora) -> {
            if (ahora != null && !cargando) {
                construirFormulario(ahora, Map.of());
            }
        });
        nueva();
        actualizar();
    }

    private void columna(String titulo, double ancho, Function<ResumenOperacion, String> valor) {
        TableColumn<ResumenOperacion, String> c = new TableColumn<>(titulo);
        c.setPrefWidth(ancho);
        c.setCellValueFactory(f -> new ReadOnlyStringWrapper(valor.apply(f.getValue())));
        tablaOperaciones.getColumns().add(c);
    }

    // ---- Lista (flujo 6.3) ----

    /** Botón «Actualizar» y carga inicial: muestra «Conectando…» y deja la barra limpia al terminar. */
    @FXML
    private void actualizar() {
        recargarLista(true);
    }

    /**
     * Vuelve a pedir la lista. Con {@code mostrarProgreso} a {@code false} (al terminar de guardar,
     * confirmar o descartar) no toca la barra de mensajes, para que no tape el resultado de la
     * operación que acaba de hacer el usuario.
     */
    private void recargarLista(boolean mostrarProgreso) {
        TareaOperaciones.ejecutar(() -> gestor.listar(null), ocupado -> ocupado(ocupado, mostrarProgreso),
                resultado -> {
                    if (resultado.exito()) {
                        cargando = true;
                        tablaOperaciones.setItems(FXCollections.observableArrayList(resultado.valor()));
                        tablaOperaciones.setPlaceholder(new Label(resultado.mensaje()));
                        seleccionarActual();
                        cargando = false;
                        if (mostrarProgreso) {
                            informar(resultado.valor().isEmpty() ? resultado.mensaje() : "");
                        }
                    } else {
                        tablaOperaciones.getItems().clear();
                        tablaOperaciones.setPlaceholder(new Label(""));
                        mostrarError(resultado);
                    }
                });
    }

    private void seleccionarActual() {
        tablaOperaciones.getSelectionModel().clearSelection();
        if (idActual != null) {
            tablaOperaciones.getItems().stream().filter(r -> r.id() == idActual).findFirst()
                    .ifPresent(r -> tablaOperaciones.getSelectionModel().select(r));
        }
    }

    private void recuperar(long id) {
        TareaOperaciones.ejecutar(() -> gestor.recuperar(id), this::ocupado, resultado -> {
            if (resultado.exito()) {
                mostrar(resultado.valor());
                informar("");
            } else {
                mostrarError(resultado);
                recargarLista(false);
            }
        });
    }

    // ---- Formulario (flujos 6.1 y 6.2) ----

    @FXML
    private void nueva() {
        idActual = null;
        cargando = true;
        tablaOperaciones.getSelectionModel().clearSelection();
        comboTipo.setDisable(false);
        comboTipo.setValue(TipoOperacion.ALTA_PACIENTE);
        cargando = false;
        tituloFormulario.setText("Nueva operación");
        construirFormulario(TipoOperacion.ALTA_PACIENTE, Map.of());
    }

    private void mostrar(OperacionEnCurso operacion) {
        idActual = operacion.id();
        cargando = true;
        comboTipo.setValue(operacion.tipo());
        comboTipo.setDisable(true);
        cargando = false;
        tituloFormulario.setText("Operación guardada · " + FormatosOperaciones.tipo(operacion.tipo()));
        construirFormulario(operacion.tipo(), operacion.datos());
    }

    private void construirFormulario(TipoOperacion tipo, Map<String, String> datos) {
        rejillaDatos.getChildren().clear();
        campos.clear();
        int fila = 0;
        for (CampoOperacion campo : tipo.campos()) {
            TextInputControl control;
            if (campo.multilinea()) {
                TextArea area = new TextArea();
                area.setPrefRowCount(6);
                area.setPrefWidth(380);
                control = area;
            } else {
                TextField texto = new TextField();
                texto.setPrefWidth(380);
                control = texto;
            }
            control.setText(datos.getOrDefault(campo.nombre(), ""));
            control.setPromptText(campo.ayuda());
            campos.put(campo.nombre(), control);
            Label etiqueta = new Label(campo.etiqueta());
            rejillaDatos.add(etiqueta, 0, fila);
            rejillaDatos.add(control, 1, fila);
            Label ayuda = new Label(campo.ayuda());
            ayuda.setWrapText(true);
            ayuda.setMaxWidth(380);
            ayuda.getStyleClass().add("nota");
            rejillaDatos.add(ayuda, 1, fila + 1);
            fila += 2;
        }
    }

    private Map<String, String> leerDatos() {
        Map<String, String> datos = new LinkedHashMap<>();
        campos.forEach((nombre, control) -> datos.put(nombre, control.getText()));
        return datos;
    }

    // ---- Guardar, confirmar, descartar ----

    @FXML
    private void guardar() {
        limpiarErrores();
        TipoOperacion tipo = comboTipo.getValue();
        Long id = idActual;
        Map<String, String> datos = leerDatos();
        TareaOperaciones.ejecutar(() -> gestor.guardar(id, tipo, datos), this::ocupado, resultado -> {
            if (resultado.exito()) {
                idActual = resultado.valor().id();
                mostrar(resultado.valor());
                informarCorrecto(resultado.mensaje());
                recargarLista(false);
            } else {
                mostrarError(resultado);
            }
        });
    }

    /** Guarda lo que hay en pantalla y lo confirma con la operación real (CU12 o CU13). */
    @FXML
    private void confirmar() {
        limpiarErrores();
        TipoOperacion tipo = comboTipo.getValue();
        Long id = idActual;
        Map<String, String> datos = leerDatos();
        AtomicReference<Long> guardada = new AtomicReference<>();
        TareaOperaciones.ejecutar(() -> {
            ResultadoOperaciones<OperacionEnCurso> paso = gestor.guardar(id, tipo, datos);
            if (!paso.exito()) {
                return paso;
            }
            guardada.set(paso.valor().id());
            return gestor.confirmar(paso.valor().id());
        }, this::ocupado, resultado -> {
            if (resultado.exito()) {
                informarCorrecto(resultado.mensaje());
                nueva();
            } else {
                // Si falla al confirmar, lo escrito queda guardado y se sigue editando esa misma operación.
                if (guardada.get() != null) {
                    idActual = guardada.get();
                    comboTipo.setDisable(true);
                    tituloFormulario.setText("Operación guardada · " + FormatosOperaciones.tipo(tipo));
                }
                mostrarError(resultado);
            }
            recargarLista(false);
        });
    }

    @FXML
    private void descartar() {
        if (idActual == null) {
            nueva();
            informar("");
            return;
        }
        Alert aviso = new Alert(Alert.AlertType.CONFIRMATION,
                "La operación guardada se descartará y no se podrá recuperar. ¿Quieres continuar?",
                ButtonType.YES, ButtonType.NO);
        aviso.initOwner(mensaje.getScene().getWindow());
        aviso.setHeaderText("Descartar operación");
        if (aviso.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) {
            return;
        }
        long id = idActual;
        TareaOperaciones.ejecutar(() -> gestor.descartar(id), this::ocupado, resultado -> {
            if (resultado.exito()) {
                nueva();
                informarCorrecto(resultado.mensaje());
            } else {
                mostrarError(resultado);
            }
            recargarLista(false);
        });
    }

    // ---- Mensajes ----

    private void ocupado(boolean ocupado) {
        ocupado(ocupado, true);
    }

    /** Bloquea los botones mientras se espera al servidor; el aviso «Conectando…» es opcional. */
    private void ocupado(boolean ocupado, boolean mostrarProgreso) {
        for (Button b : new Button[] {botonNueva, botonActualizar, botonGuardar, botonConfirmar, botonDescartar}) {
            b.setDisable(ocupado);
        }
        if (ocupado && mostrarProgreso) {
            informar("Conectando con el servidor…");
        }
    }

    private void mostrarError(ResultadoOperaciones<?> resultado) {
        mensaje.setText(resultado.mensaje());
        estilo("mensaje-error");
        resultado.campo().map(campos::get).ifPresent(c -> {
            c.setStyle(BORDE_ERROR);
            c.requestFocus();
        });
    }

    private void limpiarErrores() {
        campos.values().forEach(c -> c.setStyle(""));
    }

    private void informarCorrecto(String texto) {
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
}
