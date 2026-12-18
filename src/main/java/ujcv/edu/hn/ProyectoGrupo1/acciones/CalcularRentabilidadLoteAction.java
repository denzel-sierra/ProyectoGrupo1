package ujcv.edu.hn.ProyectoGrupo1.acciones;

import java.time.LocalDate;
import java.util.Map;
import org.openxava.actions.ViewBaseAction;
import org.openxava.jpa.XPersistence;
import ujcv.edu.hn.ProyectoGrupo1.cuadrosmando.RentabilidadLote;
import ujcv.edu.hn.ProyectoGrupo1.modelo.Lote;

/**
 * HU-17 / Salida S-03:
 * Calcula la rentabilidad de un lote específico o de todos los lotes en un rango de fechas.
 */
public class CalcularRentabilidadLoteAction extends ViewBaseAction {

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
            addError("error_reporte", "No se pudo calcular la rentabilidad: " + e.getMessage());
            return;
        }

        getView().setValue("fechaInicio", reporte.getFechaInicio());
        getView().setValue("fechaFin", reporte.getFechaFin());
        getView().setValue("costoTotalLote", reporte.getCostoTotalLote());
        getView().setValue("ingresosGenerados", reporte.getIngresosGenerados());
        getView().setValue("margenNeto", reporte.getMargenNeto());
        getView().setValue("porcentajeRentabilidad", reporte.getPorcentajeRentabilidad());
        getView().setValue("piezasVendidas", reporte.getPiezasVendidas());
        getView().setValue("inventarioPendiente", reporte.getInventarioPendiente());
        getView().setValue("valorInventarioPendiente", reporte.getValorInventarioPendiente());
        getView().setValue("avisoParcial", reporte.getAvisoParcial());
        getView().setValue("detallePiezas", reporte.getDetallePiezas());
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
}