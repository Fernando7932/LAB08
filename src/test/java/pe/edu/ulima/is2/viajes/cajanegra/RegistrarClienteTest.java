package pe.edu.ulima.is2.viajes.cajanegra;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import pe.edu.ulima.is2.viajes.modelo.CategoriaCliente;
import pe.edu.ulima.is2.viajes.modelo.Cliente;
import pe.edu.ulima.is2.viajes.modelo.TipoDocumento;
import pe.edu.ulima.is2.viajes.repositorio.ClienteRepositoryEnMemoria;
import pe.edu.ulima.is2.viajes.servicio.RegistroClienteService;
import pe.edu.ulima.is2.viajes.servicio.ValidacionException;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas de caja negra (partición equivalente + valores límite) para RegistroClienteService (Parte B4).
 *
 * Estrategia aplicada:
 * 1. Reloj fijo (HOY = 2026-11-27) y repositorio en memoria para que las pruebas de edad y unicidad
 *    sean deterministas y aisladas en cada @Test.
 * 2. Casos válidos (CN01-CN03): empaquetan la mayor cantidad posible de clases válidas (V1-V15)
 *    junto con los valores límite válidos y verifican las transformaciones (trim, mayúsculas/minúsculas).
 * 3. Casos inválidos (CN04-CN31): cada caso aísla UNA sola clase inválida (NV1-NV27) manteniendo
 *    los otros 4 parámetros válidos, y verifica tanto getCampo() como que no se guarde nada.
 */
class RegistrarClienteTest {

    private static final LocalDate HOY = LocalDate.of(2026, 11, 27);

    private ClienteRepositoryEnMemoria repositorio;
    private RegistroClienteService service;

