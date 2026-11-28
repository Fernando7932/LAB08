package pe.edu.ulima.is2.viajes.reportes;

import pe.edu.ulima.is2.viajes.modelo.Reserva;

import java.time.LocalDate;

/** Objeto de parámetros para solicitar la emisión de un comprobante electrónico. */
public record SolicitudComprobante(
        Reserva reserva,
        String tipo,
        String ruc,
        String razonSocial,
        String direccion,
        boolean incluirDetalle,
        LocalDate fechaEmision
) {
}
