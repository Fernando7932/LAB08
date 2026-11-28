package pe.edu.ulima.is2.viajes.reportes;

import pe.edu.ulima.is2.viajes.modelo.Reserva;

/** Estrategia de emisión para boletas de venta electrónicas. */
final class EstrategiaBoleta implements EstrategiaComprobante {

    private static final double MONTO_MINIMO_DOCUMENTO = 700;

    private int correlativo = 1;

    @Override
    public void emitirCuerpo(StringBuilder sb, SolicitudComprobante solicitud) {
        Reserva reserva = solicitud.reserva();
        double montoTotal = reserva.getMontoTotal().doubleValue();

        FormatoComprobante.agregarCabecera(sb);
        sb.append("BOLETA DE VENTA ELECTRONICA B001-")
                .append(String.format("%06d", correlativo++)).append("\n");
        sb.append("Fecha de emision: ").append(FormatoComprobante.formatearFecha(solicitud.fechaEmision())).append("\n");
        sb.append("Cliente: ").append(reserva.getCliente().getNombres()).append("\n");
        if (montoTotal > MONTO_MINIMO_DOCUMENTO) {
            sb.append("Documento: ").append(reserva.getCliente().getTipoDocumento())
                    .append(" ").append(reserva.getCliente().getNumeroDocumento()).append("\n");
        }
        sb.append("----------------------------------------\n");
        if (solicitud.incluirDetalle()) {
            FormatoComprobante.agregarDetallePaquete(sb, reserva);
        }
        sb.append("TOTAL: S/ ").append(FormatoComprobante.formatearMoneda(montoTotal)).append("\n");
    }
}
