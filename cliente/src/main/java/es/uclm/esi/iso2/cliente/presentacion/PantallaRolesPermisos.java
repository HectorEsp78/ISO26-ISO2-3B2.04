package es.uclm.esi.iso2.cliente.presentacion;

import es.uclm.esi.iso2.cliente.logica.GestorRolesPermisosCliente;
import es.uclm.esi.iso2.cliente.logica.MensajesRolesPermisos;
import es.uclm.esi.iso2.cliente.logica.ResultadoRolesPermisos;
import es.uclm.esi.iso2.comun.dominio.FiltroUsuariosDTO;
import es.uclm.esi.iso2.comun.dominio.PermisoSistema;
import es.uclm.esi.iso2.comun.dominio.PermisosRolDTO;
import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.UsuarioSistema;
import es.uclm.esi.iso2.comun.dominio.ValidadorRolesPermisos;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.stage.Window;

/**
 * Controlador de la pantalla de CU18 (frontera PantallaRolesPermisos). Delega toda la lógica
 * en {@link GestorRolesPermisosCliente} (DEC-059 y DEC-060).
 */
public class PantallaRolesPermisos {

    private static final String ESTADO_TODOS = "Todos";
    private static final String ESTADO_ACTIVO = "ACTIVO";
    private static final String ESTADO_INACTIVO = "INACTIVO";

    private final GestorRolesPermisosCliente gestor;
    private final FormularioUsuarioRol formulario;

    private List<PermisoSistema> catalogoPermisos = List.of();
    private final ObservableList<FilaPermiso> filasPermisos = FXCollections.observableArrayList();

    // Pestaña 1: Usuarios y roles
    @FXML private TextField campoBuscar;
    @FXML private ComboBox<Rol> filtroRol;
    @FXML private ComboBox<String> filtroEstado;
    @FXML private Button botonBuscar;
    @FXML private Button botonLimpiar;
    @FXML private TableView<UsuarioSistema> tablaUsuarios;
    @FXML private Label etiquetaPermisosEfectivos;
    @FXML private Button botonNuevoUsuario;
    @FXML private Button botonModificarUsuario;
    @FXML private Button botonCambiarEstado;

    // Pestaña 2: Matriz de permisos por rol
    @FXML private ComboBox<Rol> selectorRolMatriz;
    @FXML private Button botonCargarMatriz;
    @FXML private TableView<FilaPermiso> tablaPermisos;
    @FXML private Button botonGuardarPermisos;
    @FXML private Button botonRestaurarPermisos;

    // Barra inferior
    @FXML private Label mensaje;

    public PantallaRolesPermisos(GestorRolesPermisosCliente gestor) {
        this.gestor = gestor;
        this.formulario = new FormularioUsuarioRol(gestor);
    }

    @FXML
    private void initialize() {
        configurarFiltrosUsuarios();
        configurarTablaUsuarios();
        configurarMatrizPermisos();
        cargarUsuarios(true);
        cargarCatalogoYMatriz();
    }

    private void configurarFiltrosUsuarios() {
        ObservableList<Rol> rolesConTodos = FXCollections.observableArrayList();
        rolesConTodos.add(null);
        rolesConTodos.addAll(Rol.values());
        filtroRol.setItems(rolesConTodos);
        filtroRol.setCellFactory(lista -> celdaRolFiltro());
        filtroRol.setButtonCell(celdaRolFiltro());
        filtroRol.setValue(null);

        filtroEstado.setItems(FXCollections.observableArrayList(ESTADO_TODOS, ESTADO_ACTIVO, ESTADO_INACTIVO));
        filtroEstado.setValue(ESTADO_TODOS);
    }

    private void configurarTablaUsuarios() {
        columnaUsuarios("ID Usuario", 130, UsuarioSistema::idUsuario);
        columnaUsuarios("Nombre completo", 220, UsuarioSistema::nombreCompleto);
        columnaUsuarios("Rol", 170, u -> MensajesRolesPermisos.rol(u.rol()));
        columnaUsuarios("Estado", 90, u -> MensajesRolesPermisos.estado(u.activo()));
        columnaUsuarios("Fecha de alta", 140, u -> MensajesRolesPermisos.fechaAlta(u.fechaAlta()));
        tablaUsuarios.setPlaceholder(new Label(MensajesRolesPermisos.SIN_USUARIOS));
        tablaUsuarios.getSelectionModel().selectedItemProperty()
                .addListener((obs, anterior, actual) -> actualizarSeleccionUsuario(actual));
        actualizarSeleccionUsuario(null);
    }

