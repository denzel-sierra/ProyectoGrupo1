package ujcv.edu.hn.ProyectoGrupo1.acciones;

import java.time.LocalDate;
import org.openxava.actions.ViewBaseAction;
import ujcv.edu.hn.ProyectoGrupo1.cuadrosmando.CuadroMando;

public class CalcularDashboardAction extends ViewBaseAction {

    @Override
    public void execute() throws Exception {
        CuadroMando cm = new CuadroMando();
        LocalDate inicio = (LocalDate) getView().getValue("fechaInicio");
        LocalDate fin = (LocalDate) getView().getValue("fechaFin");

        if (inicio != null) cm.setFechaInicio(inicio);
        if (fin != null) cm.setFechaFin(fin);

        cm.calcular();

        getView().setValue("fechaInicio", cm.getFechaInicio());
        getView().setValue("fechaFin", cm.getFechaFin());
        getView().setValue("ingresosTotales", cm.getIngresosTotales());
        getView().setValue("egresosTotales", cm.getEgresosTotales());
        getView().setValue("balanceNeto", cm.getBalanceNeto());
        getView().setValue("totalFacturasEmitidas", cm.getTotalFacturasEmitidas());
        getView().setValue("evolucionMensual", cm.getEvolucionMensual());
    }
}