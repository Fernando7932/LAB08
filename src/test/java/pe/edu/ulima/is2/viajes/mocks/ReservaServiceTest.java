package pe.edu.ulima.is2.viajes.mocks;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pe.edu.ulima.is2.viajes.integracion.Notificador;
import pe.edu.ulima.is2.viajes.integracion.PasarelaPago;
import pe.edu.ulima.is2.viajes.integracion.ResultadoPago;
import pe.edu.ulima.is2.viajes.modelo.CategoriaCliente;
import pe.edu.ulima.is2.viajes.modelo.Cliente;
import pe.edu.ulima.is2.viajes.modelo.EstadoReserva;
import pe.edu.ulima.is2.viajes.modelo.PaqueteTuristico;
import pe.edu.ulima.is2.viajes.modelo.Reserva;
import pe.edu.ulima.is2.viajes.modelo.TipoDestino;
import pe.edu.ulima.is2.viajes.modelo.TipoDocumento;
import pe.edu.ulima.is2.viajes.repositorio.ClienteRepository;
import pe.edu.ulima.is2.viajes.repositorio.PaqueteRepository;
import pe.edu.ulima.is2.viajes.repositorio.ReservaRepository;
import pe.edu.ulima.is2.viajes.servicio.CalculadoraPrecio;
import pe.edu.ulima.is2.viajes.servicio.PagoRechazadoException;
import pe.edu.ulima.is2.viajes.servicio.PoliticaCancelacion;
import pe.edu.ulima.is2.viajes.servicio.ReservaException;
import pe.edu.ulima.is2.viajes.servicio.ReservaService;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

/**
 * Pruebas unitarias de ReservaService aislando TODAS sus dependencias con stubs de Mockito (Parte C).
 * El caso MK01 es un ejemplo resuelto: úselo como modelo para el resto.
 *
 * Solo se programan respuestas (when/thenReturn, thenAnswer, thenThrow, doThrow) y se verifica el
 * RESULTADO observable: valor devuelto, excepción lanzada y estado de los objetos.
 */
@ExtendWith(MockitoExtension.class)
class ReservaServiceTest {

    private static final LocalDate HOY = LocalDate.of(2026, 11, 27);

    @Mock private ClienteRepository clienteRepository;
    @Mock private PaqueteRepository paqueteRepository;
    @Mock private ReservaRepository reservaRepository;
    @Mock private CalculadoraPrecio calculadoraPrecio;
    @Mock private PoliticaCancelacion politicaCancelacion;
    @Mock private PasarelaPago pasarelaPago;
    @Mock private Notificador notificador;

    private ReservaService service;
    private Cliente cliente;
    private PaqueteTuristico paquete;

