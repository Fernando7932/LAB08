package pe.edu.ulima.is2.viajes.mutacion;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import pe.edu.ulima.is2.viajes.modelo.CategoriaCliente;
import pe.edu.ulima.is2.viajes.modelo.PaqueteTuristico;
import pe.edu.ulima.is2.viajes.modelo.TipoDestino;
import pe.edu.ulima.is2.viajes.servicio.CalculadoraPrecio;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Suite mejorada con valores límite derivados de P1-P8 para alcanzar >= 90 % de mutation score (Parte D3).
 */
class CalculadoraPrecioTest {

    private static final LocalDate TEMP_BAJA = LocalDate.of(2027, 5, 10);

    private final CalculadoraPrecio calculadora = new CalculadoraPrecio();

    private PaqueteTuristico paquete(TipoDestino tipo, LocalDate salida) {
        return new PaqueteTuristico("P-01", "Destino", tipo, salida, 5, new BigDecimal("1000.00"), 30);
    }

    // --- P1: Límites de pasajeros (1..20) ---

    @ParameterizedTest(name = "P1: {0} pasajeros lanza IllegalArgumentException")
    @ValueSource(ints = {0, 21})
    @DisplayName("P1: Pasajeros fuera de rango (0 y 21) lanzan IllegalArgumentException")
    void pasajerosFueraDeRango(int pasajeros) {
        assertThrows(IllegalArgumentException.class, () -> calculadora.calcular(
                paquete(TipoDestino.NACIONAL, TEMP_BAJA), pasajeros, CategoriaCliente.REGULAR, false));
    }

    @Test
    @DisplayName("P1/P2: Límite inferior (1 pasajero regular, temporada baja, sin seguro)")
    void unPasajeroRegularTemporadaBaja() {
        BigDecimal total = calculadora.calcular(
                paquete(TipoDestino.NACIONAL, TEMP_BAJA), 1, CategoriaCliente.REGULAR, false);
        assertEquals(new BigDecimal("1000.00"), total);
    }

    @Test
    @DisplayName("P1/P4: Límite superior (20 pasajeros regulares, 10 % descuento grupo)")
    void veintePasajerosRegular() {
        BigDecimal total = calculadora.calcular(
                paquete(TipoDestino.NACIONAL, TEMP_BAJA), 20, CategoriaCliente.REGULAR, false);
        assertEquals(new BigDecimal("18000.00"), total);
    }

    // --- P3: Temporada alta (diciembre, enero, febrero, julio) ---

    @ParameterizedTest(name = "P3: Mes {0} aplica recargo de 15 %")
    @ValueSource(ints = {12, 1, 2, 7})
    @DisplayName("P3: Los cuatro meses de temporada alta aplican recargo del 15 %")
    void temporadaAltaAplicaRecargo(int mes) {
        LocalDate salida = LocalDate.of(2027, mes, 10);
        BigDecimal total = calculadora.calcular(
                paquete(TipoDestino.NACIONAL, salida), 1, CategoriaCliente.REGULAR, false);
        assertEquals(new BigDecimal("1150.00"), total);
    }

    // --- P4: Límites de descuento por grupo (3 vs 4, 7 vs 8) ---

    @Test
    @DisplayName("P4: 3 pasajeros no reciben descuento por grupo (0 %)")
    void tresPasajerosSinDescuentoGrupo() {
        BigDecimal total = calculadora.calcular(
                paquete(TipoDestino.NACIONAL, TEMP_BAJA), 3, CategoriaCliente.REGULAR, false);
        assertEquals(new BigDecimal("3000.00"), total);
    }

    @Test
    @DisplayName("P4: 4 pasajeros reciben 5 % de descuento por grupo")
    void cuatroPasajerosDescuentoGrupoMediano() {
        BigDecimal total = calculadora.calcular(
                paquete(TipoDestino.NACIONAL, TEMP_BAJA), 4, CategoriaCliente.REGULAR, false);
        assertEquals(new BigDecimal("3800.00"), total);
    }

