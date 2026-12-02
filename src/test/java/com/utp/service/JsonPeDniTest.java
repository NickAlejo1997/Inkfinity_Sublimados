package com.utp.service;

import junit.framework.TestCase;

import java.io.IOException;

public class JsonPeDniTest extends TestCase {
    private static final String DNI_PRUEBA = "00000000";
    private static final String RESPUESTA = """
            {"success":true,"data":{"numero":"00000000","nombres":"ANA MARÍA",
            "apellido_paterno":"PÉREZ","apellido_materno":"LEÓN","direccion":"CAMPO DE PRUEBA"}}
            """;

    public void testExtraeNombresYCombinaApellidos() throws IOException {
        JsonPeDni.Identidad identidad = JsonPeDni.interpretar(DNI_PRUEBA, RESPUESTA);
        assertEquals("ANA MARÍA", identidad.nombres());
        assertEquals("PÉREZ LEÓN", identidad.apellidos());
    }

    public void testConsultaSinResultado() throws IOException {
        assertNull(JsonPeDni.interpretar(DNI_PRUEBA, "{\"success\":false}"));
    }

    public void testRespuestaConNumeroDistinto() {
        try {
            JsonPeDni.interpretar("00000001", RESPUESTA);
            fail("No se deben devolver nombres de otro DNI");
        } catch (IOException esperada) {
            assertEquals("Respuesta de identidad incompleta", esperada.getMessage());
        }
    }
}