    private void columnaUsuarios(String titulo, double ancho, Function<UsuarioSistema, String> valor) {
        TableColumn<UsuarioSistema, String> c = new TableColumn<>(titulo);
        c.setPrefWidth(ancho);
        c.setCellValueFactory(f -> new ReadOnlyStringWrapper(valor.apply(f.getValue())));
        tablaUsuarios.getColumns().add(c);
    }

    private void configurarMatrizPermisos() {
        selectorRolMatriz.setItems(FXCollections.observableArrayList(Rol.values()));
        selectorRolMatriz.setCellFactory(lista -> celdaRol());
        selectorRolMatriz.setButtonCell(celdaRol());
        selectorRolMatriz.setValue(Rol.ADMINISTRADOR);
        selectorRolMatriz.setOnAction(e -> cargarMatrizRol(true));

        TableColumn<FilaPermiso, Boolean> colConcedido = new TableColumn<>("Concedido");
        colConcedido.setPrefWidth(95);
        colConcedido.setCellValueFactory(f -> f.getValue().concedido);
        colConcedido.setCellFactory(col -> new TableCell<>() {
            private final CheckBox check = new CheckBox();

            {
                setAlignment(Pos.CENTER);
                check.setOnAction(e -> {
                    FilaPermiso fila = getTableRow().getItem();
                    if (fila != null) {
                        fila.concedido.set(check.isSelected());
                    }
                });
            }

            @Override
            protected void updateItem(Boolean item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getTableRow() == null || getTableRow().getItem() == null) {
                    setGraphic(null);
                } else {
                    FilaPermiso fila = getTableRow().getItem();
                    check.setSelected(fila.concedido.get());
                    boolean protegido = selectorRolMatriz.getValue() == Rol.ADMINISTRADOR
                            && ValidadorRolesPermisos.PERMISO_PROTEGIDO_ADMIN.equals(fila.permiso.codigo());
                    check.setDisable(protegido);
                    setGraphic(check);
                }
            }
        });

        TableColumn<FilaPermiso, String> colCodigo = new TableColumn<>("Código de permiso");
        colCodigo.setPrefWidth(250);
        colCodigo.setCellValueFactory(f -> new ReadOnlyStringWrapper(f.getValue().permiso.codigo()));

        TableColumn<FilaPermiso, String> colModulo = new TableColumn<>("Módulo / CU");
        colModulo.setPrefWidth(100);
        colModulo.setCellValueFactory(f -> new ReadOnlyStringWrapper(f.getValue().permiso.moduloCU()));

        TableColumn<FilaPermiso, String> colDesc = new TableColumn<>("Descripción");
        colDesc.setPrefWidth(360);
        colDesc.setCellValueFactory(f -> new ReadOnlyStringWrapper(f.getValue().permiso.descripcion()));

