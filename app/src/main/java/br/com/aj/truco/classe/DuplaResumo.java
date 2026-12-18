package br.com.aj.truco.classe;

/**
 * Resultado de consulta (não é tabela): quedas de uma dupla, isto é, dois jogadores que
 * estiveram no mesmo time numa partida. Por partida, a dupla soma a menor das quedas
 * ganhas/perdidas dos dois (exato quando jogaram juntos a partida inteira).
 */
public class DuplaResumo {
    //só nas consultas por partida (getDuplasPorPartida)
    public long PartidaID;
    public long Jogador1ID;
    public long Jogador2ID;
    //time da dupla (só na consulta de uma partida; 0 em todas as partidas)
    public long TimeID;
    public int Partidas;
    public int QuedasGanhas;
    public int QuedasPerdidas;
}
