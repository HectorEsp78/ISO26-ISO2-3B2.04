package es.uclm.esi.iso2.cliente.presentacion;

import es.uclm.esi.iso2.cliente.logica.FormatosIntegracion;
import es.uclm.esi.iso2.cliente.logica.GestorIntegracionesCliente;
import es.uclm.esi.iso2.cliente.logica.ResultadoIntegracion;
import es.uclm.esi.iso2.comun.dominio.SistemaExterno;
import es.uclm.esi.iso2.comun.dominio.TipoSistemaExterno;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloIntegracion;

import java.util.List;
import java.util.function.Function;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

/**
 * Controlador de la pantalla de CU20 (frontera PantallaIntegraciones). Solo muestra lo que devuelve
 * {@link GestorIntegracionesCliente}; no contiene lógica (DEC-059 y DEC-060).
 */
public class PantallaIntegraciones {

    private final GestorIntegracionesCliente gestor;

    @FXML private TableView<SistemaExterno> tablaSistemas;
    @FXML private TextField campoNombre;
    @FXML private ComboBox<TipoSistemaExterno> listaTipo;
    @FXML private TextField campoDireccion;
    @FXML private Button botonNuevo;
    @FXML private Button botonGuardar;
    @FXML private Button botonEstado;
    @FXML private Button botonProbar;
    @FXML private Label etiquetaSistema;
    @FXML private Label mensaje;

    private boolean ocupado;

    public PantallaIntegraciones(GestorIntegracionesCliente gestor) {
        this.gestor = gestor;
    }

    @FXML
    private void initialize() {
        columna("Nombre", 210, SistemaExterno::nombre);
        columna("Tipo", 210, s -> FormatosIntegracion.tipo(s.tipo()));
        columna("Dirección", 250, SistemaExterno::direccion);
        columna("Estado", 70, FormatosIntegracion::estado);
        columna("Conexión", 80, s -> FormatosIntegracion.conexion(s.estadoConexion()));
        columna("Última prueba", 120, s -> FormatosIntegracion.ultimaPrueba(s.ultimaPrueba()));
        tablaSistemas.setPlaceholder(new Label("No hay sistemas externos."));
        tablaSistemas.getSelectionModel().selectedItemProperty().addListener((o, antes, ahora) -> mostrar(ahora));

        listaTipo.setItems(FXCollections.observableArrayList(TipoSistemaExterno.values()));
        listaTipo.setCellFactory(l -> new CeldaTipo());
        listaTipo.setButtonCell(new CeldaTipo());
        listaTipo.getButtonCell().setText("Elige un tipo");
        listaTipo.valueProperty().addListener((o, antes, ahora) ->
                campoDireccion.setPromptText(FormatosIntegracion.ejemploDireccion(ahora)));

        mostrar(null);
        cargar();
    }

    private void columna(String titulo, double ancho, Function<SistemaExterno, String> valor) {
        TableColumn<SistemaExterno, String> c = new TableColumn<>(titulo);
        c.setPrefWidth(ancho);
        c.setCellValueFactory(f -> new ReadOnlyStringWrapper(valor.apply(f.getValue())));
        tablaSistemas.getColumns().add(c);
    }

    @FXML
    private void cargar() {
        recargar(null, true);
    }

    /**
     * Recarga la tabla y deja seleccionado el sistema {@code seleccionar}, si lo hay. {@code informar}
     * dice si se escribe el recuento en la barra (no se hace después de una operación para no tapar su
     * confirmación).
     */
    private void recargar(Integer seleccionar, boolean informar) {
        TareaIntegracion.ejecutar(gestor::sistemas, this::ocupado, resultado -> {
            limpiarMarcas();
            if (resultado.exito()) {
                List<SistemaExterno> sistemas = resultado.valor();
                tablaSistemas.setItems(FXCollections.observableArrayList(sistemas));
                sistemas.stream().filter(s -> seleccionar != null && s.id() == seleccionar).findFirst()
                        .ifPresentOrElse(s -> tablaSistemas.getSelectionModel().select(s), () -> mostrar(null));
                if (informar) {
                    informar(resultado.mensaje().isEmpty() ? sistemas.size() + " sistemas externos." : resultado.mensaje());
                }
            } else {
                mostrarError(resultado);
            }
        });
    }

    @FXML
    private void nuevo() {
        tablaSistemas.getSelectionModel().clearSelection();
        mostrar(null);
        campoNombre.requestFocus();
    }

    @FXML
    private void guardar() {
        SistemaExterno seleccionado = tablaSistemas.getSelectionModel().getSelectedItem();
        String nombre = campoNombre.getText();
        TipoSistemaExterno tipo = listaTipo.getValue();
        String direccion = campoDireccion.getText();
        TareaIntegracion.ejecutar(() -> seleccionado == null
                ? gestor.crear(nombre, tipo, direccion)
                : gestor.modificar(seleccionado, nombre, tipo, direccion), this::ocupado, resultado -> {
                    limpiarMarcas();
                    if (resultado.exito()) {
                        // Tras dar de alta queda seleccionado el sistema nuevo, listo para probarlo.
                        recargar(resultado.valor().id(), false);
                        confirmar(resultado.mensaje());
                    } else {
                        mostrarError(resultado);
                    }
                });
    }

