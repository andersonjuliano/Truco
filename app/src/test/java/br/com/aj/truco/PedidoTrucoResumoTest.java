package br.com.aj.truco;

import static org.junit.Assert.assertEquals;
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

    /** Aceitos: tiram-se as corridas (que contam como pedido ganho). */
    @Test
    public void aceitos_semAsCorridas() {
        PedidoTrucoResumo r = new PedidoTrucoResumo();
        r.Truco = 6;
        r.TrucoGanhos = 4;
        r.TrucoCorridos = 2;    //aceitos: 2 ganhos de 4
        r.Seis = 3;
        r.SeisGanhos = 2;
        r.SeisCorridos = 1;     //aceitos: 1 ganho de 2
        r.Nove = 1;             //aceito e perdido
        r.Corridas = 3;

        assertEquals(4, r.trucoAceitos());
        assertEquals(2, r.trucoAceitosGanhos());
        assertEquals(2, r.seisAceitos());
        assertEquals(1, r.seisAceitosGanhos());
        assertEquals(1, r.noveAceitos());
        assertEquals(0, r.noveAceitosGanhos());
        assertEquals(2, r.trucoAceitosPerdidos());
        assertEquals(1, r.seisAceitosPerdidos());
        assertEquals(1, r.noveAceitosPerdidos());
        assertEquals(0, r.dozeAceitosPerdidos());
        assertEquals(7, r.aceitos());
        assertEquals(3, r.aceitosGanhos());
        assertEquals(4, r.aceitosPerdidos());
        assertEquals(10, r.total());
    }

    @Test
    public void semCorridas_aceitosIguaisAosPedidos() {
        PedidoTrucoResumo r = new PedidoTrucoResumo();
        r.Truco = 3;
        r.TrucoGanhos = 1;
        r.Doze = 1;
        r.DozeGanhos = 1;
        assertEquals(4, r.aceitos());
        assertEquals(2, r.aceitosGanhos());
        assertEquals(2, r.aceitosPerdidos());
    }
}
