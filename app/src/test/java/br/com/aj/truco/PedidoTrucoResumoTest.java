package br.com.aj.truco;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import br.com.aj.truco.classe.PedidoTrucoResumo;

///Resumo dos pedidos de truco/seis/nove/doze por jogador
public class PedidoTrucoResumoTest {

    @Test
    public void semPedidos() {
        assertFalse(new PedidoTrucoResumo().temPedidos());
    }

    @Test
    public void comUmPedidoDeDoze() {
        PedidoTrucoResumo resumo = new PedidoTrucoResumo();
        resumo.Doze = 1;
        assertTrue(resumo.temPedidos());
    }
}
