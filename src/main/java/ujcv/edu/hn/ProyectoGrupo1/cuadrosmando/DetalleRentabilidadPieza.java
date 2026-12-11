package ujcv.edu.hn.ProyectoGrupo1.cuadrosmando;

import jakarta.persistence.*;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;
import org.openxava.annotations.*;

@Entity
@Getter @Setter
public class DetalleRentabilidadPieza {

    @Id
    @Hidden
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    RentabilidadLote rentabilidadLote;

    @Column(length = 50)
    @ReadOnly
    String codigoLote;

    @Column(length = 30)
    @ReadOnly
    String sku;

    @Column(length = 200)
    @ReadOnly
    String descripcion;

    @Column(length = 25)
    @ReadOnly
    String estado;

    @Money
    @ReadOnly
    BigDecimal costoProrrateado = BigDecimal.ZERO;

    @Money
    @ReadOnly
    BigDecimal precioVenta = BigDecimal.ZERO;

    @Money
    @ReadOnly
    BigDecimal margen = BigDecimal.ZERO;
}