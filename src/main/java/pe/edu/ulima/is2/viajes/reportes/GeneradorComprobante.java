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
        String comprobante = "";
        double montoTotal = reserva.getMontoTotal().doubleValue();
        if (reserva.getEstado() == EstadoReserva.CANCELADA) {
            throw new IllegalStateException("No se emite comprobante de una reserva cancelada");
        }
        if (tipo.equals("BOLETA")) {
            comprobante += "========================================\n";
            comprobante += "       AGENCIA DE VIAJES ULIMA TOURS\n";
            comprobante += "            RUC 20123456789\n";
            comprobante += "========================================\n";
            comprobante += "BOLETA DE VENTA ELECTRONICA B001-" + String.format("%06d", correlativoBoleta) + "\n";
            correlativoBoleta++;
            comprobante += "Fecha de emision: " + (fechaEmision.getDayOfMonth() < 10 ? "0" : "") + fechaEmision.getDayOfMonth() + "/"
                    + (fechaEmision.getMonthValue() < 10 ? "0" : "") + fechaEmision.getMonthValue() + "/" + fechaEmision.getYear() + "\n";
            comprobante += "Cliente: " + reserva.getCliente().getNombres() + "\n";
            if (montoTotal > MONTO_MINIMO_DOCUMENTO) {
                comprobante += "Documento: " + reserva.getCliente().getTipoDocumento() + " "
                        + reserva.getCliente().getNumeroDocumento() + "\n";
            }
            comprobante += "----------------------------------------\n";
            if (incluirDetalle) {
                comprobante += "Paquete: " + reserva.getPaquete().getCodigo() + " - " + reserva.getPaquete().getDestino() + "\n";
                comprobante += "Salida: " + (reserva.getPaquete().getFechaSalida().getDayOfMonth() < 10 ? "0" : "")
                        + reserva.getPaquete().getFechaSalida().getDayOfMonth() + "/"
                        + (reserva.getPaquete().getFechaSalida().getMonthValue() < 10 ? "0" : "")
                        + reserva.getPaquete().getFechaSalida().getMonthValue() + "/"
                        + reserva.getPaquete().getFechaSalida().getYear() + " (" + reserva.getPaquete().getDuracionDias()
                        + " dias)\n";
                comprobante += "Pasajeros: " + reserva.getPasajeros() + " x S/ "
                        + String.format(Locale.US, "%.2f", reserva.getPaquete().getPrecioPorPersona().doubleValue()) + "\n";
                if (reserva.isSeguroCancelacion()) {
                    comprobante += "Incluye seguro de cancelacion\n";
                }
                comprobante += "----------------------------------------\n";
            }
            comprobante += "TOTAL: S/ " + String.format(Locale.US, "%.2f", montoTotal) + "\n";
        } else if (tipo.equals("FACTURA")) {
            if (ruc == null || ruc.length() != LONGITUD_RUC
                    || !(ruc.startsWith(PREFIJO_RUC_PERSONA) || ruc.startsWith(PREFIJO_RUC_EMPRESA))) {
                throw new IllegalArgumentException("RUC invalido");
            }
            if (razonSocial == null || razonSocial.trim().isEmpty()) {
                throw new IllegalArgumentException("La razon social es obligatoria");
            }
            comprobante += "========================================\n";
            comprobante += "       AGENCIA DE VIAJES ULIMA TOURS\n";
            comprobante += "            RUC 20123456789\n";
            comprobante += "========================================\n";
            comprobante += "FACTURA ELECTRONICA F001-" + String.format("%06d", correlativoFactura) + "\n";
            correlativoFactura++;
            comprobante += "Fecha de emision: " + (fechaEmision.getDayOfMonth() < 10 ? "0" : "") + fechaEmision.getDayOfMonth() + "/"
                    + (fechaEmision.getMonthValue() < 10 ? "0" : "") + fechaEmision.getMonthValue() + "/" + fechaEmision.getYear() + "\n";
            comprobante += "Senor(es): " + razonSocial.trim() + "\n";
            comprobante += "RUC: " + ruc + "\n";
            if (direccion != null && !direccion.trim().isEmpty()) {
                comprobante += "Direccion: " + direccion.trim() + "\n";
            }
            comprobante += "----------------------------------------\n";
            if (incluirDetalle) {
                comprobante += "Paquete: " + reserva.getPaquete().getCodigo() + " - " + reserva.getPaquete().getDestino() + "\n";
                comprobante += "Salida: " + (reserva.getPaquete().getFechaSalida().getDayOfMonth() < 10 ? "0" : "")
                        + reserva.getPaquete().getFechaSalida().getDayOfMonth() + "/"
                        + (reserva.getPaquete().getFechaSalida().getMonthValue() < 10 ? "0" : "")
                        + reserva.getPaquete().getFechaSalida().getMonthValue() + "/"
                        + reserva.getPaquete().getFechaSalida().getYear() + " (" + reserva.getPaquete().getDuracionDias()
                        + " dias)\n";
                comprobante += "Pasajeros: " + reserva.getPasajeros() + " x S/ "
                        + String.format(Locale.US, "%.2f", reserva.getPaquete().getPrecioPorPersona().doubleValue()) + "\n";
                if (reserva.isSeguroCancelacion()) {
                    comprobante += "Incluye seguro de cancelacion\n";
                }
                comprobante += "----------------------------------------\n";
            }
            if (reserva.getPaquete().getTipoDestino() == TipoDestino.INTERNACIONAL) {
                comprobante += "OP. EXONERADA: S/ " + String.format(Locale.US, "%.2f", montoTotal) + "\n";
                comprobante += "IGV (18%): S/ " + String.format(Locale.US, "%.2f", 0.0) + "\n";
            } else {
                double opGravada = montoTotal / FACTOR_CON_IGV;
                double igv = montoTotal - opGravada;
                comprobante += "OP. GRAVADA: S/ " + String.format(Locale.US, "%.2f", opGravada) + "\n";
                comprobante += "IGV (18%): S/ " + String.format(Locale.US, "%.2f", igv) + "\n";
            }
            comprobante += "TOTAL: S/ " + String.format(Locale.US, "%.2f", montoTotal) + "\n";
        } else {
            throw new IllegalArgumentException("Tipo de comprobante desconocido: " + tipo);
        }
        comprobante += "========================================\n";
        if (reserva.getCliente().getCategoria() == CategoriaCliente.VIP) {
            comprobante += "Gracias por ser cliente VIP!\n";
        } else if (reserva.getCliente().getCategoria() == CategoriaCliente.FRECUENTE) {
            comprobante += "Gracias por viajar nuevamente con nosotros\n";
        } else {
            comprobante += "Gracias por su preferencia\n";
        }
        return comprobante;
    }
}
