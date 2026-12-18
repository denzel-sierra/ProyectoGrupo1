package ujcv.edu.hn.ProyectoGrupo1.acciones;

import java.time.LocalDate;
import java.util.Map;
import org.openxava.actions.IForwardAction;
import org.openxava.actions.ViewBaseAction;
import org.openxava.jpa.XPersistence;
import org.openxava.util.jxls.JxlsConstants;
import org.openxava.util.jxls.JxlsSheet;
import org.openxava.util.jxls.JxlsStyle;
import org.openxava.util.jxls.JxlsWorkbook;
import ujcv.edu.hn.ProyectoGrupo1.cuadrosmando.DetalleRentabilidadPieza;
import ujcv.edu.hn.ProyectoGrupo1.cuadrosmando.RentabilidadLote;
import ujcv.edu.hn.ProyectoGrupo1.modelo.Lote;

/**
 * HU-17 / Salida S-03:
 * Exporta el reporte de Rentabilidad por Lote o Contenedor a Excel (.xls) usando JxlsWorkbook.
 */
public class ExportarRentabilidadExcelAction extends ViewBaseAction implements IForwardAction, JxlsConstants {

    @Override
    public void execute() throws Exception {
        RentabilidadLote reporte = new RentabilidadLote();

        Lote loteSeleccionado = obtenerLoteSeleccionado();
        LocalDate inicio = (LocalDate) getView().getValue("fechaInicio");
        LocalDate fin = (LocalDate) getView().getValue("fechaFin");

        reporte.setLote(loteSeleccionado);
        if (inicio != null) reporte.setFechaInicio(inicio);
        if (fin != null) reporte.setFechaFin(fin);
        try {
            reporte.calcular();
        } catch (Exception e) {
            addError("error_reporte", "No se pudo exportar la rentabilidad: " + e.getMessage());
            return;
        }

        JxlsWorkbook wb = new JxlsWorkbook("Rentabilidad_Por_Lote");
        JxlsSheet sheet = wb.addSheet("Rentabilidad Lote");

        JxlsStyle tituloStyle = wb.addStyle(TEXT).setBold().setFontSize(14);
        JxlsStyle headerStyle = wb.addStyle(TEXT).setBold();
        JxlsStyle monedaStyle = wb.addStyle(FLOAT).setFormat("L #,##0.00");
        JxlsStyle monedaBoldStyle = wb.addStyle(FLOAT).setFormat("L #,##0.00").setBold();

        sheet.setValue(1, 1, "ERP YONKER ACOSTA - RENTABILIDAD POR LOTE O CONTENEDOR (S-03)", tituloStyle);
        String filtroTexto = (loteSeleccionado != null)
                ? "Lote seleccionado: " + loteSeleccionado.getCodigo()
                : (reporte.getFechaInicio() == null && reporte.getFechaFin() == null)
                        ? "Todos los lotes"
                        : "Periodo de adquisicion: " + (reporte.getFechaInicio() != null ? reporte.getFechaInicio() : "inicio")
                                + " al " + (reporte.getFechaFin() != null ? reporte.getFechaFin() : "hoy");
        sheet.setValue(1, 2, filtroTexto);

        // Resumen de totales
        sheet.setValue(1, 4, "Indicador", headerStyle);
        sheet.setValue(2, 4, "Valor", headerStyle);

        sheet.setValue(1, 5, "Costo Total del Lote");
        sheet.setValue(2, 5, reporte.getCostoTotalLote().doubleValue(), monedaStyle);

        sheet.setValue(1, 6, "Ingresos Generados (Piezas Vendidas)");
        sheet.setValue(2, 6, reporte.getIngresosGenerados().doubleValue(), monedaStyle);

        sheet.setValue(1, 7, "Margen Neto");
        sheet.setValue(2, 7, reporte.getMargenNeto().doubleValue(), monedaBoldStyle);

        sheet.setValue(1, 8, "Rentabilidad (%)");
        sheet.setValue(2, 8, reporte.getPorcentajeRentabilidad());

        sheet.setValue(1, 9, "Piezas Vendidas");
        sheet.setValue(2, 9, reporte.getPiezasVendidas());

        sheet.setValue(1, 10, "Inventario Pendiente (Piezas)");
        sheet.setValue(2, 10, reporte.getInventarioPendiente());

        sheet.setValue(1, 11, "Valor Estimado del Inventario Pendiente");
        sheet.setValue(2, 11, reporte.getValorInventarioPendiente().doubleValue(), monedaStyle);

        // Detalle por pieza
        sheet.setValue(1, 13, "Lote", headerStyle);
        sheet.setValue(2, 13, "SKU", headerStyle);
        sheet.setValue(3, 13, "Descripcion", headerStyle);
        sheet.setValue(4, 13, "Estado", headerStyle);
        sheet.setValue(5, 13, "Costo Prorrateado (HNL)", headerStyle);
        sheet.setValue(6, 13, "Precio de Venta (HNL)", headerStyle);
        sheet.setValue(7, 13, "Margen (HNL)", headerStyle);

        int fila = 14;
        for (DetalleRentabilidadPieza p : reporte.getDetallePiezas()) {
            sheet.setValue(1, fila, p.getCodigoLote());
            sheet.setValue(2, fila, p.getSku());
            sheet.setValue(3, fila, p.getDescripcion());
            sheet.setValue(4, fila, p.getEstado());
            sheet.setValue(5, fila, p.getCostoProrrateado().doubleValue(), monedaStyle);
            sheet.setValue(6, fila, p.getPrecioVenta().doubleValue(), monedaStyle);
            sheet.setValue(7, fila, p.getMargen().doubleValue(), monedaStyle);
            fila++;
        }

        getRequest().getSession().setAttribute("report", wb);
    }

    private Lote obtenerLoteSeleccionado() {
        try {
            Object idObj = getView().getValue("lote.id");
            if (idObj == null) {
                Object loteObj = getView().getValue("lote");
                if (loteObj instanceof Lote) {
                    return (Lote) loteObj;
                }
                if (loteObj instanceof Map<?, ?> map) {
                    idObj = map.get("id");
                }
            }
            if (idObj instanceof Number n) {
                return XPersistence.getManager().find(Lote.class, n.intValue());
            }
            if (idObj instanceof String s && !s.isBlank()) {
                return XPersistence.getManager().find(Lote.class, Integer.valueOf(s.trim()));
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    @Override
    public String getForwardURI() {
        return "/xava/report.xls";
    }

    @Override
    public boolean inNewWindow() {
        return true;
    }
}