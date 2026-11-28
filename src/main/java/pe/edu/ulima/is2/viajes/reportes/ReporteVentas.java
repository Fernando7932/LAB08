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
        List<Reserva> confirmadasDelMes = filtrarConfirmadasDelMes(reservas, mes, anio);
        ResumenDestino nacional = resumirPorDestino(confirmadasDelMes, TipoDestino.NACIONAL);
        ResumenDestino internacional = resumirPorDestino(confirmadasDelMes, TipoDestino.INTERNACIONAL);

        int totalReservas = nacional.cantidad + internacional.cantidad;
        int totalPasajeros = nacional.pasajeros + internacional.pasajeros;
        double totalGeneral = nacional.monto + internacional.monto;
        double comision = calcularComision(totalGeneral);

        StringBuilder reporte = new StringBuilder();
        reporte.append(String.format("REPORTE DE VENTAS %02d/%d%n", mes, anio));
        reporte.append("----------------------------------------\n");
        reporte.append(formatearLineaResumen("Nacional:     ", nacional.cantidad, nacional.pasajeros, nacional.monto));
        reporte.append(formatearLineaResumen("Internacional:", internacional.cantidad, internacional.pasajeros, internacional.monto));
        reporte.append(formatearLineaResumen("TOTAL:        ", totalReservas, totalPasajeros, totalGeneral));
        reporte.append("Comision vendedores: S/ ").append(formatearMoneda(comision)).append("\n");
        reporte.append("Destino mas vendido: ").append(obtenerDestinoMasVendido(confirmadasDelMes)).append("\n");
        return reporte.toString();
    }

    private List<Reserva> filtrarConfirmadasDelMes(List<Reserva> reservas, int mes, int anio) {
        return reservas.stream()
                .filter(r -> r.getEstado() == EstadoReserva.CONFIRMADA
                        && r.getFechaReserva().getMonthValue() == mes
                        && r.getFechaReserva().getYear() == anio)
                .toList();
    }

    private ResumenDestino resumirPorDestino(List<Reserva> reservas, TipoDestino tipoDestino) {
        double monto = 0;
        int cantidad = 0;
        int pasajeros = 0;
        for (Reserva reserva : reservas) {
            if (reserva.getPaquete().getTipoDestino() == tipoDestino) {
                monto += reserva.getMontoTotal().doubleValue();
                cantidad++;
                pasajeros += reserva.getPasajeros();
            }
        }
        return new ResumenDestino(cantidad, pasajeros, monto);
    }

    private double calcularComision(double totalGeneral) {
        if (totalGeneral > UMBRAL_COMISION_ALTA) {
            return totalGeneral * TASA_COMISION_ALTA;
        }
        if (totalGeneral > UMBRAL_COMISION_MEDIA) {
            return totalGeneral * TASA_COMISION_MEDIA;
        }
        return totalGeneral * TASA_COMISION_BASE;
    }

    private String obtenerDestinoMasVendido(List<Reserva> reservas) {
        Map<String, Integer> pasajerosPorDestino = new TreeMap<>();
        for (Reserva reserva : reservas) {
            pasajerosPorDestino.merge(reserva.getPaquete().getDestino(), reserva.getPasajeros(), Integer::sum);
        }
        String destinoMasVendido = "-";
        int maxPasajeros = 0;
        for (Map.Entry<String, Integer> entry : pasajerosPorDestino.entrySet()) {
            if (entry.getValue() > maxPasajeros) {
                maxPasajeros = entry.getValue();
                destinoMasVendido = entry.getKey();
            }
        }
        return destinoMasVendido + (maxPasajeros > 0 ? " (" + maxPasajeros + " pasajeros)" : "");
    }

    private String formatearLineaResumen(String etiqueta, int cantidad, int pasajeros, double monto) {
        return etiqueta + " " + cantidad + " reservas, " + pasajeros + " pasajeros, S/ "
                + formatearMoneda(monto) + "\n";
    }

    private String formatearMoneda(double monto) {
        return String.format(Locale.US, "%.2f", monto);
    }

    private record ResumenDestino(int cantidad, int pasajeros, double monto) {
    }
}
