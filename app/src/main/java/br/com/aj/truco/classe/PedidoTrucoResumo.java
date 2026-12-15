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

    public boolean temPedidos() {
        return (Truco + Seis + Nove + Doze) > 0;
    }
}
