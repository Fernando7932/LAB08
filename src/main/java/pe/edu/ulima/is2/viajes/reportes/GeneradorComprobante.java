package pe.edu.ulima.is2.viajes.reportes;

import pe.edu.ulima.is2.viajes.modelo.CategoriaCliente;
import pe.edu.ulima.is2.viajes.modelo.EstadoReserva;
import pe.edu.ulima.is2.viajes.modelo.Reserva;
import pe.edu.ulima.is2.viajes.modelo.TipoDestino;

import java.time.LocalDate;
import java.util.Locale;

/**
 * Genera el texto del comprobante de pago (boleta o factura) de una reserva.
 */
public class GeneradorComprobante {

    private static final double MONTO_MINIMO_DOCUMENTO = 700;
    private static final int LONGITUD_RUC = 11;
    private static final String PREFIJO_RUC_PERSONA = "10";
    private static final String PREFIJO_RUC_EMPRESA = "20";
    private static final double FACTOR_CON_IGV = 1.18;

    private int correlativoBoleta = 1;
    private int correlativoFactura = 1;

    public String generar(Reserva reserva, String tipo, String ruc, String razonSocial, String direccion,
                          boolean incluirDetalle, LocalDate fechaEmision) {
        return generar(new SolicitudComprobante(
                reserva, tipo, ruc, razonSocial, direccion, incluirDetalle, fechaEmision));
    }

    public String generar(SolicitudComprobante solicitud) {
        Reserva reserva = solicitud.reserva();
        if (reserva.getEstado() == EstadoReserva.CANCELADA) {
            throw new IllegalStateException("No se emite comprobante de una reserva cancelada");
        }

        StringBuilder sb = new StringBuilder();
        double montoTotal = reserva.getMontoTotal().doubleValue();

        if (solicitud.tipo().equals("BOLETA")) {
            agregarBoleta(sb, reserva, montoTotal, solicitud.incluirDetalle(), solicitud.fechaEmision());
        } else if (solicitud.tipo().equals("FACTURA")) {
            validarDatosFactura(solicitud.ruc(), solicitud.razonSocial());
            agregarFactura(sb, reserva, montoTotal, solicitud.ruc(), solicitud.razonSocial(),
                    solicitud.direccion(), solicitud.incluirDetalle(), solicitud.fechaEmision());
        } else {
            throw new IllegalArgumentException("Tipo de comprobante desconocido: " + solicitud.tipo());
        }

        agregarPie(sb, reserva.getCliente().getCategoria());
        return sb.toString();
    }

    private void agregarBoleta(StringBuilder sb, Reserva reserva, double montoTotal,
                               boolean incluirDetalle, LocalDate fechaEmision) {
        agregarCabecera(sb);
        sb.append("BOLETA DE VENTA ELECTRONICA B001-")
                .append(String.format("%06d", correlativoBoleta++)).append("\n");
        sb.append("Fecha de emision: ").append(formatearFecha(fechaEmision)).append("\n");
        sb.append("Cliente: ").append(reserva.getCliente().getNombres()).append("\n");
        if (montoTotal > MONTO_MINIMO_DOCUMENTO) {
            sb.append("Documento: ").append(reserva.getCliente().getTipoDocumento())
                    .append(" ").append(reserva.getCliente().getNumeroDocumento()).append("\n");
        }
        sb.append("----------------------------------------\n");
        if (incluirDetalle) {
            agregarDetallePaquete(sb, reserva);
        }
        sb.append("TOTAL: S/ ").append(formatearMoneda(montoTotal)).append("\n");
    }

    private void agregarFactura(StringBuilder sb, Reserva reserva, double montoTotal, String ruc,
                                String razonSocial, String direccion, boolean incluirDetalle, LocalDate fechaEmision) {
        agregarCabecera(sb);
        sb.append("FACTURA ELECTRONICA F001-")
                .append(String.format("%06d", correlativoFactura++)).append("\n");
        sb.append("Fecha de emision: ").append(formatearFecha(fechaEmision)).append("\n");
        sb.append("Senor(es): ").append(razonSocial.trim()).append("\n");
        sb.append("RUC: ").append(ruc).append("\n");
        if (direccion != null && !direccion.trim().isEmpty()) {
            sb.append("Direccion: ").append(direccion.trim()).append("\n");
        }
        sb.append("----------------------------------------\n");
        if (incluirDetalle) {
            agregarDetallePaquete(sb, reserva);
        }
        agregarTotalesFactura(sb, reserva.getPaquete().getTipoDestino(), montoTotal);
    }

    private void validarDatosFactura(String ruc, String razonSocial) {
        if (ruc == null || ruc.length() != LONGITUD_RUC
                || !(ruc.startsWith(PREFIJO_RUC_PERSONA) || ruc.startsWith(PREFIJO_RUC_EMPRESA))) {
            throw new IllegalArgumentException("RUC invalido");
        }
        if (razonSocial == null || razonSocial.trim().isEmpty()) {
            throw new IllegalArgumentException("La razon social es obligatoria");
        }
    }

    private void agregarCabecera(StringBuilder sb) {
        sb.append("========================================\n");
        sb.append("       AGENCIA DE VIAJES ULIMA TOURS\n");
        sb.append("            RUC 20123456789\n");
        sb.append("========================================\n");
    }

    private void agregarDetallePaquete(StringBuilder sb, Reserva reserva) {
        sb.append("Paquete: ").append(reserva.getPaquete().getCodigo())
                .append(" - ").append(reserva.getPaquete().getDestino()).append("\n");
        sb.append("Salida: ").append(formatearFecha(reserva.getPaquete().getFechaSalida()))
                .append(" (").append(reserva.getPaquete().getDuracionDias()).append(" dias)\n");
        sb.append("Pasajeros: ").append(reserva.getPasajeros()).append(" x S/ ")
                .append(formatearMoneda(reserva.getPaquete().getPrecioPorPersona().doubleValue())).append("\n");
        if (reserva.isSeguroCancelacion()) {
            sb.append("Incluye seguro de cancelacion\n");
        }
        sb.append("----------------------------------------\n");
    }

    private void agregarTotalesFactura(StringBuilder sb, TipoDestino tipoDestino, double montoTotal) {
        if (tipoDestino == TipoDestino.INTERNACIONAL) {
            sb.append("OP. EXONERADA: S/ ").append(formatearMoneda(montoTotal)).append("\n");
            sb.append("IGV (18%): S/ ").append(formatearMoneda(0.0)).append("\n");
        } else {
            double opGravada = montoTotal / FACTOR_CON_IGV;
            double igv = montoTotal - opGravada;
            sb.append("OP. GRAVADA: S/ ").append(formatearMoneda(opGravada)).append("\n");
            sb.append("IGV (18%): S/ ").append(formatearMoneda(igv)).append("\n");
        }
        sb.append("TOTAL: S/ ").append(formatearMoneda(montoTotal)).append("\n");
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

    private String formatearFecha(LocalDate fecha) {
        return String.format("%02d/%02d/%d", fecha.getDayOfMonth(), fecha.getMonthValue(), fecha.getYear());
    }

    private String formatearMoneda(double monto) {
        return String.format(Locale.US, "%.2f", monto);
    }
}
