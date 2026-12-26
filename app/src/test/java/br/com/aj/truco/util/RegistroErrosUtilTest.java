package br.com.aj.truco.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class RegistroErrosUtilTest {

    @Test
    public void erroNovoVemPrimeiro_eSoOsUltimosFicam() {
        String registro = "";
        for (int i = 1; i <= RegistroErrosUtil.MAXIMO + 2; i++)
            registro = RegistroErrosUtil.acrescentar(registro, "erro" + i + "\nlinha");
        String[] erros = registro.split(RegistroErrosUtil.SEPARADOR);
        assertEquals(RegistroErrosUtil.MAXIMO, erros.length);
        assertEquals("erro12\nlinha", erros[0]);
        assertEquals("erro3\nlinha", erros[erros.length - 1]);
    }

    @Test
    public void erroMuitoLongo_eCortado() {
        String registro = RegistroErrosUtil.acrescentar("antigo", "x".repeat(9000));
        assertTrue(registro.length() < 5000);
        assertFalse(registro.startsWith("antigo"));
        assertTrue(registro.endsWith("antigo"));
    }
}
