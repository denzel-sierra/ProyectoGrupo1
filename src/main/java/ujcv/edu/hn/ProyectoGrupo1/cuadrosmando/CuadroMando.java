package ujcv.edu.hn.ProyectoGrupo1.cuadrosmando;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import lombok.Getter;
import lombok.Setter;
import org.openxava.annotations.*;
import org.openxava.jpa.XPersistence;
import ujcv.edu.hn.ProyectoGrupo1.modelo.EstadoFactura;

@Entity
@Getter @Setter
@View(members =
        "FiltrosFecha [ " +
                "   fechaInicio, fechaFin" +
                "]; " +
                "ResumenFinanciero [ " +
                "   ingresosTotales, egresosTotales, balanceNeto;" +
                "   totalFacturasEmitidas" +
                "]; " +
                "GraficoComparativo [ " +
                "   evolucionMensual" +
                "]"
)
public class CuadroMando {

    @Id
    @Hidden
    Integer id = 1;

    @Column(name = "fecha_inicio")
    @Required
    LocalDate fechaInicio = LocalDate.now().withDayOfMonth(1);

    @Column(name = "fecha_fin")
    @Required
    LocalDate fechaFin = LocalDate.now();

    @Money
    @ReadOnly
    @LargeDisplay
    BigDecimal ingresosTotales = BigDecimal.ZERO;

    @Money
    @ReadOnly
    @LargeDisplay
    BigDecimal egresosTotales = BigDecimal.ZERO;

    @Money
    @ReadOnly
    @LargeDisplay
    BigDecimal balanceNeto = BigDecimal.ZERO;

    @ReadOnly
    long totalFacturasEmitidas = 0;

    @OneToMany(mappedBy = "cuadroMando", cascade = CascadeType.ALL, orphanRemoval = true)
    @ListProperties("periodo, ingresos, egresos")
    Collection<ResumenFinancieroMes> evolucionMensual = new ArrayList<>();

    public void calcular() {
        EntityManager em = XPersistence.getManager();
        LocalDate inicio = fechaInicio != null ? fechaInicio : LocalDate.now().withDayOfMonth(1);
        LocalDate fin = fechaFin != null ? fechaFin : LocalDate.now();

        try {
            // 1. Ingresos Totales
            BigDecimal ingresos = em.createQuery(
                            "select sum(p.monto) from PagoFactura p " +
                                    "where p.factura.estado = :estado " +
                                    "and p.factura.fechaEmision between :inicio and :fin", BigDecimal.class)
                    .setParameter("estado", EstadoFactura.Emitida)
                    .setParameter("inicio", inicio.atStartOfDay())
                    .setParameter("fin", fin.atTime(23, 59, 59))
                    .getSingleResult();

            ingresosTotales = ingresos != null ? ingresos.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;

            // 2. Egresos Totales
            BigDecimal egresos = em.createQuery(
                            "select sum(l.costoTotal) from Lote l " +
                                    "where l.fechaAdquisicion between :inicio and :fin", BigDecimal.class)
                    .setParameter("inicio", inicio)
                    .setParameter("fin", fin)
                    .getSingleResult();

            egresosTotales = egresos != null ? egresos.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;

            // 3. Conteo de Facturas Emitidas
            Long conteoFacturas = em.createQuery(
                            "select count(f) from Factura f " +
                                    "where f.estado = :estado " +
                                    "and f.fechaEmision between :inicio and :fin", Long.class)
                    .setParameter("estado", EstadoFactura.Emitida)
                    .setParameter("inicio", inicio.atStartOfDay())
                    .setParameter("fin", fin.atTime(23, 59, 59))
                    .getSingleResult();

            totalFacturasEmitidas = conteoFacturas != null ? conteoFacturas : 0L;

            // 4. Balance Neto
            balanceNeto = ingresosTotales.subtract(egresosTotales).setScale(2, RoundingMode.HALF_UP);

            // 5. Llenar datos mensuales para el gráfico/lista
            evolucionMensual.clear();
            YearMonth mesActual = YearMonth.from(inicio);
            YearMonth mesFin = YearMonth.from(fin);
            DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM");

            while (!mesActual.isAfter(mesFin)) {
                LocalDate iniMes = mesActual.atDay(1);
                LocalDate finMes = mesActual.atEndOfMonth();

                BigDecimal ingMes = em.createQuery(
                                "select sum(p.monto) from PagoFactura p " +
                                        "where p.factura.estado = :estado " +
                                        "and p.factura.fechaEmision between :inicio and :fin", BigDecimal.class)
                        .setParameter("estado", EstadoFactura.Emitida)
                        .setParameter("inicio", iniMes.atStartOfDay())
                        .setParameter("fin", finMes.atTime(23, 59, 59))
                        .getSingleResult();

                BigDecimal egrMes = em.createQuery(
                                "select sum(l.costoTotal) from Lote l " +
                                        "where l.fechaAdquisicion between :inicio and :fin", BigDecimal.class)
                        .setParameter("inicio", iniMes)
                        .setParameter("fin", finMes)
                        .getSingleResult();

                ResumenFinancieroMes resumen = new ResumenFinancieroMes();
                resumen.setPeriodo(mesActual.format(fmt));
                resumen.setIngresos(ingMes != null ? ingMes.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO);
                resumen.setEgresos(egrMes != null ? egrMes.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO);
                resumen.setCuadroMando(this); // <-- Línea clave
                evolucionMensual.add(resumen);

                mesActual = mesActual.plusMonths(1);
            }

        } catch (Exception e) {
            ingresosTotales = BigDecimal.ZERO;
            egresosTotales = BigDecimal.ZERO;
            balanceNeto = BigDecimal.ZERO;
            totalFacturasEmitidas = 0L;
            evolucionMensual.clear();
        }
    }
}