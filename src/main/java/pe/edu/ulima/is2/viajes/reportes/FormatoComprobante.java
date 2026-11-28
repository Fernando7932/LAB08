package pe.edu.ulima.is2.viajes.reportes;

import pe.edu.ulima.is2.viajes.modelo.Reserva;

import java.time.LocalDate;
import java.util.Locale;

/** Utilidades de formato compartidas entre estrategias de comprobante. */
final class FormatoComprobante {

    private FormatoComprobante() {
    }

    static void agregarCabecera(StringBuilder sb) {
        sb.append("========================================\n");
        sb.append("       AGENCIA DE VIAJES ULIMA TOURS\n");
        sb.append("            RUC 20123456789\n");
        sb.append("========================================\n");
    }

    static void agregarDetallePaquete(StringBuilder sb, Reserva reserva) {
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

    static String formatearFecha(LocalDate fecha) {
        return String.format("%02d/%02d/%d", fecha.getDayOfMonth(), fecha.getMonthValue(), fecha.getYear());
    }

    static String formatearMoneda(double monto) {
        return String.format(Locale.US, "%.2f", monto);
    }
}
