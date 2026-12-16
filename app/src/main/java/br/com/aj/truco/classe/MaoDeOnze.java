package br.com.aj.truco.classe;

/**
 * Mão jogada com algum time em 11 (resultado de consulta, não é tabela): placar antes da mão,
 * o pé com o time dele e quem ganhou.
 */
public class MaoDeOnze {

    public long PartidaID;
    public long PartidaJogadaID;
    public long JogadorID;
    public long TimePeID;
    public int Pontos;
    public int PontosTime1;
    public int PontosTime2;
    public long Time1ID;
    public long Time2ID;
    public long TimeVencedorID;
    public long TimePerdedorID;
}
