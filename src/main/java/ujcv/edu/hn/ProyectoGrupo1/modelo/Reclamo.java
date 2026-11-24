package ujcv.edu.hn.ProyectoGrupo1.modelo;

import java.time.LocalDateTime;

import org.openxava.annotations.*;

import jakarta.persistence.*;
import jakarta.validation.constraints.AssertTrue;
import lombok.*;

/**
 * HU-13: reclamo de garantia sobre una pieza vendida.
 * Solo se puede registrar si la garantia esta vigente (RN-04): 24 horas en
 * piezas electricas, 30 dias en motores y transmisiones. Si esta vencida,
 * el sistema bloquea el reclamo y muestra el motivo.
 */
@Entity
@Getter @Setter
@Table(name = "reclamos")
@View(members =
        "DatosDelReclamo [" +
                "   factura;" +
                "   autoparte;" +
                "   garantiaDePieza;" +
                "   motivo" +
                "];" +
                "ResolucionDelReclamo [" +
                "   estado, fecha;" +
                "   resolucion" +
                "]"
)
@Tab(
        properties = "id, fecha, factura.numeroFactura, autoparte.sku, autoparte.descripcion, estado",
        defaultOrder = "${id} desc"
)
public class Reclamo {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Hidden
    Integer id;

    // Solo facturas emitidas: son las que dan respaldo de la compra
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "factura_id", nullable = false)
    @DescriptionsList(descriptionProperties = "numeroFactura", condition = "${estado} = 'Emitida'")
    @Required
    Factura factura;

    // Solo piezas vendidas (las que tienen fecha de venta y garantia)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "autoparte_id", nullable = false)
    @DescriptionsList(descriptionProperties = "sku, descripcion", condition = "${estado} = 'Vendida'")
    @Required
    Autoparte autoparte;

    @Column(length = 500, nullable = false)
    @Required
    String motivo;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    EstadoReclamo estado;

    @Column(name = "fecha")
    @ReadOnly
    LocalDateTime fecha;

    @Column(length = 500)
    String resolucion;

    // Muestra la vigencia al elegir la pieza, antes de grabar
    @Depends("autoparte")
    public String getGarantiaDePieza() {
        return autoparte == null ? "" : autoparte.getEstadoGarantia();
    }

    // Las validaciones solo se aplican al crear; despues el administrador
    // puede resolver o rechazar aunque la garantia ya haya vencido.
    @Hidden
    @AssertTrue(message = "La pieza no pertenece a la factura seleccionada")
    public boolean isPiezaEnFactura() {
        if (id != null || factura == null || autoparte == null) return true;
        return factura.getAutopartes() != null && factura.getAutopartes().contains(autoparte);
    }

    @Hidden
    @AssertTrue(message = "Reclamo bloqueado: la garantia de la pieza esta vencida o la pieza no tiene garantia")
    public boolean isGarantiaVigenteParaReclamo() {
        if (id != null || autoparte == null) return true;
        return autoparte.isGarantiaVigente();
    }

    @PrePersist
    void antesDeCrear() {
        fecha = LocalDateTime.now();
        if (estado == null) {
            estado = EstadoReclamo.Pendiente;
        }
    }
}
