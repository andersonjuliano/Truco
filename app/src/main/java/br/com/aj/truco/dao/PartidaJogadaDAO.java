package br.com.aj.truco.dao;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

import br.com.aj.truco.classe.Mao;
import br.com.aj.truco.classe.MaoDeOnze;
import br.com.aj.truco.classe.PartidaJogada;
import br.com.aj.truco.classe.PartidaPontos;
import br.com.aj.truco.classe.QuedaFechada;


@Dao
public interface PartidaJogadaDAO {

    @Query("SELECT * FROM PartidaJogada")
    List<PartidaJogada> getAll();

    @Query("SELECT p.PartidaJogadaID, " +
            " p.PartidaID, " +
            " p.JogadorID, " +
            " p.Pontos, " +
            " p.TimeID, " +
            " (p.PontosTime1 + (" +
            "  CASE WHEN (p.TimeID = (SELECT Time1ID FROM Partida WHERE PartidaID = :partidaid) AND p.Vitoria) OR (p.TimeID = (SELECT Time2ID FROM Partida WHERE PartidaID = :partidaid) AND NOT p.Vitoria)  THEN" +
            "    Pontos " +
            "   ELSE " +
            "     0 END) ) as PontosTime1, " +
            " (p.PontosTime2 + (" +
            "  CASE WHEN (p.TimeID = (SELECT Time2ID FROM Partida WHERE PartidaID = :partidaid) AND p.Vitoria) OR (p.TimeID = (SELECT Time1ID FROM Partida WHERE PartidaID = :partidaid) AND NOT p.Vitoria) THEN" +
            "    Pontos " +
            "   ELSE " +
            "     0 END)) as PontosTime2, " +
            " p.VitoriasTime1, " +
            " p.VitoriasTime2, " +
            " p.Vitoria, " +
            " (SELECT j.Nome FROM Jogador j WHERE j.JogadorID = p.JogadorID) as JogadorNome, " +
            " (SELECT Nome FROM Time WHERE TimeID IN (SELECT Time1ID FROM Partida WHERE PartidaID = :partidaid)) as NomeTime1, " +
            " (SELECT Nome FROM Time WHERE TimeID IN (SELECT Time2ID FROM Partida WHERE PartidaID = :partidaid)) as NomeTime2, " +
            " (SELECT SUM(CASE WHEN pj2.Vitoria THEN pj2.Pontos ELSE pj2.Pontos * -1 END) FROM PartidaJogada pj2 WHERE pj2.PartidaID = p.PartidaID AND pj2.JogadorID = p.JogadorID and pj2.PartidaJogadaID <= p.PartidaJogadaID ) as JogadorPontos, " +
            " (SELECT SUM(CASE WHEN pj2.Vitoria THEN 1 ELSE -1 END) FROM PartidaJogada pj2 WHERE pj2.PartidaID = p.PartidaID AND pj2.JogadorID = p.JogadorID and pj2.PartidaJogadaID <= p.PartidaJogadaID ) as JogadorPartidas " +
            "  FROM PartidaJogada p " +
            " WHERE p.PartidaID = :partidaid " +
            "  ORDER BY p.PartidaJogadaID")
    List<PartidaPontos> getCompleteByPartida(long partidaid);


    @Query("SELECT count(*) FROM PartidaJogada WHERE JogadorID = :jogadorid")
    long getCountByJogador(long jogadorid);

    @Query("SELECT * FROM PartidaJogada WHERE PartidaID = :partidaid ORDER BY PartidaJogadaID DESC")
    PartidaJogada getLast(long partidaid);


    @Query("SELECT * FROM (" +
            "SELECT PartidaJogadaID " +
            " ,PartidaID" +
            " ,TimeID" +
            " ,JogadorID" +
            " ,Pontos" +
            " ,(CASE WHEN (TimeID = :time1ID AND Vitoria) OR (TimeID = :time2ID AND NOT Vitoria) THEN PontosTime1 + Pontos ELSE PontosTime1 END) AS PontosTime1" +
            " ,(CASE WHEN (TimeID = :time2ID AND Vitoria) OR (TimeID = :time1ID AND NOT Vitoria) THEN PontosTime2 + Pontos ELSE PontosTime2 END) AS PontosTime2" +
            " ,VitoriasTime1" +
            " ,VitoriasTime2" +
            " ,Vitoria" +
            " ,MaoDeOnze" +
            " ,DataHora" +
            " FROM PartidaJogada " +
            " WHERE PartidaID = :partidaid " +
            " ORDER BY PartidaJogadaID ) TABELA" +
            " WHERE PontosTime1 >= 12 OR PontosTime2 >= 12")
    List<PartidaJogada> getResultadosByPartida(long partidaid, long time1ID, long time2ID);