        tablaPermisos.getColumns().addAll(colConcedido, colCodigo, colModulo, colDesc);
        tablaPermisos.setItems(filasPermisos);
        tablaPermisos.setPlaceholder(new Label("No hay permisos cargados."));
    }

    // ---- Acciones de pestaña 1: Usuarios y roles ----

    @FXML
    private void buscarUsuarios() {
        cargarUsuarios(true);
    }

    @FXML
    private void limpiarFiltros() {
        campoBuscar.clear();
        filtroRol.setValue(null);
        filtroEstado.setValue(ESTADO_TODOS);
        cargarUsuarios(true);
    }

    private void cargarUsuarios(boolean informar) {
        FiltroUsuariosDTO filtro = new FiltroUsuariosDTO(
                campoBuscar.getText(),
                filtroRol.getValue(),
                estadoSeleccionado());
        TareaRolesPermisos.ejecutar(() -> gestor.buscarUsuarios(filtro),
                enCurso -> ocupadoUsuarios(enCurso, "Consultando usuarios…"),
                resultado -> {
                    if (resultado.exito()) {
                        tablaUsuarios.setItems(FXCollections.observableArrayList(resultado.valor()));
                        actualizarSeleccionUsuario(tablaUsuarios.getSelectionModel().getSelectedItem());
                        if (informar) {
                            informar(resultado.mensaje());
                        }
                    } else {
                        mostrarError(resultado);
                    }
                });
    }

    @FXML
    private void nuevoUsuario() {
        formulario.mostrarAlta(ventanaActual()).ifPresent(resultado -> {
            if (resultado.exito()) {
                cargarUsuarios(false);
                confirmar(resultado.mensaje());
            } else {
                mostrarError(resultado);
            }
        });
    }

    @FXML
    private void modificarUsuario() {
        UsuarioSistema seleccionado = tablaUsuarios.getSelectionModel().getSelectedItem();
        if (seleccionado == null) {
            return;
        }
        formulario.mostrarModificacion(ventanaActual(), seleccionado).ifPresent(resultado -> {
            if (resultado.exito()) {
                cargarUsuarios(false);
                confirmar(resultado.mensaje());
            } else {
                mostrarError(resultado);
            }
        });
    }

    @FXML
    private void cambiarEstadoUsuario() {
        UsuarioSistema seleccionado = tablaUsuarios.getSelectionModel().getSelectedItem();
        if (seleccionado == null) {
            return;
        }
        boolean nuevoEstado = !seleccionado.activo();
        TareaRolesPermisos.ejecutar(() -> gestor.cambiarEstado(seleccionado.idUsuario(), nuevoEstado),
                enCurso -> ocupadoUsuarios(enCurso, "Actualizando estado del usuario…"),
                resultado -> {
                    if (resultado.exito()) {
                        cargarUsuarios(false);
                        confirmar(resultado.mensaje());
                    } else {
                        mostrarError(resultado);
                    }
                });
    }

    private void actualizarSeleccionUsuario(UsuarioSistema usuario) {
        boolean haySeleccion = usuario != null;
        botonModificarUsuario.setDisable(!haySeleccion);
        botonCambiarEstado.setDisable(!haySeleccion);
        if (!haySeleccion) {
            botonCambiarEstado.setText("Desactivar / Activar");
            etiquetaPermisosEfectivos.setText("Seleccione un usuario para ver sus permisos efectivos.");
            return;
        }
        botonCambiarEstado.setText(usuario.activo() ? "Desactivar" : "Activar");
        if (!usuario.activo()) {
            etiquetaPermisosEfectivos.setText("Permisos efectivos (" + usuario.idUsuario()
                    + " · INACTIVO): sin acceso al sistema.");
            return;
        }
        etiquetaPermisosEfectivos.setText("Consultando permisos efectivos de " + usuario.idUsuario() + "…");
        TareaRolesPermisos.ejecutar(() -> gestor.obtenerPermisosRol(usuario.rol()),
                enCurso -> { },
                resultado -> {
                    if (resultado.exito()) {
                        List<String> permisos = resultado.valor().permisosConcedidos();
                        String lista = permisos.isEmpty() ? "(ninguno)" : String.join(" · ", permisos);
                        etiquetaPermisosEfectivos.setText("Permisos efectivos (" + usuario.idUsuario() + " · "
                                + MensajesRolesPermisos.rol(usuario.rol()) + "): " + lista);
                    } else {
                        etiquetaPermisosEfectivos.setText("No se pudieron consultar los permisos efectivos.");
                    }
                });
    }

    // ---- Acciones de pestaña 2: Matriz de permisos por rol ----

    private void cargarCatalogoYMatriz() {
        TareaRolesPermisos.ejecutar(gestor::cargarCatalogoPermisos,
                enCurso -> ocupadoMatriz(enCurso, "Cargando catálogo de permisos…"),
                resultado -> {
                    if (resultado.exito()) {
                        catalogoPermisos = resultado.valor();
                        cargarMatrizRol(false);
                    } else {
                        mostrarError(resultado);
                    }
                });
    }

    @FXML
    private void recargarMatrizRol() {
        cargarMatrizRol(true);
    }

    private void cargarMatrizRol(boolean informar) {
        Rol rol = selectorRolMatriz.getValue();
        if (rol == null) {
            return;
        }
        TareaRolesPermisos.ejecutar(() -> gestor.obtenerPermisosRol(rol),
                enCurso -> ocupadoMatriz(enCurso, "Cargando permisos del rol…"),
                resultado -> {
                    if (resultado.exito()) {
                        pintarMatriz(resultado.valor());
                        if (informar) {
                            informar(resultado.mensaje());
                        }
                    } else {
                        mostrarError(resultado);
                    }
                });
    }

    @FXML
    private void guardarPermisosRol() {
        Rol rol = selectorRolMatriz.getValue();
        List<String> seleccionados = new ArrayList<>();
        for (FilaPermiso fila : filasPermisos) {
            if (fila.concedido.get()) {
                seleccionados.add(fila.permiso.codigo());
            }
        }
        TareaRolesPermisos.ejecutar(() -> gestor.guardarPermisosRol(rol, seleccionados),
                enCurso -> ocupadoMatriz(enCurso, "Guardando permisos del rol…"),
                resultado -> {
                    if (resultado.exito()) {
                        pintarMatriz(resultado.valor());
                        confirmar(resultado.mensaje());
                        actualizarSeleccionUsuario(tablaUsuarios.getSelectionModel().getSelectedItem());
                    } else {
                        mostrarError(resultado);
                    }
                });
    }

    private void pintarMatriz(PermisosRolDTO dto) {
        Set<String> concedidos = new HashSet<>(dto.permisosConcedidos());
        List<FilaPermiso> filas = new ArrayList<>(catalogoPermisos.size());
        for (PermisoSistema permiso : catalogoPermisos) {
            filas.add(new FilaPermiso(permiso, concedidos.contains(permiso.codigo())));
        }
        filasPermisos.setAll(filas);
    }

    // ---- Auxiliares ----

    private Boolean estadoSeleccionado() {
        String valor = filtroEstado.getValue();
        if (ESTADO_ACTIVO.equals(valor)) {
            return Boolean.TRUE;
        }
        if (ESTADO_INACTIVO.equals(valor)) {
            return Boolean.FALSE;
        }
        return null;
    }

    private Window ventanaActual() {
        return tablaUsuarios.getScene() == null ? null : tablaUsuarios.getScene().getWindow();
    }

    private void ocupadoUsuarios(boolean enCurso, String texto) {
        botonBuscar.setDisable(enCurso);
        botonLimpiar.setDisable(enCurso);
        botonNuevoUsuario.setDisable(enCurso);
        if (enCurso) {
            botonModificarUsuario.setDisable(true);
            botonCambiarEstado.setDisable(true);
            informar(texto);
        }
    }

    private void ocupadoMatriz(boolean enCurso, String texto) {
        selectorRolMatriz.setDisable(enCurso);
        botonCargarMatriz.setDisable(enCurso);
        botonGuardarPermisos.setDisable(enCurso);
        botonRestaurarPermisos.setDisable(enCurso);
        if (enCurso) {
            informar(texto);
        }
    }

    private void mostrarError(ResultadoRolesPermisos<?> resultado) {
        mensaje.setText(resultado.mensaje());
        estilo("mensaje-error");
    }

    private void informar(String texto) {
        mensaje.setText(texto);
        estilo("mensaje-info");
    }

    private void confirmar(String texto) {
        mensaje.setText(texto);
        estilo("mensaje-ok");
    }

    private void estilo(String clase) {
        mensaje.getStyleClass().removeAll("mensaje-ok", "mensaje-error", "mensaje-info");
        mensaje.getStyleClass().add(clase);
    }

    private static ListCell<Rol> celdaRolFiltro() {
        return new ListCell<>() {
            @Override
            protected void updateItem(Rol item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : (item == null ? "Todos los roles" : MensajesRolesPermisos.rol(item)));
            }
        };
    }

    private static ListCell<Rol> celdaRol() {
        return new ListCell<>() {
            @Override
            protected void updateItem(Rol item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : MensajesRolesPermisos.rol(item));
            }
        };
    }

    static final class FilaPermiso {
        final PermisoSistema permiso;
        final BooleanProperty concedido;

        FilaPermiso(PermisoSistema permiso, boolean concedido) {
            this.permiso = permiso;
            this.concedido = new SimpleBooleanProperty(concedido);
        }
    }
}
