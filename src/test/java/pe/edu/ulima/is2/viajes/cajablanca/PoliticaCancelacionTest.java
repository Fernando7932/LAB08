package pe.edu.ulima.is2.viajes.cajablanca;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pe.edu.ulima.is2.viajes.modelo.CategoriaCliente;
import pe.edu.ulima.is2.viajes.modelo.Cliente;
import pe.edu.ulima.is2.viajes.modelo.EstadoReserva;
import pe.edu.ulima.is2.viajes.modelo.PaqueteTuristico;
import pe.edu.ulima.is2.viajes.modelo.Reserva;
import pe.edu.ulima.is2.viajes.modelo.TipoDestino;
import pe.edu.ulima.is2.viajes.modelo.TipoDocumento;
import pe.edu.ulima.is2.viajes.servicio.PoliticaCancelacion;

import java.math.BigDecimal;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.assertEquals;

public class PoliticaCancelacionTest {

    private static final LocalDate FECHA_CANCELACION = LocalDate.of(2026, 6, 1);

    private PoliticaCancelacion politica;

    @BeforeEach
    void setUp() {
        politica = new PoliticaCancelacion();
    }

    private Reserva crearReserva(EstadoReserva estado, boolean seguro, CategoriaCliente categoria, long diasAntes) {
        Cliente cliente = new Cliente(
                TipoDocumento.DNI,
                "12345678",
                "Cliente Prueba",
                "cliente@correo.com",
                LocalDate.of(1995, 1, 1),
                categoria
        );
        PaqueteTuristico paquete = new PaqueteTuristico(
                "PKG-01",
                "Cusco",
                TipoDestino.NACIONAL,
                FECHA_CANCELACION.plusDays(diasAntes),
                5,
                new BigDecimal("1000.00"),
                10
        );
        Reserva reserva = new Reserva(
                cliente,
                paquete,
                1,
                seguro,
                new BigDecimal("1000.00"),
                FECHA_CANCELACION.minusDays(5)
        );
        if (estado == EstadoReserva.CONFIRMADA) {
            reserva.confirmar("AUT-001");
        } else if (estado == EstadoReserva.CANCELADA) {
            reserva.cancelar();
        }
        return reserva;
    }

    @Test
    @DisplayName("CB01: Reserva no confirmada retorna 0%")
    void testCB01() {
        Reserva reserva = crearReserva(EstadoReserva.PENDIENTE, false, CategoriaCliente.REGULAR, 10);
        assertEquals(0, politica.porcentajeReembolso(reserva, FECHA_CANCELACION));
    }

    @Test
    @DisplayName("CB02: Fecha de salida pasada (diasAntes < 0) retorna 0%")
    void testCB02() {
        Reserva reserva = crearReserva(EstadoReserva.CONFIRMADA, false, CategoriaCliente.REGULAR, -1);
        assertEquals(0, politica.porcentajeReembolso(reserva, FECHA_CANCELACION));
    }

    @Test
    @DisplayName("CB03: Reserva confirmada con seguro retorna 100%")
    void testCB03() {
        Reserva reserva = crearReserva(EstadoReserva.CONFIRMADA, true, CategoriaCliente.REGULAR, 5);
        assertEquals(100, politica.porcentajeReembolso(reserva, FECHA_CANCELACION));
    }

    @Test
    @DisplayName("CB04: Anticipación alta (>= 30 días) sin seguro retorna 90%")
    void testCB04() {
        Reserva reserva = crearReserva(EstadoReserva.CONFIRMADA, false, CategoriaCliente.REGULAR, 30);
        assertEquals(90, politica.porcentajeReembolso(reserva, FECHA_CANCELACION));
    }

    @Test
    @DisplayName("CB05: Anticipación media (>= 15 días) y cliente VIP retorna 75%")
    void testCB05() {
        Reserva reserva = crearReserva(EstadoReserva.CONFIRMADA, false, CategoriaCliente.VIP, 15);
        assertEquals(75, politica.porcentajeReembolso(reserva, FECHA_CANCELACION));
    }

    @Test
    @DisplayName("CB06: Anticipación media (>= 15 días) y cliente no VIP retorna 50%")
    void testCB06() {
        Reserva reserva = crearReserva(EstadoReserva.CONFIRMADA, false, CategoriaCliente.REGULAR, 15);
        assertEquals(50, politica.porcentajeReembolso(reserva, FECHA_CANCELACION));
    }

    @Test
    @DisplayName("CB07: Menos de 7 días de anticipación sin seguro retorna 0%")
    void testCB07() {
        Reserva reserva = crearReserva(EstadoReserva.CONFIRMADA, false, CategoriaCliente.VIP, 6);
        assertEquals(0, politica.porcentajeReembolso(reserva, FECHA_CANCELACION));
    }

    @Test
    @DisplayName("CB08: Anticipación mínima (>= 7 días) y cliente REGULAR retorna 0%")
    void testCB08() {
        Reserva reserva = crearReserva(EstadoReserva.CONFIRMADA, false, CategoriaCliente.REGULAR, 7);
        assertEquals(0, politica.porcentajeReembolso(reserva, FECHA_CANCELACION));
    }

    @Test
    @DisplayName("CB09: Anticipación mínima (>= 7 días) y cliente no REGULAR retorna 25%")
    void testCB09() {
        Reserva reserva = crearReserva(EstadoReserva.CONFIRMADA, false, CategoriaCliente.VIP, 7);
        assertEquals(25, politica.porcentajeReembolso(reserva, FECHA_CANCELACION));
    }

    @Test
    @DisplayName("D5 - Límite mismo día (diasAntes = 0) con seguro retorna 100%")
    void testLimiteMismoDiaConSeguro() {
        Reserva reserva = crearReserva(EstadoReserva.CONFIRMADA, true, CategoriaCliente.REGULAR, 0);
        assertEquals(100, politica.porcentajeReembolso(reserva, FECHA_CANCELACION));
    }
}
