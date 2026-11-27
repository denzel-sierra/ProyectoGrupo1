package ujcv.edu.hn.ProyectoGrupo1.acciones;

import java.time.LocalDate;
import org.openxava.actions.IForwardAction;
import org.openxava.actions.ViewBaseAction;
import org.openxava.util.jxls.JxlsConstants;
import org.openxava.util.jxls.JxlsSheet;
import org.openxava.util.jxls.JxlsStyle;
import org.openxava.util.jxls.JxlsWorkbook;
import ujcv.edu.hn.ProyectoGrupo1.cuadrosmando.CuadroMando;
import ujcv.edu.hn.ProyectoGrupo1.cuadrosmando.ResumenFinancieroMes;

public class ExportarDashboardExcelAction extends ViewBaseAction implements IForwardAction, JxlsConstants {

    @Override
    public void execute() throws Exception {
        CuadroMando cm = new CuadroMando();
        LocalDate inicio = (LocalDate) getView().getValue("fechaInicio");
        LocalDate fin = (LocalDate) getView().getValue("fechaFin");

        if (inicio != null) cm.setFechaInicio(inicio);
        if (fin != null) cm.setFechaFin(fin);
        cm.calcular();

        JxlsWorkbook wb = new JxlsWorkbook("Reporte_Financiero");
        JxlsSheet sheet = wb.addSheet("Balance Financiero");

        JxlsStyle tituloStyle = wb.addStyle(TEXT).setBold().setFontSize(14);
        JxlsStyle headerStyle = wb.addStyle(TEXT).setBold();
        JxlsStyle monedaStyle = wb.addStyle(FLOAT).setFormat("L #,##0.00");
        JxlsStyle monedaBoldStyle = wb.addStyle(FLOAT).setFormat("L #,##0.00").setBold();

        sheet.setValue(1, 1, "ERP YONKER ACOSTA - REPORTE FINANCIERO", tituloStyle);
        sheet.setValue(1, 2, "Período: " + cm.getFechaInicio() + " al " + cm.getFechaFin());

        sheet.setValue(1, 4, "Indicador", headerStyle);
        sheet.setValue(2, 4, "Valor", headerStyle);

        sheet.setValue(1, 5, "Ingresos Totales (Facturas Emitidas)");
        sheet.setValue(2, 5, cm.getIngresosTotales().doubleValue(), monedaStyle);

        sheet.setValue(1, 6, "Egresos Totales (Lotes Adquiridos)");
        sheet.setValue(2, 6, cm.getEgresosTotales().doubleValue(), monedaStyle);

        sheet.setValue(1, 7, "Balance Neto");
        sheet.setValue(2, 7, cm.getBalanceNeto().doubleValue(), monedaBoldStyle);

        sheet.setValue(1, 8, "Cantidad de Facturas Emitidas");
        sheet.setValue(2, 8, cm.getTotalFacturasEmitidas());

        sheet.setValue(1, 10, "Período (Año-Mes)", headerStyle);
        sheet.setValue(2, 10, "Ingresos (HNL)", headerStyle);
        sheet.setValue(3, 10, "Egresos (HNL)", headerStyle);

        int fila = 11;
        for (ResumenFinancieroMes mes : cm.getEvolucionMensual()) {
            sheet.setValue(1, fila, mes.getPeriodo());
            sheet.setValue(2, fila, mes.getIngresos().doubleValue(), monedaStyle);
            sheet.setValue(3, fila, mes.getEgresos().doubleValue(), monedaStyle);
            fila++;
        }

        getRequest().getSession().setAttribute("report", wb);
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