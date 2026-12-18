package ujcv.edu.hn.ProyectoGrupo1.cuadrosmando;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.Getter;
import lombok.Setter;
import org.openxava.annotations.*;
import org.openxava.jpa.XPersistence;
import ujcv.edu.hn.ProyectoGrupo1.modelo.Autoparte;
import ujcv.edu.hn.ProyectoGrupo1.modelo.EstadoAutoparte;
import ujcv.edu.hn.ProyectoGrupo1.modelo.EstadoFactura;
import ujcv.edu.hn.ProyectoGrupo1.modelo.Lote;

/**
 * HU-17 / Salida S-03: rentabilidad por lote o contenedor.
 * - Ingresos: solo piezas que estan en una factura EMITIDA, al precio con que se facturan
 *   (precio base; si no tiene, el costo prorrateado, igual que al emitir la factura).
 * - Si no se elige lote ni fechas, se analizan todos los lotes.
 */
@Entity
@Getter @Setter
@View(members =
        "Filtros [ " +
                "   lote;" +
                "   fechaInicio, fechaFin" +
                "]; " +
                "ResumenRentabilidad [ " +
                "   costoTotalLote, ingresosGenerados, margenNeto;" +
                "   porcentajeRentabilidad, piezasVendidas, inventarioPendiente, valorInventarioPendiente;" +
                "   avisoParcial" +
                "]; " +
                "DetallePorPieza [ " +
                "   detallePiezas" +
                "]"
)
public class RentabilidadLote {

    @Id
    @Hidden
    Integer id = 1;

    // Filtro opcional: si se elige un lote se analiza ese lote; si se deja vacio se analizan
    // los lotes del rango de fechas (o todos, si tampoco hay fechas)
    @ManyToOne(fetch = FetchType.LAZY)
    @DescriptionsList(descriptionProperties = "codigo, subastaOrigen")
    Lote lote;

    @Column(name = "fecha_inicio")
    LocalDate fechaInicio;

    @Column(name = "fecha_fin")
    LocalDate fechaFin;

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

    // HU-17 CA-02: indica si la rentabilidad es parcial (quedan piezas sin vender)
    @Column(length = 200)
    @ReadOnly
    String avisoParcial = "";

    @OneToMany(mappedBy = "rentabilidadLote", cascade = CascadeType.ALL, orphanRemoval = true)
    @ListProperties("codigoLote, sku, descripcion, estado, costoProrrateado, precioVenta, margen")
    @ReadOnly
    Collection<DetalleRentabilidadPieza> detallePiezas = new ArrayList<>();

    /** Si hay errores, se propagan para que la accion los muestre (no se ocultan). */
    public void calcular() {
        EntityManager em = XPersistence.getManager();

        costoTotalLote = BigDecimal.ZERO;
        ingresosGenerados = BigDecimal.ZERO;
        margenNeto = BigDecimal.ZERO;
        porcentajeRentabilidad = "0.00 %";
        piezasVendidas = 0;
        inventarioPendiente = 0;
        valorInventarioPendiente = BigDecimal.ZERO;
        avisoParcial = "";
        detallePiezas.clear();

        List<Lote> lotesEvaluar = new ArrayList<>();

        if (lote != null && lote.getId() != null) {
            Lote loteDb = em.find(Lote.class, lote.getId());
            if (loteDb != null) {
                lotesEvaluar.add(loteDb);
            }
        } else {
            LocalDate inicio = fechaInicio != null ? fechaInicio : LocalDate.of(2000, 1, 1);
            LocalDate fin = fechaFin != null ? fechaFin : LocalDate.of(2999, 12, 31);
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

            // Piezas de este lote que estan en una factura emitida (venta confirmada)
            Set<Integer> idsVendidas = new HashSet<>(em.createQuery(
                            "select distinct a.id from Factura f join f.autopartes a " +
                                    "where f.estado = :estado and a.lote.id = :loteId", Integer.class)
                    .setParameter("estado", EstadoFactura.Emitida)
                    .setParameter("loteId", l.getId())
                    .getResultList());

            List<Autoparte> piezas = em.createQuery(
                            "select a from Autoparte a where a.lote.id = :loteId order by a.sku", Autoparte.class)
                    .setParameter("loteId", l.getId())
                    .getResultList();

            for (Autoparte a : piezas) {
                BigDecimal costo = a.getCostoProrrateado() != null ? a.getCostoProrrateado() : BigDecimal.ZERO;
                boolean tienePrecio = a.getPrecioBase() != null && a.getPrecioBase().signum() > 0;
                boolean vendida = idsVendidas.contains(a.getId());

                // Mismo precio con el que se factura: precio base, o el costo si no hay precio
                BigDecimal precioVenta = vendida ? (tienePrecio ? a.getPrecioBase() : costo) : BigDecimal.ZERO;
                BigDecimal margenPieza = vendida ? precioVenta.subtract(costo) : BigDecimal.ZERO;

                if (vendida) {
                    piezasVendidas++;
                    ingresosGenerados = ingresosGenerados.add(precioVenta);
                } else {
                    inventarioPendiente++;
                    if (tienePrecio) {
                        valorInventarioPendiente = valorInventarioPendiente.add(a.getPrecioBase());
                    }
                }

                String estadoTexto;
                if (vendida) {
                    estadoTexto = "Vendida";
                } else if (a.getEstado() == EstadoAutoparte.Vendida) {
                    estadoTexto = "En factura borrador";
                } else {
                    estadoTexto = a.getEstado() != null ? a.getEstado().name() : "";
                }

                DetalleRentabilidadPieza fila = new DetalleRentabilidadPieza();
                fila.setRentabilidadLote(this);
                fila.setCodigoLote(l.getCodigo());
                fila.setSku(a.getSku());
                fila.setDescripcion(a.getDescripcion());
                fila.setEstado(estadoTexto);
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

        if (lotesEvaluar.isEmpty()) {
            avisoParcial = "No hay lotes para el filtro seleccionado";
        } else if (inventarioPendiente > 0) {
            avisoParcial = "RENTABILIDAD PARCIAL: quedan " + inventarioPendiente
                    + " pieza(s) sin vender (el margen sube conforme se vendan)";
        } else if (piezasVendidas > 0) {
            avisoParcial = "Lote completo: todas las piezas fueron vendidas";
        } else {
            avisoParcial = "Los lotes no tienen piezas registradas";
        }
    }
}
