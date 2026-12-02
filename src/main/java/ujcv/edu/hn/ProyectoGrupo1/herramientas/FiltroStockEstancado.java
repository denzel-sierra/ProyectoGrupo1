package ujcv.edu.hn.ProyectoGrupo1.herramientas;

import java.time.LocalDateTime;

import org.openxava.filters.FilterException;
import org.openxava.filters.IFilter;

/**
 * HU-16: entrega a la lista "Stock estancado" la fecha limite de 90 dias.
 * Las piezas Disponibles ingresadas antes de esa fecha llevan mas de 90 dias
 * sin venderse.
 */
public class FiltroStockEstancado implements IFilter {

    public static final int DIAS_ESTANCADA = 90;
    public static final int DIAS_CRITICA = 180;

    @Override
    public Object filter(Object o) throws FilterException {
        return new Object[] { LocalDateTime.now().minusDays(DIAS_ESTANCADA) };
    }
}
