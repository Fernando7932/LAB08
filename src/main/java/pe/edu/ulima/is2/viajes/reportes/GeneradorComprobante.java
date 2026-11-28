package pe.edu.ulima.is2.viajes.reportes;

import pe.edu.ulima.is2.viajes.modelo.CategoriaCliente;
import pe.edu.ulima.is2.viajes.modelo.EstadoReserva;
import pe.edu.ulima.is2.viajes.modelo.Reserva;

import java.time.LocalDate;
import java.util.Map;

/**
 * Genera el texto del comprobante de pago (boleta o factura) de una reserva.
 */
public class GeneradorComprobante {

    private final Map<String, EstrategiaComprobante> estrategias = Map.of(
            "BOLETA", new EstrategiaBoleta(),
            "FACTURA", new EstrategiaFactura()
    );

    public String generar(Reserva reserva, String tipo, String ruc, String razonSocial, String direccion,
                          boolean incluirDetalle, LocalDate fechaEmision) {
        return generar(new SolicitudComprobante(
                reserva, tipo, ruc, razonSocial, direccion, incluirDetalle, fechaEmision));
    }

    public String generar(SolicitudComprobante solicitud) {
        if (solicitud.reserva().getEstado() == EstadoReserva.CANCELADA) {
            throw new IllegalStateException("No se emite comprobante de una reserva cancelada");
        }
        EstrategiaComprobante estrategia = estrategias.get(solicitud.tipo());
        if (estrategia == null) {
            throw new IllegalArgumentException("Tipo de comprobante desconocido: " + solicitud.tipo());
        }

        StringBuilder sb = new StringBuilder();
        estrategia.emitirCuerpo(sb, solicitud);
        agregarPie(sb, solicitud.reserva().getCliente().getCategoria());
        return sb.toString();
    }

    private void agregarPie(StringBuilder sb, CategoriaCliente categoria) {
        sb.append("========================================\n");
        if (categoria == CategoriaCliente.VIP) {
            sb.append("Gracias por ser cliente VIP!\n");
        } else if (categoria == CategoriaCliente.FRECUENTE) {
            sb.append("Gracias por viajar nuevamente con nosotros\n");
        } else {
            sb.append("Gracias por su preferencia\n");
        }
    }
}
