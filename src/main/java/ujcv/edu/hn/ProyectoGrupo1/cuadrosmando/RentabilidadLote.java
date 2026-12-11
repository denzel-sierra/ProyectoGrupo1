package ujcv.edu.hn.ProyectoGrupo1.cuadrosmando;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import org.openxava.annotations.*;
import org.openxava.jpa.XPersistence;
import ujcv.edu.hn.ProyectoGrupo1.modelo.Autoparte;
import ujcv.edu.hn.ProyectoGrupo1.modelo.EstadoAutoparte;
import ujcv.edu.hn.ProyectoGrupo1.modelo.Lote;

@Entity
@Getter @Setter
@View(members =
        "Filtros [ " +
                "   lote;" +
                "   fechaInicio, fechaFin" +
                "]; " +
                "ResumenRentabilidad [ " +
                "   costoTotalLote, ingresosGenerados, margenNeto;" +
                "   porcentajeRentabilidad, piezasVendidas, inventarioPendiente, valorInventarioPendiente" +
                "]; " +
                "DetallePorPieza [ " +
                "   detallePiezas" +
                "]"
)
public class RentabilidadLote {

    @Id
    @Hidden
    Integer id = 1;

    // Filtro opcional: si se elige un lote se analiza ese lote; si se deja vacío se analizan los lotes del rango de fechas
    @ManyToOne(fetch = FetchType.LAZY)
    @DescriptionsList(descriptionProperties = "codigo, subastaOrigen")
    Lote lote;

    @Column(name = "fecha_inicio")
    LocalDate fechaInicio = LocalDate.now().withDayOfMonth(1);

    @Column(name = "fecha_fin")
    LocalDate fechaFin = LocalDate.now();

    @Money
    @ReadOnly
    @LargeDisplay
    BigDecimal costoTotalLote = BigDecimal.ZERO;

    @Money
    @ReadOnly
    @LargeDisplay
    BigDecimal ingresosGenerados = BigDecimal.ZERO;

    @Money
    @ReadOnly
    @LargeDisplay
    BigDecimal margenNeto = BigDecimal.ZERO;

    @Column(length = 20)
    @ReadOnly
    String porcentajeRentabilidad = "0.00 %";

    @ReadOnly
    int piezasVendidas = 0;

    @ReadOnly
    int inventarioPendiente = 0;

    @Money
    @ReadOnly
    BigDecimal valorInventarioPendiente = BigDecimal.ZERO;

    @OneToMany(mappedBy = "rentabilidadLote", cascade = CascadeType.ALL, orphanRemoval = true)
    @ListProperties("codigoLote, sku, descripcion, estado, costoProrrateado, precioVenta, margen")
    @ReadOnly
    Collection<DetalleRentabilidadPieza> detallePiezas = new ArrayList<>();

    public void calcular() {
        EntityManager em = XPersistence.getManager();

        costoTotalLote = BigDecimal.ZERO;
        ingresosGenerados = BigDecimal.ZERO;
        margenNeto = BigDecimal.ZERO;
        porcentajeRentabilidad = "0.00 %";
        piezasVendidas = 0;
        inventarioPendiente = 0;
        valorInventarioPendiente = BigDecimal.ZERO;
        detallePiezas.clear();

        try {
            List<Lote> lotesEvaluar = new ArrayList<>();

            if (lote != null && lote.getId() != null) {
                Lote loteDb = em.find(Lote.class, lote.getId());
                if (loteDb != null) {
                    lotesEvaluar.add(loteDb);
                }
            } else {
                LocalDate inicio = fechaInicio != null ? fechaInicio : LocalDate.of(2000, 1, 1);
                LocalDate fin = fechaFin != null ? fechaFin : LocalDate.now();
                lotesEvaluar = em.createQuery(
                                "select l from Lote l " +
                                        "where l.fechaAdquisicion between :inicio and :fin " +
                                        "order by l.fechaAdquisicion desc", Lote.class)
                        .setParameter("inicio", inicio)
                        .setParameter("fin", fin)
                        .getResultList();
            }

            for (Lote l : lotesEvaluar) {
                if (l.getCostoTotal() != null) {
                    costoTotalLote = costoTotalLote.add(l.getCostoTotal());
                }

                List<Autoparte> piezas = em.createQuery(
                                "select a from Autoparte a where a.lote.id = :loteId order by a.sku", Autoparte.class)
                        .setParameter("loteId", l.getId())
                        .getResultList();

                for (Autoparte a : piezas) {
                    BigDecimal costo = a.getCostoProrrateado() != null ? a.getCostoProrrateado() : BigDecimal.ZERO;
                    BigDecimal precioBase = a.getPrecioBase() != null ? a.getPrecioBase() : BigDecimal.ZERO;
                    boolean vendida = (a.getEstado() == EstadoAutoparte.Vendida);

                    BigDecimal precioVenta = vendida ? precioBase : BigDecimal.ZERO;
                    BigDecimal margenPieza = vendida ? precioVenta.subtract(costo) : BigDecimal.ZERO;

                    if (vendida) {
                        piezasVendidas++;
                        ingresosGenerados = ingresosGenerados.add(precioVenta);
                    } else {
                        inventarioPendiente++;
                        valorInventarioPendiente = valorInventarioPendiente.add(precioBase);
                    }

                    DetalleRentabilidadPieza fila = new DetalleRentabilidadPieza();
                    fila.setRentabilidadLote(this);
                    fila.setCodigoLote(l.getCodigo());
                    fila.setSku(a.getSku());
                    fila.setDescripcion(a.getDescripcion());
                    fila.setEstado(a.getEstado() != null ? a.getEstado().name() : "");
                    fila.setCostoProrrateado(costo.setScale(2, RoundingMode.HALF_UP));
                    fila.setPrecioVenta(precioVenta.setScale(2, RoundingMode.HALF_UP));
                    fila.setMargen(margenPieza.setScale(2, RoundingMode.HALF_UP));
                    detallePiezas.add(fila);
                }
            }

            costoTotalLote = costoTotalLote.setScale(2, RoundingMode.HALF_UP);
            ingresosGenerados = ingresosGenerados.setScale(2, RoundingMode.HALF_UP);
            margenNeto = ingresosGenerados.subtract(costoTotalLote).setScale(2, RoundingMode.HALF_UP);
            valorInventarioPendiente = valorInventarioPendiente.setScale(2, RoundingMode.HALF_UP);

            if (costoTotalLote.compareTo(BigDecimal.ZERO) > 0) {
                BigDecimal roi = margenNeto
                        .multiply(BigDecimal.valueOf(100))
                        .divide(costoTotalLote, 2, RoundingMode.HALF_UP);
                porcentajeRentabilidad = roi.toPlainString() + " %";
            }

        } catch (Exception e) {
            costoTotalLote = BigDecimal.ZERO;
            ingresosGenerados = BigDecimal.ZERO;
            margenNeto = BigDecimal.ZERO;
            porcentajeRentabilidad = "0.00 %";
            piezasVendidas = 0;
            inventarioPendiente = 0;
            valorInventarioPendiente = BigDecimal.ZERO;
            detallePiezas.clear();
        }
    }
}