package br.com.aj.truco.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

import br.com.aj.truco.classe.Corrida;
import br.com.aj.truco.classe.PedidoTruco;
import br.com.aj.truco.classe.PedidoTrucoResumo;

@Dao
public interface PedidoTrucoDAO {

    //pedido perdido com o time de quem pediu dando as cartas, mas sem ser ele o pé (Amigo da Onça)
    String PERDIDO_NO_PE_DO_PARCEIRO = "Ganhou = 0 AND EXISTS (SELECT 1 FROM PartidaJogada j" +
            " WHERE j.PartidaJogadaID = PedidoTruco.PartidaJogadaID AND j.TimeID = PedidoTruco.TimeID" +
            " AND j.JogadorID <> PedidoTruco.JogadorID)";

    String SELECT_RESUMO = "SELECT JogadorID" +
            "      ,SUM(Pontos = 3) AS Truco" +
            "      ,SUM(Pontos = 3 AND Ganhou) AS TrucoGanhos" +
            "      ,SUM(Pontos = 6) AS Seis" +
            "      ,SUM(Pontos = 6 AND Ganhou) AS SeisGanhos" +
            "      ,SUM(Pontos = 9) AS Nove" +
            "      ,SUM(Pontos = 9 AND Ganhou) AS NoveGanhos" +
            "      ,SUM(Pontos = 12) AS Doze" +
            "      ,SUM(Pontos = 12 AND Ganhou) AS DozeGanhos" +
            "      ,SUM(Correu) AS Corridas" +
            "      ,SUM(Pontos = 3 AND Correu) AS TrucoCorridos" +
            "      ,SUM(Pontos = 6 AND Correu) AS SeisCorridos" +
            "      ,SUM(Pontos = 9 AND Correu) AS NoveCorridos" +
            "      ,SUM(Pontos = 12 AND Correu) AS DozeCorridos" +
            "      ,SUM(Correu * Pontos / 3) AS PontosCorridos" +
            "      ,SUM(" + PERDIDO_NO_PE_DO_PARCEIRO + ") AS PerdidosNoPeDoParceiro" +
            "      ,SUM((" + PERDIDO_NO_PE_DO_PARCEIRO + ") * Pontos / 3) AS PontosPerdidosNoPeDoParceiro" +
            " FROM PedidoTruco ";

    @Query(SELECT_RESUMO + " WHERE PartidaID = :partidaID GROUP BY JogadorID")
    List<PedidoTrucoResumo> getResumoByPartida(long partidaID);

    @Query(SELECT_RESUMO + " WHERE PartidaID IN (:partidasID) GROUP BY JogadorID")
    List<PedidoTrucoResumo> getResumoByPartidas(List<Long> partidasID);

    @Query(SELECT_RESUMO + " GROUP BY JogadorID")
    List<PedidoTrucoResumo> getResumoTodos();

    @Query(SELECT_RESUMO + " WHERE PartidaID = :partidaID AND JogadorID = :jogadorID GROUP BY JogadorID")
    PedidoTrucoResumo getResumo(long partidaID, long jogadorID);

    //pedidos de seis, nove ou doze, em ordem (recordes)
    @Query("SELECT * FROM PedidoTruco WHERE Pontos >= 6 ORDER BY PedidoTrucoID")
    List<PedidoTruco> getSeisOuMais();

    @Query("SELECT * FROM PedidoTruco WHERE PartidaJogadaID = :partidaJogadaID ORDER BY Pontos")
    List<PedidoTruco> getByPartidaJogada(long partidaJogadaID);

    @Insert
    long insert(PedidoTruco pedidoTruco);

    @Query("DELETE FROM PedidoTruco WHERE PartidaID = :partidaID")
    int deleteByPartida(long partidaID);

    @Query("DELETE FROM PedidoTruco WHERE PartidaJogadaID = :partidaJogadaID")
    void deleteByPartidaJogada(long partidaJogadaID);

    //apaga os pedidos do jogador e os pedidos de mãos que não existem mais
    @Query("DELETE FROM PedidoTruco WHERE JogadorID = :jogadorID OR PartidaJogadaID NOT IN (SELECT PartidaJogadaID FROM PartidaJogada)")
    void deleteByJogador(long jogadorID);

    @Query("DELETE FROM PedidoTruco")
    int deleteAll();

    //corrige o time dos pedidos de uma partida (troca de time na partida)
    @Query("UPDATE PedidoTruco SET TimeID = :timeNovoID WHERE PartidaID = :partidaID AND TimeID = :timeAntigoID")
    void trocarTime(long partidaID, long timeAntigoID, long timeNovoID);

    //pedidos de que o adversário correu, com o time que correu (o outro time da partida),
    //e as mãos de 11 em que o time com 11 correu
    @Query("SELECT p.PartidaID, p.PartidaJogadaID, " +
            " CASE WHEN p.TimeID = pa.Time1ID THEN pa.Time2ID ELSE pa.Time1ID END AS TimeID " +
            " FROM PedidoTruco p JOIN Partida pa ON pa.PartidaID = p.PartidaID " +
            " WHERE p.Correu = 1 " +
            " UNION ALL " +
            " SELECT j.PartidaID, j.PartidaJogadaID, " +
            " CASE WHEN j.PontosTime1 = 11 THEN pa.Time1ID ELSE pa.Time2ID END AS TimeID " +
            " FROM PartidaJogada j JOIN Partida pa ON pa.PartidaID = j.PartidaID " +
            " WHERE j.MaoDeOnze = 2 " +
            " ORDER BY 2")
    List<Corrida> getCorridas();
}
