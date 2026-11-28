package pe.edu.ulima.is2.viajes.servicio;

import pe.edu.ulima.is2.viajes.modelo.CategoriaCliente;
import pe.edu.ulima.is2.viajes.modelo.EstadoReserva;
import pe.edu.ulima.is2.viajes.modelo.Reserva;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** Determina qué porcentaje del monto pagado se devuelve al cancelar una reserva. */
public class PoliticaCancelacion {

    static final int DIAS_ANTICIPACION_ALTA = 30;
    static final int DIAS_ANTICIPACION_MEDIA = 15;
    static final int DIAS_ANTICIPACION_MINIMA = 7;

    /**
     * @param reserva          reserva que se desea cancelar
     * @param fechaCancelacion día en que el cliente solicita la cancelación
     * @return porcentaje a reembolsar (0 a 100)
     */
    public int porcentajeReembolso(Reserva reserva, LocalDate fechaCancelacion) {

        if (reserva.getEstado() != EstadoReserva.CONFIRMADA) { // Nodo 1: Validar si el estado de la reserva no está confirmado
            return 0; // Nodo 2: Retornar 0% reembolso (reserva no confirmada)
        }

        long diasAntes = ChronoUnit.DAYS.between(fechaCancelacion, reserva.getPaquete().getFechaSalida());
        if (diasAntes < 0) { // Nodo 3: Validar si la fecha de salida ya pasó (días antes < 0)
            return 0; // Nodo 4: Retornar 0% reembolso (viaje ya iniciado o pasado)
        }
        if (reserva.isSeguroCancelacion()) { // Nodo 5: Validar si la reserva tiene seguro de cancelación
            return 100; // Nodo 6: Retornar 100% reembolso (tiene seguro)
        }

        CategoriaCliente categoria = reserva.getCliente().getCategoria();
        if (diasAntes >= DIAS_ANTICIPACION_ALTA) { // Nodo 7: Obtener categoría y validar si tiene >= 30 días de anticipación
            return 90; // Nodo 8: Retornar 90% reembolso (anticipación alta)
        }
        if (diasAntes >= DIAS_ANTICIPACION_MEDIA) { // Nodo 9: Validar si tiene >= 15 días de anticipación
            if (categoria == CategoriaCliente.VIP) { // Nodo 10: Validar si el cliente es VIP
                return 75; // Nodo 11: Retornar 75% reembolso (anticipación media y cliente VIP)
            }
            return 50; // Nodo 12: Retornar 50% reembolso (anticipación media y cliente no VIP)
        }
        if (diasAntes >= DIAS_ANTICIPACION_MINIMA && categoria != CategoriaCliente.REGULAR) { // Nodo 13: Validar si tiene >= 7 días de anticipación | Nodo 14: Validar si el cliente no es REGULAR
            return 25; // Nodo 15: Retornar 25% reembolso (anticipación mínima y cliente no regular)
        }
        return 0; // Nodo 16: Retornar 0% reembolso (no cumple condiciones de reembolso)
        // Nodo 17 (Virtual): Fin del método (donde convergen todos los return)

    }
}