    @BeforeEach
    void setUp() {
        repositorio = new ClienteRepositoryEnMemoria();
        Clock relojFijo = Clock.fixed(HOY.atStartOfDay(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        service = new RegistroClienteService(repositorio, relojFijo);
    }

    // =========================================================================
    // 1. CASOS VÁLIDOS (empaquetando clases V1-V15 + valores límite)
    // =========================================================================

    @Test
    @DisplayName("CN01 - Válido DNI: trim, tildes/ñ/ü, correo a minúsculas y límite exacto de 18 años hoy")
    void registrarDniValidoConLimiteEdad() {
        // Cubre: V1, V2, V4, V5, V7, V8, V9, V10, V11, V12, V13, V14, V15
        Cliente registrado = service.registrar(
                "DNI",
                " 12345678 ",
                " José Ñandú Güemes ",
                "JOSE@Ulima.Edu.Pe",
                "2008-11-27" // Cumple exactamente 18 años en HOY (2026-11-27)
        );

        assertEquals(TipoDocumento.DNI, registrado.getTipoDocumento());
        assertEquals("12345678", registrado.getNumeroDocumento());
        assertEquals("José Ñandú Güemes", registrado.getNombres());
        assertEquals("jose@ulima.edu.pe", registrado.getEmail());
        assertEquals(LocalDate.of(2008, 11, 27), registrado.getFechaNacimiento());
        assertEquals(CategoriaCliente.REGULAR, registrado.getCategoria());
        assertEquals(1, repositorio.listar().size());
    }

    @Test
    @DisplayName("CN02 - Válido Pasaporte: case-insensitive en tipo, trim + mayúsculas en doc, límites inf (6 y 2) y bisiesto")
    void registrarPasaporteValidoLimitesInferiores() {
        // Cubre: V3, V6 y límites inferiores (pasaporte 6 chars, nombres 2 chars, 29-feb bisiesto)
        Cliente registrado = service.registrar(
                "pasaporte",
                " ab12c3 ",
                "Lu",
                "lu@mail.com",
                "2000-02-29"
        );

        assertEquals(TipoDocumento.PASAPORTE, registrado.getTipoDocumento());
        assertEquals("AB12C3", registrado.getNumeroDocumento());
        assertEquals("Lu", registrado.getNombres());
        assertEquals(1, repositorio.listar().size());
    }

    @Test
    @DisplayName("CN03 - Válido Pasaporte: límites superiores (12 chars en pasaporte, 60 chars en nombres)")
    void registrarPasaporteLimitesSuperiores() {
        String nombres60 = "A".repeat(60);

        Cliente registrado = service.registrar(
                "PASAPORTE",
                "A1B2C3D4E5F6",
                nombres60,
                "a@b.pe",
                "1990-01-01"
        );

        assertEquals("A1B2C3D4E5F6", registrado.getNumeroDocumento());
        assertEquals(60, registrado.getNombres().length());
        assertEquals(1, repositorio.listar().size());
    }

    // =========================================================================
    // 2. CASOS INVÁLIDOS AISLADOS (1 clase inválida NV por caso)
    // =========================================================================

    @ParameterizedTest(name = "{0} -> campo={6}")
    @DisplayName("CN04-CN14, CN17-CN31 - Casos inválidos parametrizados (una sola clase inválida por caso)")
    @CsvSource(nullValues = "NULL", textBlock = """
            # ID,   tipoDoc,   numDoc,         nombres,                                                          email,              fechaNac,    campoEsperado
            CN04,   NULL,      12345678,       Ana Torres,                                                       ana@correo.com,     2000-05-10,  tipoDocumento
            CN05,   '   ',     12345678,       Ana Torres,                                                       ana@correo.com,     2000-05-10,  tipoDocumento
            CN06,   CE,        12345678,       Ana Torres,                                                       ana@correo.com,     2000-05-10,  tipoDocumento
            CN07,   DNI,       NULL,           Ana Torres,                                                       ana@correo.com,     2000-05-10,  numeroDocumento
            CN08,   DNI,       '   ',          Ana Torres,                                                       ana@correo.com,     2000-05-10,  numeroDocumento
            CN09,   DNI,       1234567,        Ana Torres,                                                       ana@correo.com,     2000-05-10,  numeroDocumento
            CN10,   DNI,       123456789,      Ana Torres,                                                       ana@correo.com,     2000-05-10,  numeroDocumento
            CN11,   DNI,       1234567A,       Ana Torres,                                                       ana@correo.com,     2000-05-10,  numeroDocumento
            CN12,   PASAPORTE, AB123,          Ana Torres,                                                       ana@correo.com,     2000-05-10,  numeroDocumento
            CN13,   PASAPORTE, AB12345678901,  Ana Torres,                                                       ana@correo.com,     2000-05-10,  numeroDocumento
            CN14,   PASAPORTE, ÁB-123,         Ana Torres,                                                       ana@correo.com,     2000-05-10,  numeroDocumento
            CN17,   DNI,       12345678,       NULL,                                                             ana@correo.com,     2000-05-10,  nombres
            CN18,   DNI,       12345678,       '   ',                                                            ana@correo.com,     2000-05-10,  nombres
            CN19,   DNI,       12345678,       ' A ',                                                            ana@correo.com,     2000-05-10,  nombres
            CN20,   DNI,       12345678,       AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA,    ana@correo.com,     2000-05-10,  nombres
            CN21,   DNI,       12345678,       Ana 123,                                                          ana@correo.com,     2000-05-10,  nombres
            CN22,   DNI,       12345678,       Ana Torres,                                                       NULL,               2000-05-10,  email
            CN23,   DNI,       12345678,       Ana Torres,                                                       '   ',              2000-05-10,  email
            CN24,   DNI,       12345678,       Ana Torres,                                                       anacorreo.com,      2000-05-10,  email
            CN25,   DNI,       12345678,       Ana Torres,                                                       ana@localhost,      2000-05-10,  email
            CN26,   DNI,       12345678,       Ana Torres,                                                       ana @correo.com,    2000-05-10,  email
            CN27,   DNI,       12345678,       Ana Torres,                                                       ana@correo.com,     NULL,        fechaNacimiento
            CN28,   DNI,       12345678,       Ana Torres,                                                       ana@correo.com,     '   ',       fechaNacimiento
            CN29,   DNI,       12345678,       Ana Torres,                                                       ana@correo.com,     10/05/2000,  fechaNacimiento
            CN30,   DNI,       12345678,       Ana Torres,                                                       ana@correo.com,     2001-02-29,  fechaNacimiento
            CN31,   DNI,       12345678,       Ana Torres,                                                       ana@correo.com,     2008-11-28,  fechaNacimiento
            """)
    void registrarDatoInvalido(String id, String tipoDoc, String numDoc, String nombres,
                               String email, String fechaNac, String campoEsperado) {
        ValidacionException ex = assertThrows(ValidacionException.class,
                () -> service.registrar(tipoDoc, numDoc, nombres, email, fechaNac));

        assertEquals(campoEsperado, ex.getCampo());
        // Regla de negocio: si falla la validación, no se guarda nada en el repositorio
        assertTrue(repositorio.listar().isEmpty());
    }

    // =========================================================================
    // 3. CASOS DE UNICIDAD (R3 — requieren estado previo en el repositorio)
    // =========================================================================

    @Test
    @DisplayName("CN15 - NV12: DNI duplicado lanza ValidacionException y no guarda")
    void registrarDniDuplicado() {
        service.registrar("DNI", "12345678", "Ana Torres", "ana@correo.com", "2000-05-10");

        ValidacionException ex = assertThrows(ValidacionException.class,
                () -> service.registrar("DNI", "12345678", "Luis Soto", "luis@correo.com", "1998-03-15"));

        assertEquals("numeroDocumento", ex.getCampo());
        assertEquals(1, repositorio.listar().size());
    }

    @Test
    @Tag("defecto")
    @DisplayName("CN16 - NV12 (DEFECTO): Pasaporte duplicado en minúsculas debe rechazarse")
    void registrarPasaporteDuplicadoIgnorandoMayusculas() {
        service.registrar("PASAPORTE", "AB12C3", "Ana Torres", "ana@correo.com", "2000-05-10");

        // Según R3, en pasaportes la comparación no distingue mayúsculas/minúsculas.
        // RegistroClienteService normaliza a mayúsculas DESPUÉS de buscar en el repositorio,
        // por lo que permite el duplicado en lugar de lanzar ValidacionException.
        ValidacionException ex = assertThrows(ValidacionException.class,
                () -> service.registrar("PASAPORTE", "ab12c3", "Luis Soto", "luis@correo.com", "1998-03-15"));

        assertEquals("numeroDocumento", ex.getCampo());
        assertEquals(1, repositorio.listar().size());
    }
}
