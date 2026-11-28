package pe.edu.ulima.is2.viajes.reportes;

import pe.edu.ulima.is2.viajes.modelo.EstadoReserva;
import pe.edu.ulima.is2.viajes.modelo.Reserva;
import pe.edu.ulima.is2.viajes.modelo.TipoDestino;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * Reporte mensual de ventas de la agencia.
 */
public class ReporteVentas {

    private static final double UMBRAL_COMISION_ALTA = 50000;
    private static final double UMBRAL_COMISION_MEDIA = 20000;
    private static final double TASA_COMISION_ALTA = 0.05;
    private static final double TASA_COMISION_MEDIA = 0.03;
    private static final double TASA_COMISION_BASE = 0.01;

    public String generar(List<Reserva> reservas, int mes, int anio) {
        String reporte = "REPORTE DE VENTAS " + (mes < 10 ? "0" : "") + mes + "/" + anio + "\n";
        reporte += "----------------------------------------\n";

        double totalNacional = 0;
        int cantidadNacional = 0;
        int pasajerosNacional = 0;
        for (Reserva reserva : reservas) {
            if (reserva.getEstado() == EstadoReserva.CONFIRMADA && reserva.getFechaReserva().getMonthValue() == mes
                    && reserva.getFechaReserva().getYear() == anio) {
                if (reserva.getPaquete().getTipoDestino() == TipoDestino.NACIONAL) {
                    totalNacional = totalNacional + reserva.getMontoTotal().doubleValue();
                    cantidadNacional++;
                    pasajerosNacional = pasajerosNacional + reserva.getPasajeros();
                }
            }
        }
        reporte += "Nacional:      " + cantidadNacional + " reservas, " + pasajerosNacional + " pasajeros, S/ "
                + String.format(Locale.US, "%.2f", totalNacional) + "\n";

        double totalInternacional = 0;
        int cantidadInternacional = 0;
        int pasajerosInternacional = 0;
        for (Reserva reserva : reservas) {
            if (reserva.getEstado() == EstadoReserva.CONFIRMADA && reserva.getFechaReserva().getMonthValue() == mes
                    && reserva.getFechaReserva().getYear() == anio) {
                if (reserva.getPaquete().getTipoDestino() == TipoDestino.INTERNACIONAL) {
                    totalInternacional = totalInternacional + reserva.getMontoTotal().doubleValue();
                    cantidadInternacional++;
                    pasajerosInternacional = pasajerosInternacional + reserva.getPasajeros();
                }
            }
        }
        reporte += "Internacional: " + cantidadInternacional + " reservas, " + pasajerosInternacional + " pasajeros, S/ "
                + String.format(Locale.US, "%.2f", totalInternacional) + "\n";
        reporte += "TOTAL:         " + (cantidadNacional + cantidadInternacional) + " reservas, "
                + (pasajerosNacional + pasajerosInternacional) + " pasajeros, S/ "
                + String.format(Locale.US, "%.2f", totalNacional + totalInternacional) + "\n";

        double comision;
        double totalGeneral = totalNacional + totalInternacional;
        if (totalGeneral > UMBRAL_COMISION_ALTA) {
            comision = totalGeneral * TASA_COMISION_ALTA;
        } else if (totalGeneral > UMBRAL_COMISION_MEDIA) {
            comision = totalGeneral * TASA_COMISION_MEDIA;
        } else {
            comision = totalGeneral * TASA_COMISION_BASE;
        }
        reporte += "Comision vendedores: S/ " + String.format(Locale.US, "%.2f", comision) + "\n";

        Map<String, Integer> pasajerosPorDestino = new TreeMap<>();
        for (Reserva reserva : reservas) {
            if (reserva.getEstado() == EstadoReserva.CONFIRMADA && reserva.getFechaReserva().getMonthValue() == mes
                    && reserva.getFechaReserva().getYear() == anio) {
                String destino = reserva.getPaquete().getDestino();
                if (pasajerosPorDestino.containsKey(destino)) {
                    pasajerosPorDestino.put(destino, pasajerosPorDestino.get(destino) + reserva.getPasajeros());
                } else {
                    pasajerosPorDestino.put(destino, reserva.getPasajeros());
                }
            }
        }
        String destinoMasVendido = "-";
        int maxPasajeros = 0;
        for (String destino : pasajerosPorDestino.keySet()) {
            if (pasajerosPorDestino.get(destino) > maxPasajeros) {
                maxPasajeros = pasajerosPorDestino.get(destino);
                destinoMasVendido = destino;
            }
        }
        reporte += "Destino mas vendido: " + destinoMasVendido
                + (maxPasajeros > 0 ? " (" + maxPasajeros + " pasajeros)" : "") + "\n";
        return reporte;
    }
}
