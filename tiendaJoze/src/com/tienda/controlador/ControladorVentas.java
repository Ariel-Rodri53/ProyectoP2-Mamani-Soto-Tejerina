package com.tienda.controlador;

import com.tienda.modelo.Venta;
import com.tienda.modelo.DetalleVenta;
import com.tienda.modelo.ModeloVenta;
import com.tienda.modelo.Cliente;
import com.tienda.modelo.Producto;
import com.tienda.modelo.MetodoPago;
import javafx.beans.binding.Bindings;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.ListView;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableView;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.Scene;
import javafx.stage.Popup;
import javafx.animation.PauseTransition;
import javafx.util.Duration;
import java.sql.SQLException;
import javafx.geometry.Point2D;
import javafx.scene.control.TextArea;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class ControladorVentas {
    @FXML private TextField campoCliente;
    @FXML private TextField campoProducto;
    @FXML private TextField campoCantidad;
    @FXML private TextField campoDescuento;
    @FXML private ComboBox<MetodoPago> comboMetodoPago;
    @FXML private TableView<DetalleVenta> tablaDetalles;
    @FXML private TableColumn<DetalleVenta, String> columnaCodigoProducto;
    @FXML private TableColumn<DetalleVenta, String> columnaDescripcionProducto;
    @FXML private TableColumn<DetalleVenta, Integer> columnaCantidad;
    @FXML private TableColumn<DetalleVenta, Double> columnaPrecioUnitario;
    @FXML private TableColumn<DetalleVenta, Double> columnaDescuento;
    @FXML private TableColumn<DetalleVenta, Double> columnaSubtotal;
    @FXML private TableColumn<DetalleVenta, String> columnaTipoPrecio;
    @FXML private TableColumn<DetalleVenta, Double> columnaDescuentoProm;
    @FXML private Button botonAgregarProducto;
    @FXML private Button botonQuitarProducto;
    @FXML private Button botonNuevo;
    @FXML private Button botonCobrar;
    @FXML private Button botonLimpiar;
    @FXML private Label labelTotalVenta;

    private ModeloVenta modeloVenta;
    private Venta ventaSeleccionada;
    private ObservableList<DetalleVenta> detalles;
    private ObservableList<MetodoPago> metodosPago;
    private boolean esNuevaVenta;
    private double descuentoGlobal = 0.0;
    private Cliente clienteSeleccionado;
    private final ObjectProperty<Producto> productoSeleccionadoProperty = new SimpleObjectProperty<>();
    private PauseTransition pauseCliente = new PauseTransition(Duration.millis(300));
    private PauseTransition pauseProducto = new PauseTransition(Duration.millis(300));
    private Popup popupCliente;
    private Popup popupProducto;

    @FXML
    private void initialize() {
        modeloVenta = new ModeloVenta();
        detalles = FXCollections.observableArrayList();
        metodosPago = FXCollections.observableArrayList();
        configurarColumnas();
        cargarMetodosPago();
        tablaDetalles.setItems(detalles);
        comboMetodoPago.setItems(metodosPago);
        esNuevaVenta = true;
        popupCliente = new Popup();
        popupProducto = new Popup();

        // Configurar búsqueda en tiempo real para clientes
        pauseCliente.setOnFinished(event -> buscarClientes());
        campoCliente.textProperty().addListener((obs, oldValue, newValue) -> {
            pauseCliente.playFromStart();
        });
        campoCliente.focusedProperty().addListener((obs, oldValue, newValue) -> {
            if (!newValue) {
                popupCliente.hide();
            }
        });

        // Configurar búsqueda en tiempo real para productos
        pauseProducto.setOnFinished(event -> buscarProductos());
        campoProducto.textProperty().addListener((obs, oldValue, newValue) -> {
            pauseProducto.playFromStart();
        });
        campoProducto.focusedProperty().addListener((obs, oldValue, newValue) -> {
            if (!newValue) {
                popupProducto.hide();
            }
        });

        labelTotalVenta.textProperty().bind(Bindings.createStringBinding(() -> 
            String.format("Total Venta: $%.2f", calcularTotalConDescuento()),
            detalles));

        deshabilitarFormulario();
        botonNuevo.setDisable(false);

        campoCantidad.textProperty().addListener((obs, oldValue, newValue) -> {
            validarCantidad();
        });

        campoDescuento.textProperty().addListener((obs, oldValue, newValue) -> {
            validarDescuento();
            try {
                descuentoGlobal = Double.parseDouble(newValue.isEmpty() ? "0" : newValue);
            } catch (NumberFormatException e) {
                descuentoGlobal = 0.0;
            }
        });
    }

    private double calcularTotalConDescuento() {
        double totalSinDesc = detalles.stream().mapToDouble(DetalleVenta::getSubtotal).sum();
        return totalSinDesc * (1 - descuentoGlobal / 100);
    }

    private void configurarColumnas() {
        columnaCodigoProducto.setCellValueFactory(new PropertyValueFactory<>("codigoProducto"));
        columnaDescripcionProducto.setCellValueFactory(new PropertyValueFactory<>("descripcionProducto"));
        columnaCantidad.setCellValueFactory(new PropertyValueFactory<>("cantidad"));
        columnaPrecioUnitario.setCellValueFactory(new PropertyValueFactory<>("precioUnitario"));
        columnaDescuento.setCellValueFactory(new PropertyValueFactory<>("descuento"));
        columnaSubtotal.setCellValueFactory(new PropertyValueFactory<>("subtotal"));
        columnaTipoPrecio.setCellValueFactory(new PropertyValueFactory<>("tipoPrecio"));
        columnaDescuentoProm.setCellValueFactory(new PropertyValueFactory<>("descuentoProm"));
    }

    private void cargarMetodosPago() {
        try {
            metodosPago.setAll(modeloVenta.obtenerMetodosPagoActivos());
        } catch (SQLException e) {
            mostrarError("Error al cargar métodos de pago: " + e.getMessage());
        }
    }

    private void buscarClientes() {
        String textoBusqueda = campoCliente.getText().trim();
        popupCliente.hide();
        if (textoBusqueda.isEmpty()) {
            return;
        }
        try {
            ObservableList<Cliente> resultados = FXCollections.observableArrayList(modeloVenta.buscarClientesPorNombre(textoBusqueda));
            if (resultados.isEmpty()) {
                return;
            }
            ListView<Cliente> listView = new ListView<>(resultados);
            listView.setPrefWidth(campoCliente.getWidth());
            listView.setPrefHeight(Math.min(200, resultados.size() * 24 + 2));
            listView.setOnMouseClicked(event -> {
                clienteSeleccionado = listView.getSelectionModel().getSelectedItem();
                if (clienteSeleccionado != null) {
                    campoCliente.setText(clienteSeleccionado.getNombre());
                    popupCliente.hide();
                }
            });
            popupCliente.getContent().clear();
            popupCliente.getContent().add(listView);
            Point2D point = campoCliente.localToScreen(0, campoCliente.getHeight());
            popupCliente.show(campoCliente, point.getX(), point.getY());
        } catch (SQLException e) {
            mostrarError("Error al buscar clientes: " + e.getMessage());
        }
    }

    private void buscarProductos() {
        String textoBusqueda = campoProducto.getText().trim();
        popupProducto.hide();
        if (textoBusqueda.isEmpty()) {
            return;
        }
        try {
            ObservableList<Producto> resultados = FXCollections.observableArrayList(modeloVenta.buscarProductosPorCodigoODescripcion(textoBusqueda));
            System.out.println("Productos encontrados: " + resultados.size());
            if (resultados.isEmpty()) {
                return;
            }
            ListView<Producto> listView = new ListView<>(resultados);
            listView.setPrefWidth(campoProducto.getWidth());
            listView.setPrefHeight(Math.min(200, resultados.size() * 24 + 2));
            listView.setCellFactory(lv -> new javafx.scene.control.ListCell<Producto>() {
                @Override
                protected void updateItem(Producto item, boolean empty) {
                    super.updateItem(item, empty);
                    setText(empty ? null : item.getCodigo() + " - " + item.getDescripcion());
                }
            });
            listView.setOnMouseClicked(event -> {
                Producto selected = listView.getSelectionModel().getSelectedItem();
                if (selected != null) {
                    productoSeleccionadoProperty.set(selected);
                    System.out.println("Producto seleccionado: " + selected.getCodigo() + ", Stock: " + selected.getStock());
                    campoProducto.setText(selected.getCodigo() + " - " + selected.getDescripcion());
                    campoCantidad.setText("1");
                    popupProducto.hide();
                }
            });
            popupProducto.getContent().clear();
            popupProducto.getContent().add(listView);
            Point2D point = campoProducto.localToScreen(0, campoProducto.getHeight());
            popupProducto.show(campoProducto, point.getX(), point.getY());
        } catch (SQLException e) {
            mostrarError("Error al buscar productos: " + e.getMessage());
        }
    }

    @FXML
    private void nuevoVenta() {
        esNuevaVenta = true;
        habilitarFormulario();
        limpiarFormulario();
        botonNuevo.setDisable(false);
    }

    @FXML
    private void cobrarVenta() {
        try {
            if (clienteSeleccionado == null) {
                mostrarError("Seleccione un cliente.");
                return;
            }
            if (comboMetodoPago.getValue() == null) {
                mostrarError("Seleccione un método de pago.");
                return;
            }
            if (detalles.isEmpty()) {
                mostrarError("No hay productos agregados a la venta. Agregue al menos un producto.");
                return;
            }

            Venta venta = esNuevaVenta ? new Venta() : ventaSeleccionada;
            venta.setIdCliente(clienteSeleccionado.getId());
            venta.setIdMetodoPago(comboMetodoPago.getValue().getId());
            double totalSinDesc = detalles.stream().mapToDouble(DetalleVenta::getSubtotal).sum();
            venta.setTotalVenta(totalSinDesc * (1 - descuentoGlobal / 100));

            for (DetalleVenta det : detalles) {
                det.setDescuento(descuentoGlobal);
                det.setSubtotal(det.getCantidad() * det.getPrecioUnitario() * (1 - descuentoGlobal / 100));
            }

            if (esNuevaVenta) {
                modeloVenta.agregarVenta(venta, detalles);
                mostrarInfo("Venta cobrada exitosamente.");
            } else {
                modeloVenta.actualizarVenta(venta, detalles);
                mostrarInfo("Venta actualizada exitosamente.");
            }

            // Generar y mostrar el ticket
            mostrarTicket(venta, detalles, comboMetodoPago.getValue().getNombre());

            limpiarFormulario();
            deshabilitarFormulario();
            ventaSeleccionada = null;
            esNuevaVenta = true;
            botonNuevo.setDisable(false);
        } catch (SQLException e) {
            mostrarError("Error al " + (esNuevaVenta ? "cobrar" : "actualizar") + " la venta: " + e.getMessage());
        }
    }

    @FXML
    private void limpiar() {
        limpiarFormulario();
        deshabilitarFormulario();
        ventaSeleccionada = null;
        esNuevaVenta = true;
        botonNuevo.setDisable(false);
        popupCliente.hide();
        popupProducto.hide();
    }

    @FXML
    private void agregarProducto() {
        Producto producto = productoSeleccionadoProperty.get();
        System.out.println("Intentando agregar producto: " + (producto != null ? producto.getCodigo() : "null") + ", Cantidad: " + campoCantidad.getText());
        if (producto == null || campoCantidad.getText().trim().isEmpty()) {
            mostrarError("Seleccione un producto y especifique una cantidad.");
            return;
        }
        try {
            int cantidad = Integer.parseInt(campoCantidad.getText().trim());
            System.out.println("Cantidad parseada: " + cantidad + ", Stock disponible: " + producto.getStock());
            if (cantidad <= 0) {
                mostrarError("La cantidad debe ser mayor que 0.");
                return;
            }
            if (cantidad > producto.getStock()) {
                mostrarError("La cantidad excede el stock disponible (" + producto.getStock() + ").");
                return;
            }
            double precioUnitario = "Promocion".equals(producto.getTipoPrecioProducto()) ?
                                   producto.getPrecio() * (1 - producto.getDescuentoProducto() / 100) :
                                   producto.getPrecio();
            double subtot = cantidad * precioUnitario;
            DetalleVenta detalle = new DetalleVenta();
            detalle.setIdProducto(producto.getId());
            detalle.setCodigoProducto(producto.getCodigo());
            detalle.setDescripcionProducto(producto.getDescripcion());
            detalle.setCantidad(cantidad);
            detalle.setPrecioUnitario(precioUnitario);
            detalle.setDescuento(0.0);
            detalle.setSubtotal(subtot);
            detalle.setTipoPrecio(producto.getTipoPrecioProducto());
            detalle.setDescuentoProm(producto.getDescuentoProducto());
            detalles.add(detalle);
            System.out.println("Producto agregado: " + detalle.getCodigoProducto() + ", Cantidad: " + detalle.getCantidad());
            productoSeleccionadoProperty.set(null);
            campoProducto.clear();
            campoCantidad.clear();
            popupProducto.hide();
        } catch (NumberFormatException e) {
            mostrarError("La cantidad debe ser un número válido.");
            System.out.println("Error al parsear cantidad: " + e.getMessage());
        } catch (Exception e) {
            mostrarError("Error al agregar el producto: " + e.getMessage());
            System.out.println("Error inesperado en agregarProducto: " + e.getMessage());
        }
    }

    @FXML
    private void quitarProducto() {
        DetalleVenta detalleSeleccionado = tablaDetalles.getSelectionModel().getSelectedItem();
        if (detalleSeleccionado == null) {
            mostrarError("Seleccione un producto de la tabla de detalles.");
            return;
        }
        detalles.remove(detalleSeleccionado);
        System.out.println("Producto quitado: " + detalleSeleccionado.getCodigoProducto());
    }

    private void mostrarTicket(Venta venta, ObservableList<DetalleVenta> detalles, String metodoPago) {
        // Generar contenido del ticket en LaTeX
        StringBuilder latexContent = new StringBuilder();
        latexContent.append("\\documentclass[a5paper]{article}\n");
        latexContent.append("\\usepackage{geometry}\n");
        latexContent.append("\\geometry{a5paper, margin=1cm}\n");
        latexContent.append("\\usepackage{booktabs}\n");
        latexContent.append("\\usepackage[utf8]{inputenc}\n");
        latexContent.append("\\usepackage{amsmath}\n");
        latexContent.append("\\begin{document}\n");
        latexContent.append("\\centering\n");
        latexContent.append("\\textbf{Ticket de Venta}\\\\ \n");
        latexContent.append("Fecha: ").append(LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"))).append("\\\\ \n");
        latexContent.append("Cliente: ").append(clienteSeleccionado.getNombre()).append("\\\\ \n");
        latexContent.append("Método de Pago: ").append(metodoPago).append("\\\\ \n");
        latexContent.append("\\vspace{0.5cm}\n");
        latexContent.append("\\begin{tabular}{l r r r}\n");
        latexContent.append("\\toprule\n");
        latexContent.append("Producto & Cantidad & Precio Unit. & Subtotal\\\\ \n");
        latexContent.append("\\midrule\n");
        for (DetalleVenta det : detalles) {
            latexContent.append(det.getDescripcionProducto()).append(" & ")
                        .append(det.getCantidad()).append(" & $")
                        .append(String.format("%.2f", det.getPrecioUnitario())).append(" & $")
                        .append(String.format("%.2f", det.getSubtotal())).append("\\\\ \n");
        }
        latexContent.append("\\midrule\n");
        latexContent.append("Descuento Global: & & ").append(String.format("%.2f%%", descuentoGlobal)).append(" & \\\\\n");
        latexContent.append("\\textbf{Total:} & & & \\textbf{$").append(String.format("%.2f", venta.getTotalVenta())).append("}\\\\ \n");
        latexContent.append("\\bottomrule\n");
        latexContent.append("\\end{tabular}\n");
        latexContent.append("\\vspace{0.5cm}\n");
        latexContent.append("\\textbf{Gracias por su compra!}\n");
        latexContent.append("\\end{document}\n");

        // Mostrar el ticket en una ventana
        Stage ticketStage = new Stage();
        ticketStage.setTitle("Ticket de Venta");
        TextArea textArea = new TextArea(latexContent.toString());
        textArea.setEditable(false);
        textArea.setWrapText(true);
        Button printButton = new Button("Imprimir");
        printButton.setOnAction(e -> {
            // Aquí se implementaría la lógica de impresión, por ejemplo, guardar el LaTeX como PDF y abrirlo
            mostrarInfo("Imprimiendo ticket... (Funcionalidad de impresión no implementada en este entorno)");
        });
        VBox vbox = new VBox(10, textArea, printButton);
        Scene scene = new Scene(vbox, 400, 500);
        ticketStage.setScene(scene);
        ticketStage.show();
    }

    private void limpiarFormulario() {
        campoCliente.clear();
        clienteSeleccionado = null;
        campoProducto.clear();
        productoSeleccionadoProperty.set(null);
        campoCantidad.clear();
        campoDescuento.setText("0.00");
        comboMetodoPago.getSelectionModel().clearSelection();
        detalles.clear();
        descuentoGlobal = 0.0;
        popupCliente.hide();
        popupProducto.hide();
    }

    private void validarCantidad() {
        String cantidadText = campoCantidad.getText().trim();
        if (cantidadText.isEmpty()) return;
        try {
            int cantidad = Integer.parseInt(cantidadText);
            Producto producto = productoSeleccionadoProperty.get();
            if (producto != null && cantidad > producto.getStock()) {
                // Resaltar error si es necesario
            }
        } catch (NumberFormatException e) {
            // Resaltar error
        }
    }

    private void validarDescuento() {
        String descuentoText = campoDescuento.getText().trim();
        if (descuentoText.isEmpty()) return;
        try {
            double descuento = Double.parseDouble(descuentoText);
            if (descuento < 0 || descuento > 100) {
                // Resaltar error
            }
        } catch (NumberFormatException e) {
            // Resaltar error
        }
    }

    private void mostrarError(String mensaje) {
        Alert alert = new Alert(AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }

    private void mostrarInfo(String mensaje) {
        Alert alert = new Alert(AlertType.INFORMATION);
        alert.setTitle("Éxito");
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }

    private void deshabilitarFormulario() {
        campoCliente.setDisable(true);
        campoProducto.setDisable(true);
        campoCantidad.setDisable(true);
        campoDescuento.setDisable(true);
        comboMetodoPago.setDisable(true);
        botonAgregarProducto.setDisable(true);
        botonQuitarProducto.setDisable(true);
        tablaDetalles.setDisable(true);
        botonCobrar.setDisable(true);
        popupCliente.hide();
        popupProducto.hide();
    }

    private void habilitarFormulario() {
        campoCliente.setDisable(false);
        campoProducto.setDisable(false);
        campoCantidad.setDisable(false);
        campoDescuento.setDisable(false);
        comboMetodoPago.setDisable(false);
        botonAgregarProducto.setDisable(false);
        botonQuitarProducto.setDisable(false);
        tablaDetalles.setDisable(false);
        botonCobrar.setDisable(false);
    }
}