    @FXML
    private void cambiarEstado() {
        SistemaExterno seleccionado = tablaSistemas.getSelectionModel().getSelectedItem();
        boolean activar = seleccionado != null && !seleccionado.activo();
        TareaIntegracion.ejecutar(() -> gestor.cambiarEstado(seleccionado, activar), this::ocupado, resultado -> {
            limpiarMarcas();
            if (resultado.exito()) {
                recargar(resultado.valor().id(), false);
                confirmar(resultado.mensaje());
            } else {
                mostrarError(resultado);
            }
        });
    }

    @FXML
    private void probar() {
        SistemaExterno seleccionado = tablaSistemas.getSelectionModel().getSelectedItem();
        TareaIntegracion.ejecutar(() -> gestor.probarConexion(seleccionado), this::ocupado, resultado -> {
            limpiarMarcas();
            if (resultado.exito()) {
                recargar(resultado.valor().sistema().id(), false);
                if (resultado.valor().correcta()) {
                    confirmar(resultado.mensaje());
                } else {
                    avisar(resultado.mensaje());
                }
            } else {
                mostrarError(resultado);
            }
        });
    }

    private void mostrar(SistemaExterno sistema) {
        if (sistema == null) {
            campoNombre.clear();
            listaTipo.setValue(null);
            campoDireccion.clear();
            etiquetaSistema.setText("Nuevo sistema externo");
            botonGuardar.setText("Dar de alta");
            botonEstado.setText("Desactivar");
        } else {
            campoNombre.setText(sistema.nombre());
            listaTipo.setValue(sistema.tipo());
            campoDireccion.setText(sistema.direccion());
            etiquetaSistema.setText("Modificar el sistema seleccionado (" + FormatosIntegracion.estado(sistema) + ")");
            botonGuardar.setText("Guardar cambios");
            botonEstado.setText(FormatosIntegracion.accionEstado(sistema));
        }
        botonEstado.setDisable(sistema == null || ocupado);
        botonProbar.setDisable(sistema == null || !sistema.activo() || ocupado);
    }

    // ---- Mensajes ----

    private void ocupado(boolean enCurso) {
        ocupado = enCurso;
        SistemaExterno seleccionado = tablaSistemas.getSelectionModel().getSelectedItem();
        botonNuevo.setDisable(enCurso);
        botonGuardar.setDisable(enCurso);
        botonEstado.setDisable(enCurso || seleccionado == null);
        botonProbar.setDisable(enCurso || seleccionado == null || !seleccionado.activo());
        if (enCurso) {
            informar("Conectando con el servidor…");
        }
    }

    private void mostrarError(ResultadoIntegracion<?> resultado) {
        mensaje.setText(resultado.mensaje());
        estilo("mensaje-error");
        resultado.campo().ifPresent(this::marcar);
    }

    private void marcar(String campo) {
        Control afectado = switch (campo) {
            case ProtocoloIntegracion.CAMPO_ID -> tablaSistemas;
            case ProtocoloIntegracion.CAMPO_NOMBRE -> campoNombre;
            case ProtocoloIntegracion.CAMPO_TIPO -> listaTipo;
            case ProtocoloIntegracion.CAMPO_DIRECCION -> campoDireccion;
            default -> null;
        };
        if (afectado != null) {
            afectado.getStyleClass().add("campo-error");
            afectado.requestFocus();
        }
    }

    private void limpiarMarcas() {
        for (Control c : List.of(tablaSistemas, campoNombre, listaTipo, campoDireccion)) {
            c.getStyleClass().remove("campo-error");
        }
    }

    private void informar(String texto) {
        mensaje.setText(texto);
        estilo("mensaje-info");
    }

    private void confirmar(String texto) {
        mensaje.setText(texto);
        estilo("mensaje-ok");
    }

    /** Resultado que no es un error de la operación pero que el administrador debe ver (conexión fallida). */
    private void avisar(String texto) {
        mensaje.setText(texto);
        estilo("mensaje-error");
    }

    private void estilo(String clase) {
        mensaje.getStyleClass().removeAll("mensaje-ok", "mensaje-error", "mensaje-info");
        mensaje.getStyleClass().add(clase);
    }

    /** Celda de la lista de tipos: muestra «Historia clínica electrónica (HL7 FHIR)». */
    private static final class CeldaTipo extends ListCell<TipoSistemaExterno> {
        @Override
        protected void updateItem(TipoSistemaExterno tipo, boolean vacia) {
            super.updateItem(tipo, vacia);
            setText(vacia || tipo == null ? "Elige un tipo" : FormatosIntegracion.tipo(tipo));
        }
    }
}