    @BeforeEach
    void setUp() {
        Clock reloj = Clock.fixed(HOY.atStartOfDay(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        service = new ReservaService(clienteRepository, paqueteRepository, reservaRepository, calculadoraPrecio,
                politicaCancelacion, pasarelaPago, notificador, reloj);
        cliente = new Cliente(TipoDocumento.DNI, "45678912", "Ana Torres", "ana@correo.pe",
                LocalDate.of(1990, 5, 12), CategoriaCliente.FRECUENTE);
        paquete = new PaqueteTuristico("CUS-01", "Cusco", TipoDestino.NACIONAL, HOY.plusDays(40), 4,
                new BigDecimal("1450.00"), 10);
    }

    @Test
    @DisplayName("MK01 - Reserva exitosa: cobra el monto calculado, confirma la reserva y notifica")
    void reservaExitosa() {
        // Arrange: se programa (stubbing) la respuesta de cada dependencia
        when(clienteRepository.buscarPorDocumento(TipoDocumento.DNI, "45678912")).thenReturn(Optional.of(cliente));
        when(paqueteRepository.buscarPorCodigo("CUS-01")).thenReturn(Optional.of(paquete));
        when(calculadoraPrecio.calcular(paquete, 2, CategoriaCliente.FRECUENTE, false))
                .thenReturn(new BigDecimal("2813.00"));
        when(pasarelaPago.cobrar("4111111111111111", new BigDecimal("2813.00")))
                .thenReturn(ResultadoPago.aprobado("AUT123"));
        when(reservaRepository.guardar(any(Reserva.class))).thenAnswer(inv -> {
            Reserva guardada = inv.getArgument(0);   // el stub simula que la BD asigna el id
            guardada.setId(1L);
            return guardada;
        });

        // Act
        Reserva reserva = service.reservar(TipoDocumento.DNI, "45678912", "CUS-01", 2, false, "4111111111111111");

        // Assert: resultado y estado observable
        assertEquals(1L, reserva.getId());                       // pasó por reservaRepository.guardar
        assertEquals(EstadoReserva.CONFIRMADA, reserva.getEstado());
        assertEquals("AUT123", reserva.getCodigoAutorizacion());  // viene del stub de la pasarela
        assertEquals(new BigDecimal("2813.00"), reserva.getMontoTotal());
        assertEquals(HOY, reserva.getFechaReserva());             // viene del reloj fijo
        assertEquals(8, paquete.getCuposDisponibles());           // 10 - 2 pasajeros
    }

    /** Crea una reserva confirmada de prueba sobre un paquete con cupos reducidos. */
    private Reserva crearReservaConfirmada(long id, BigDecimal montoTotal, int pasajeros) {
        paquete.reservarCupos(pasajeros); // 10 -> 10 - pasajeros
        Reserva reserva = new Reserva(cliente, paquete, pasajeros, false, montoTotal, HOY.minusDays(5));
        reserva.setId(id);
        reserva.confirmar("AUT123");
        return reserva;
    }

    @Test
    @DisplayName("MK02 - RN1: Cliente no registrado lanza ReservaException")
    void reservarClienteNoRegistrado() {
        when(clienteRepository.buscarPorDocumento(TipoDocumento.DNI, "99999999")).thenReturn(Optional.empty());

        assertThrows(ReservaException.class, () ->
                service.reservar(TipoDocumento.DNI, "99999999", "CUS-01", 2, false, "4111111111111111"));
    }

    @Test
    @DisplayName("MK03 - RN2: Paquete inexistente lanza ReservaException")
    void reservarPaqueteInexistente() {
        when(clienteRepository.buscarPorDocumento(TipoDocumento.DNI, "45678912")).thenReturn(Optional.of(cliente));
        when(paqueteRepository.buscarPorCodigo("NO-EXISTE")).thenReturn(Optional.empty());

        assertThrows(ReservaException.class, () ->
                service.reservar(TipoDocumento.DNI, "45678912", "NO-EXISTE", 2, false, "4111111111111111"));
    }

    @Test
    @DisplayName("MK04 - RN3: Paquete con fecha de salida hoy (no posterior) lanza ReservaException")
    void reservarPaqueteFechaNoPosterior() {
        PaqueteTuristico paqueteHoy = new PaqueteTuristico("CUS-HOY", "Cusco", TipoDestino.NACIONAL, HOY, 4,
                new BigDecimal("1450.00"), 10);
        when(clienteRepository.buscarPorDocumento(TipoDocumento.DNI, "45678912")).thenReturn(Optional.of(cliente));
        when(paqueteRepository.buscarPorCodigo("CUS-HOY")).thenReturn(Optional.of(paqueteHoy));

        assertThrows(ReservaException.class, () ->
                service.reservar(TipoDocumento.DNI, "45678912", "CUS-HOY", 2, false, "4111111111111111"));
    }

    @Test
    @DisplayName("MK05 - RN4: Cupos insuficientes lanza ReservaException y no descuenta cupos")
    void reservarSinCuposSuficientes() {
        when(clienteRepository.buscarPorDocumento(TipoDocumento.DNI, "45678912")).thenReturn(Optional.of(cliente));
        when(paqueteRepository.buscarPorCodigo("CUS-01")).thenReturn(Optional.of(paquete));

        assertThrows(ReservaException.class, () ->
                service.reservar(TipoDocumento.DNI, "45678912", "CUS-01", 11, false, "4111111111111111"));
        assertEquals(10, paquete.getCuposDisponibles());
    }

    @Test
    @DisplayName("MK06 - RN6: Pasarela rechaza el cobro lanza PagoRechazadoException y no descuenta cupos")
    void reservarPagoRechazado() {
        when(clienteRepository.buscarPorDocumento(TipoDocumento.DNI, "45678912")).thenReturn(Optional.of(cliente));
        when(paqueteRepository.buscarPorCodigo("CUS-01")).thenReturn(Optional.of(paquete));
        when(calculadoraPrecio.calcular(eq(paquete), anyInt(), eq(CategoriaCliente.FRECUENTE), anyBoolean()))
                .thenReturn(new BigDecimal("2813.00"));
        when(pasarelaPago.cobrar("4111111111111111", new BigDecimal("2813.00")))
                .thenReturn(ResultadoPago.rechazado("Fondos insuficientes"));

        PagoRechazadoException ex = assertThrows(PagoRechazadoException.class, () ->
                service.reservar(TipoDocumento.DNI, "45678912", "CUS-01", 2, false, "4111111111111111"));
        assertTrue(ex.getMessage().contains("Fondos insuficientes"));
        assertEquals(10, paquete.getCuposDisponibles());
    }

    @Test
    @DisplayName("MK07 - RN8: Fallo en notificador al reservar igual devuelve la reserva confirmada")
    void reservarConFalloEnNotificador() {
        when(clienteRepository.buscarPorDocumento(TipoDocumento.DNI, "45678912")).thenReturn(Optional.of(cliente));
        when(paqueteRepository.buscarPorCodigo("CUS-01")).thenReturn(Optional.of(paquete));
        when(calculadoraPrecio.calcular(paquete, 2, CategoriaCliente.FRECUENTE, true))
                .thenReturn(new BigDecimal("2883.00"));
        when(pasarelaPago.cobrar("4111111111111111", new BigDecimal("2883.00")))
                .thenReturn(ResultadoPago.aprobado("AUT456"));
        when(reservaRepository.guardar(any(Reserva.class))).thenAnswer(inv -> {
            Reserva guardada = inv.getArgument(0);
            guardada.setId(2L);
            return guardada;
        });
        doThrow(new RuntimeException("SMTP caído")).when(notificador).enviarConfirmacion(any(Reserva.class));

        Reserva reserva = service.reservar(TipoDocumento.DNI, "45678912", "CUS-01", 2, true, "4111111111111111");

        assertEquals(EstadoReserva.CONFIRMADA, reserva.getEstado());
        assertTrue(reserva.isSeguroCancelacion());
        assertEquals(8, paquete.getCuposDisponibles());
    }

    @Test
    @DisplayName("MK08 - RN9: Cancelar reserva inexistente lanza ReservaException")
    void cancelarReservaInexistente() {
        when(reservaRepository.buscarPorId(99L)).thenReturn(Optional.empty());

        assertThrows(ReservaException.class, () -> service.cancelar(99L));
    }

    @Test
    @DisplayName("MK09 - RN9: Cancelar reserva no confirmada lanza ReservaException")
    void cancelarReservaNoConfirmada() {
        Reserva pendiente = new Reserva(cliente, paquete, 2, false, new BigDecimal("1000.00"), HOY);
        pendiente.setId(3L);
        when(reservaRepository.buscarPorId(3L)).thenReturn(Optional.of(pendiente));

        assertThrows(ReservaException.class, () -> service.cancelar(3L));
    }

    @Test
    @DisplayName("MK10 - RN10, RN11, RN13: Cancelación exitosa con reembolso > 0 calcula redondeo, cancela y libera cupos")
    void cancelarReservaConReembolso() {
        Reserva reserva = crearReservaConfirmada(4L, new BigDecimal("1000.33"), 2);
        when(reservaRepository.buscarPorId(4L)).thenReturn(Optional.of(reserva));
        when(politicaCancelacion.porcentajeReembolso(reserva, HOY)).thenReturn(75);
        when(pasarelaPago.reembolsar("AUT123", new BigDecimal("750.25")))
                .thenReturn(ResultadoPago.aprobado("REM001"));

        BigDecimal reembolso = service.cancelar(4L);

        assertEquals(new BigDecimal("750.25"), reembolso);
        assertEquals(EstadoReserva.CANCELADA, reserva.getEstado());
        assertEquals(10, paquete.getCuposDisponibles());
    }

    @Test
    @Tag("defecto")
    @DisplayName("MK11 - RN11 (DEFECTO): Reembolso 0 no debe recurrir a la pasarela aunque no esté disponible")
    void cancelarSinReembolsoNoUsaPasarela() {
        Reserva reserva = crearReservaConfirmada(5L, new BigDecimal("1000.00"), 2);
        when(reservaRepository.buscarPorId(5L)).thenReturn(Optional.of(reserva));
        when(politicaCancelacion.porcentajeReembolso(reserva, HOY)).thenReturn(0);
        when(pasarelaPago.reembolsar(eq("AUT123"), any(BigDecimal.class)))
                .thenThrow(new RuntimeException("Pasarela no disponible"));

        BigDecimal reembolso = service.cancelar(5L);

        assertEquals(new BigDecimal("0.00"), reembolso);
        assertEquals(EstadoReserva.CANCELADA, reserva.getEstado());
        assertEquals(10, paquete.getCuposDisponibles());
    }

    @Test
    @DisplayName("MK12 - RN12: Pasarela rechaza el reembolso lanza PagoRechazadoException y no libera cupos")
    void cancelarReembolsoRechazado() {
        Reserva reserva = crearReservaConfirmada(6L, new BigDecimal("1000.00"), 2);
        when(reservaRepository.buscarPorId(6L)).thenReturn(Optional.of(reserva));
        when(politicaCancelacion.porcentajeReembolso(reserva, HOY)).thenReturn(50);
        when(pasarelaPago.reembolsar("AUT123", new BigDecimal("500.00")))
                .thenReturn(ResultadoPago.rechazado("Cuenta cerrada"));

        assertThrows(PagoRechazadoException.class, () -> service.cancelar(6L));
        assertEquals(EstadoReserva.CONFIRMADA, reserva.getEstado());
        assertEquals(8, paquete.getCuposDisponibles());
    }

    @Test
    @DisplayName("MK13 - RN13: Fallo en notificador al cancelar igual cancela la reserva y devuelve reembolso")
    void cancelarConFalloEnNotificador() {
        Reserva reserva = crearReservaConfirmada(7L, new BigDecimal("1000.00"), 2);
        when(reservaRepository.buscarPorId(7L)).thenReturn(Optional.of(reserva));
        when(politicaCancelacion.porcentajeReembolso(reserva, HOY)).thenReturn(50);
        when(pasarelaPago.reembolsar("AUT123", new BigDecimal("500.00")))
                .thenReturn(ResultadoPago.aprobado("REM002"));
        doThrow(new RuntimeException("SMS caído"))
                .when(notificador).enviarCancelacion(eq(reserva), eq(new BigDecimal("500.00")));

        BigDecimal reembolso = service.cancelar(7L);

        assertEquals(new BigDecimal("500.00"), reembolso);
        assertEquals(EstadoReserva.CANCELADA, reserva.getEstado());
        assertEquals(10, paquete.getCuposDisponibles());
    }

    @Test
    @DisplayName("D5 - Reservar persiste los cupos descontados en paqueteRepository")
    void reservarPersisteCuposEnRepositorio() {
        int[] cuposGuardados = {-1};
        when(clienteRepository.buscarPorDocumento(TipoDocumento.DNI, "45678912")).thenReturn(Optional.of(cliente));
        when(paqueteRepository.buscarPorCodigo("CUS-01")).thenReturn(Optional.of(paquete));
        when(calculadoraPrecio.calcular(paquete, 2, CategoriaCliente.FRECUENTE, false))
                .thenReturn(new BigDecimal("2813.00"));
        when(pasarelaPago.cobrar("4111111111111111", new BigDecimal("2813.00")))
                .thenReturn(ResultadoPago.aprobado("AUT123"));
        doAnswer(inv -> {
            PaqueteTuristico p = inv.getArgument(0);
            cuposGuardados[0] = p.getCuposDisponibles();
            return null;
        }).when(paqueteRepository).guardar(paquete);
        when(reservaRepository.guardar(any(Reserva.class))).thenAnswer(inv -> {
            Reserva r = inv.getArgument(0);
            r.setId(8L);
            return r;
        });

        service.reservar(TipoDocumento.DNI, "45678912", "CUS-01", 2, false, "4111111111111111");

        assertEquals(8, cuposGuardados[0]);
    }

    @Test
    @DisplayName("D5 - Cancelar persiste los cupos liberados en paqueteRepository")
    void cancelarPersisteCuposEnRepositorio() {
        Reserva reserva = crearReservaConfirmada(9L, new BigDecimal("1000.00"), 2);
        int[] cuposGuardados = {-1};
        when(reservaRepository.buscarPorId(9L)).thenReturn(Optional.of(reserva));
        when(politicaCancelacion.porcentajeReembolso(reserva, HOY)).thenReturn(50);
        when(pasarelaPago.reembolsar("AUT123", new BigDecimal("500.00")))
                .thenReturn(ResultadoPago.aprobado("REM003"));
        doAnswer(inv -> {
            PaqueteTuristico p = inv.getArgument(0);
            cuposGuardados[0] = p.getCuposDisponibles();
            return null;
        }).when(paqueteRepository).guardar(paquete);

        service.cancelar(9L);

        assertEquals(10, cuposGuardados[0]);
    }
}