    @Test
    @DisplayName("P4: 7 pasajeros siguen en 5 % de descuento por grupo")
    void sietePasajerosDescuentoGrupoMediano() {
        BigDecimal total = calculadora.calcular(
                paquete(TipoDestino.NACIONAL, TEMP_BAJA), 7, CategoriaCliente.REGULAR, false);
        assertEquals(new BigDecimal("6650.00"), total);
    }

    @Test
    @DisplayName("P4: 8 pasajeros reciben 10 % de descuento por grupo")
    void ochoPasajerosDescuentoGrupoGrande() {
        BigDecimal total = calculadora.calcular(
                paquete(TipoDestino.NACIONAL, TEMP_BAJA), 8, CategoriaCliente.REGULAR, false);
        assertEquals(new BigDecimal("7200.00"), total);
    }

    // --- P5 y P6: Descuento por categoría + suma + tope 15 % ---

    @Test
    @DisplayName("P5/P6: Grupo mediano (5 %) + FRECUENTE (3 %) = 8 %")
    void grupoMedianoFrecuente() {
        BigDecimal total = calculadora.calcular(
                paquete(TipoDestino.NACIONAL, TEMP_BAJA), 4, CategoriaCliente.FRECUENTE, false);
        assertEquals(new BigDecimal("3680.00"), total);
    }

    @Test
    @DisplayName("P5/P6: Grupo mediano (5 %) + VIP (7 %) = 12 %")
    void grupoMedianoVip() {
        BigDecimal total = calculadora.calcular(
                paquete(TipoDestino.NACIONAL, TEMP_BAJA), 4, CategoriaCliente.VIP, false);
        assertEquals(new BigDecimal("3520.00"), total);
    }

    @Test
    @DisplayName("P6: Grupo grande (10 %) + VIP (7 %) se topa en 15 %")
    void grupoGrandeVipTopeMaximo() {
        BigDecimal total = calculadora.calcular(
                paquete(TipoDestino.NACIONAL, TEMP_BAJA), 8, CategoriaCliente.VIP, false);
        assertEquals(new BigDecimal("6800.00"), total);
    }

    // --- P7 y P8: Seguro nacional/internacional sin descuento + redondeo HALF_UP ---

    @Test
    @DisplayName("P7: Seguro nacional suma S/ 35.00 por pasajero sin descuento")
    void seguroNacional() {
        BigDecimal total = calculadora.calcular(
                paquete(TipoDestino.NACIONAL, TEMP_BAJA), 2, CategoriaCliente.REGULAR, true);
        assertEquals(new BigDecimal("2070.00"), total);
    }

    @Test
    @DisplayName("P3/P5/P7: Temporada alta + VIP (7 %) + seguro internacional (S/ 60.00 por pasajero)")
    void temporadaAltaVipSeguroInternacional() {
        // 2 * 1000 = 2000; +15% = 2300; -7% = 2139.00; + 2*60 = 2259.00
        BigDecimal total = calculadora.calcular(
                paquete(TipoDestino.INTERNACIONAL, LocalDate.of(2027, 1, 15)),
                2, CategoriaCliente.VIP, true);
        assertEquals(new BigDecimal("2259.00"), total);
    }

    @Test
    @DisplayName("P8: Redondeo HALF_UP a 2 decimales")
    void redondeoDosDecimales() {
        PaqueteTuristico paqueteCentimos = new PaqueteTuristico(
                "P-02", "Lima", TipoDestino.NACIONAL, TEMP_BAJA, 2, new BigDecimal("100.01"), 10);
        // 100.01 * 0.93 = 93.0093 -> 93.01
        BigDecimal total = calculadora.calcular(paqueteCentimos, 1, CategoriaCliente.VIP, false);
        assertEquals(new BigDecimal("93.01"), total);
    }
}
