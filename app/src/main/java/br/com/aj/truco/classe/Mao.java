package br.com.aj.truco.classe;

/**
 * Mão jogada (resultado de consulta, não é tabela): placar antes da mão, o pé com o time dele
 * e quem ganhou.
 */
public class Mao {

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
    //PartidaJogada.MAO_DE_ONZE_JOGOU / CORREU; 0 = mão normal ou antiga
    public int MaoDeOnze;
    //quando a mão foi marcada (milissegundos); 0 = mão antiga, sem hora
    public long DataHora;
}
