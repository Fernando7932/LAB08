package pe.edu.ulima.is2.viajes.reportes;

import pe.edu.ulima.is2.viajes.modelo.Reserva;
import pe.edu.ulima.is2.viajes.modelo.TipoDestino;

/** Estrategia de emisión para facturas electrónicas. */
final class EstrategiaFactura implements EstrategiaComprobante {

    private static final int LONGITUD_RUC = 11;
    private static final String PREFIJO_RUC_PERSONA = "10";
    private static final String PREFIJO_RUC_EMPRESA = "20";
    private static final double FACTOR_CON_IGV = 1.18;

    private int correlativo = 1;

    @Override
    public void emitirCuerpo(StringBuilder sb, SolicitudComprobante solicitud) {
        validarDatosFactura(solicitud.ruc(), solicitud.razonSocial());

        Reserva reserva = solicitud.reserva();
        double montoTotal = reserva.getMontoTotal().doubleValue();

        FormatoComprobante.agregarCabecera(sb);
        sb.append("FACTURA ELECTRONICA F001-")
                .append(String.format("%06d", correlativo++)).append("\n");
        sb.append("Fecha de emision: ").append(FormatoComprobante.formatearFecha(solicitud.fechaEmision())).append("\n");
        sb.append("Senor(es): ").append(solicitud.razonSocial().trim()).append("\n");
        sb.append("RUC: ").append(solicitud.ruc()).append("\n");
        if (solicitud.direccion() != null && !solicitud.direccion().trim().isEmpty()) {
            sb.append("Direccion: ").append(solicitud.direccion().trim()).append("\n");
        }
        sb.append("----------------------------------------\n");
        if (solicitud.incluirDetalle()) {
            FormatoComprobante.agregarDetallePaquete(sb, reserva);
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

    private void agregarTotalesFactura(StringBuilder sb, TipoDestino tipoDestino, double montoTotal) {
        if (tipoDestino == TipoDestino.INTERNACIONAL) {
            sb.append("OP. EXONERADA: S/ ").append(FormatoComprobante.formatearMoneda(montoTotal)).append("\n");
            sb.append("IGV (18%): S/ ").append(FormatoComprobante.formatearMoneda(0.0)).append("\n");
        } else {
            double opGravada = montoTotal / FACTOR_CON_IGV;
            double igv = montoTotal - opGravada;
            sb.append("OP. GRAVADA: S/ ").append(FormatoComprobante.formatearMoneda(opGravada)).append("\n");
            sb.append("IGV (18%): S/ ").append(FormatoComprobante.formatearMoneda(igv)).append("\n");
        }
        sb.append("TOTAL: S/ ").append(FormatoComprobante.formatearMoneda(montoTotal)).append("\n");
    }
}
