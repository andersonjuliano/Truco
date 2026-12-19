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
    //pedidos perdidos com o parceiro no pé (o time dele dando as cartas) e os pontos com peso
    public int PerdidosNoPeDoParceiro;
    public int PontosPerdidosNoPeDoParceiro;

    public boolean temPedidos() {
        return (Truco + Seis + Nove + Doze) > 0;
    }
}