    @Query("SELECT IFNULL(MAX(PartidaJogadaID), 0) FROM PartidaJogada")
    long getUltimoID();

    //mãos que fecharam queda, em ordem: o time 1 venceu a mão quando o pé é do time 1 e ganhou,
    //ou é do time 2 e perdeu; fecha a queda quando os pontos do vencedor antes da mão + o valor >= 12
    String VENCEU_TIME1 = "((j.Vitoria = 1) = (j.TimeID = p.Time1ID))";
    String SELECT_QUEDAS = "SELECT j.PartidaID, j.PartidaJogadaID, " +
            " CASE WHEN " + VENCEU_TIME1 + " THEN p.Time1ID ELSE p.Time2ID END AS TimeVencedorID, " +
            " CASE WHEN " + VENCEU_TIME1 + " THEN p.Time2ID ELSE p.Time1ID END AS TimePerdedorID " +
            " FROM PartidaJogada j JOIN Partida p ON p.PartidaID = j.PartidaID " +
            " WHERE j.TimeID > 0 " +
            " AND (CASE WHEN " + VENCEU_TIME1 + " THEN j.PontosTime1 ELSE j.PontosTime2 END) + j.Pontos >= 12 ";

    @Query(SELECT_QUEDAS + " ORDER BY j.PartidaJogadaID")
    List<QuedaFechada> getQuedasFechadas();

    @Query(SELECT_QUEDAS + " AND j.PartidaID = :partidaID ORDER BY j.PartidaJogadaID")
    List<QuedaFechada> getQuedasFechadasByPartida(long partidaID);

    //mãos com o placar antes da mão, o pé e quem ganhou
    String SELECT_MAOS = "SELECT j.PartidaID, j.PartidaJogadaID, j.JogadorID, j.TimeID AS TimePeID, j.Pontos, " +
            " j.PontosTime1, j.PontosTime2, p.Time1ID, p.Time2ID, j.MaoDeOnze, j.DataHora, " +
            " CASE WHEN " + VENCEU_TIME1 + " THEN p.Time1ID ELSE p.Time2ID END AS TimeVencedorID, " +
            " CASE WHEN " + VENCEU_TIME1 + " THEN p.Time2ID ELSE p.Time1ID END AS TimePerdedorID " +
            " FROM PartidaJogada j JOIN Partida p ON p.PartidaID = j.PartidaID " +
            " WHERE j.TimeID > 0 ";

    //todas as mãos, em ordem (viradas e recordes)
    @Query(SELECT_MAOS + " ORDER BY j.PartidaJogadaID")
    List<Mao> getMaos();

    //mãos de uma partida, em ordem (narração da queda que acabou de fechar)
    @Query(SELECT_MAOS + " AND j.PartidaID = :partidaID ORDER BY j.PartidaJogadaID")
    List<Mao> getMaosByPartida(long partidaID);

    //mãos com algum time em 11, em ordem
    @Query(SELECT_MAOS + " AND (j.PontosTime1 = 11 OR j.PontosTime2 = 11) ORDER BY j.PartidaJogadaID")
    List<MaoDeOnze> getMaosDeOnze();

    @Insert
    long insert(PartidaJogada partidajogada);

    @Update
    void update(PartidaJogada partidajogada);


    @Delete
    void delete(PartidaJogada partidajogada);

    @Query("DELETE FROM PartidaJogada")
    int deleteAll();

    @Query("DELETE FROM PartidaJogada WHERE PartidaID = :partidaID")
    int deleteByPartida(long partidaID);

    @Query("SELECT COUNT(*) FROM PartidaJogada WHERE PartidaID = :partidaID")
    int contarByPartida(long partidaID);

    @Query("DELETE FROM PartidaJogada WHERE JogadorID = :jogadorID")
    void deleteByJogador(long jogadorID);

    //corrige o time vencedor das mãos de uma partida (troca de time na partida)
    @Query("UPDATE PartidaJogada SET TimeID = :timeNovoID WHERE PartidaID = :partidaID AND TimeID = :timeAntigoID")
    void trocarTime(long partidaID, long timeAntigoID, long timeNovoID);


}
