package br.com.aj.truco.classe;

///Resumo dos pedidos (truco, seis, nove e doze) de um jogador: quantos pediu e em quantos o time dele ganhou a mão
public class PedidoTrucoResumo {

    public long JogadorID;
    public int Truco;
    public int TrucoGanhos;
    public int Seis;
    public int SeisGanhos;
    public int Nove;
    public int NoveGanhos;
    public int Doze;
    public int DozeGanhos;
    //pedidos de que o adversário correu (contam como ganhos) e os pontos deles com peso
    //(truco 1, seis 2, nove 3, doze 4): a Garganta de Ouro só conta pedido aceito
    public int Corridas;
    public int PontosCorridos;
    //corridas por tipo de pedido (para mostrar só os aceitos)
    public int TrucoCorridos;
    public int SeisCorridos;
    public int NoveCorridos;
    public int DozeCorridos;
    //pedidos perdidos com o parceiro no pé (o time dele dando as cartas) e os pontos com peso
    public int PerdidosNoPeDoParceiro;
    public int PontosPerdidosNoPeDoParceiro;

    //aceitos: pedidos de que o adversário não correu (a corrida conta como ganho)
    public int trucoAceitos() {
        return Truco - TrucoCorridos;
    }

    public int trucoAceitosGanhos() {
        return TrucoGanhos - TrucoCorridos;
    }

    public int trucoAceitosPerdidos() {
        return trucoAceitos() - trucoAceitosGanhos();
    }

    public int seisAceitos() {
        return Seis - SeisCorridos;
    }

    public int seisAceitosGanhos() {
        return SeisGanhos - SeisCorridos;
    }

    public int seisAceitosPerdidos() {
        return seisAceitos() - seisAceitosGanhos();
    }

    public int noveAceitos() {
        return Nove - NoveCorridos;
    }

    public int noveAceitosGanhos() {
        return NoveGanhos - NoveCorridos;
    }

    public int noveAceitosPerdidos() {
        return noveAceitos() - noveAceitosGanhos();
    }

    public int dozeAceitos() {
        return Doze - DozeCorridos;
    }

    public int dozeAceitosGanhos() {
        return DozeGanhos - DozeCorridos;
    }

    public int dozeAceitosPerdidos() {
        return dozeAceitos() - dozeAceitosGanhos();
    }

    public int aceitos() {
        return trucoAceitos() + seisAceitos() + noveAceitos() + dozeAceitos();
    }

    public int aceitosGanhos() {
        return trucoAceitosGanhos() + seisAceitosGanhos() + noveAceitosGanhos() + dozeAceitosGanhos();
    }

    public int aceitosPerdidos() {
        return aceitos() - aceitosGanhos();
    }

    /** Todos os pedidos (aceitos ou não). */
    public int total() {
        return Truco + Seis + Nove + Doze;
    }

    public boolean temPedidos() {
        return total() > 0;
    }
}
