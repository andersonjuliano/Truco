package br.com.aj.truco.dao;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

import br.com.aj.truco.classe.DuplaResumo;
import br.com.aj.truco.classe.PartidaJogador;


@Dao
public interface PartidaJogadorDAO {

    @Query("SELECT * FROM PartidaJogador")
    List<PartidaJogador> getAll();

    @Query("SELECT * FROM PartidaJogador WHERE PartidaJogadorID = :partidajogadorid")
    PartidaJogador getByID(long partidajogadorid);


    @Query("SELECT * FROM PartidaJogador " +
            "WHERE PartidaID = :partidaid ")
    List<PartidaJogador> getByPartida(long partidaid);

    @Query("SELECT * FROM PartidaJogador " +
            " WHERE PartidaID = :partidaid " +
            "   AND (Vitoria > 0 OR Derrota > 0 OR QuedasGanhas > 0 OR QuedasPerdidas > 0) ")
    List<PartidaJogador> getEstatisticaByPartida(long partidaid);


    @Query("SELECT 0 as PartidaJogadorID," +
            " 0 as TimeJogadorID, " +
            " PartidaID, " +
            " JogadorID, " +
            " SUM(CASE WHEN Vitoria THEN 1 ELSE 0 END)  as Vitoria," +
            " SUM(CASE WHEN Vitoria THEN 0 ELSE 1 END) as Derrota," +
            " SUM(CASE WHEN Vitoria THEN Pontos ELSE 0 END) as PontosGanhos," +
            " SUM(CASE WHEN Vitoria THEN 0 ELSE Pontos END) as PontosPerdidos" +
            " ,SUM(CASE WHEN Vitoria THEN 1 ELSE 0 END) as QuedasGanhas" +
            " ,SUM(CASE WHEN Vitoria THEN 0 ELSE 1 END) as QuedasPerdidas" +
            " FROM PartidaJogada " +
            " WHERE PartidaID = :partidaid " +
            " GROUP BY PartidaJogadorID, TimeJogadorID, PartidaID, JogadorID " +
            "  HAVING (Vitoria > 0 OR Derrota>0) ")
    List<PartidaJogador> getFromPartidaJogadaByPartida(long partidaid);

    ///Seleciona a PartidaJogador somando as PartidaJogada (o Desfazer recalcula o pé com ela)
    @Query("SELECT 0 as PartidaJogadorID," +
            " 0 as TimeJogadorID, " +
            " PartidaID, " +
            " JogadorID, " +
            " SUM(CASE WHEN Vitoria THEN 1 ELSE 0 END)  as Vitoria," +
            " SUM(CASE WHEN Vitoria THEN 0 ELSE 1 END) as Derrota," +
            " SUM(CASE WHEN Vitoria THEN Pontos ELSE 0 END) as PontosGanhos," +
            " SUM(CASE WHEN Vitoria THEN 0 ELSE Pontos END) as PontosPerdidos" +
            " ,SUM(CASE WHEN Vitoria THEN 1 ELSE 0 END) as QuedasGanhas" +
            " ,SUM(CASE WHEN Vitoria THEN 0 ELSE 1 END) as QuedasPerdidas" +
            " FROM PartidaJogada " +
            " WHERE PartidaID = :partidaid " +
            "   AND JogadorID = :jogadorid " +
            " GROUP BY PartidaJogadorID, TimeJogadorID, PartidaID, JogadorID " +
            "  HAVING (Vitoria > 0 OR Derrota>0) "
    )
    PartidaJogador getFromPartidaJogadaByPartidaJogador(long partidaid, long jogadorid);


//    @Query("SELECT MIN(TimeJogadorID) as Time1ID, MAX(TimeJogadorID) as Time2ID  FROM PartidaJogador WHERE PartidaID = :partidaid AND TimeJogadorID > 0")
//    TimesPartida geTimesByPartida(long partidaid);


    @Query("SELECT * FROM PartidaJogador WHERE PartidaID = :partidaid AND JogadorID = :jogadorid")
    PartidaJogador getByJogadorPartida(long jogadorid, long partidaid);

    //duplas (dois jogadores no mesmo time) com as quedas que fizeram juntos, em todas as partidas
    @Query("SELECT 0 AS PartidaID, a.JogadorID AS Jogador1ID, b.JogadorID AS Jogador2ID, 0 AS TimeID, " +
            " COUNT(*) AS Partidas, " +
            " SUM(MIN(a.QuedasGanhas, b.QuedasGanhas)) AS QuedasGanhas, " +
            " SUM(MIN(a.QuedasPerdidas, b.QuedasPerdidas)) AS QuedasPerdidas " +
            " FROM PartidaJogador a " +
            " JOIN PartidaJogador b ON b.PartidaID = a.PartidaID AND b.TimeJogadorID = a.TimeJogadorID AND b.JogadorID > a.JogadorID " +
            " WHERE a.TimeJogadorID > 0 " +
            " GROUP BY a.JogadorID, b.JogadorID " +
            " HAVING SUM(MIN(a.QuedasGanhas, b.QuedasGanhas)) + SUM(MIN(a.QuedasPerdidas, b.QuedasPerdidas)) > 0")
    List<DuplaResumo> getDuplas();

    //duplas de uma partida
    @Query("SELECT 0 AS PartidaID, a.JogadorID AS Jogador1ID, b.JogadorID AS Jogador2ID, MAX(a.TimeJogadorID) AS TimeID, " +
            " COUNT(*) AS Partidas, " +
            " SUM(MIN(a.QuedasGanhas, b.QuedasGanhas)) AS QuedasGanhas, " +
            " SUM(MIN(a.QuedasPerdidas, b.QuedasPerdidas)) AS QuedasPerdidas " +
            " FROM PartidaJogador a " +
            " JOIN PartidaJogador b ON b.PartidaID = a.PartidaID AND b.TimeJogadorID = a.TimeJogadorID AND b.JogadorID > a.JogadorID " +
            " WHERE a.TimeJogadorID > 0 AND a.PartidaID = :partidaID" +
            " GROUP BY a.JogadorID, b.JogadorID " +
            " HAVING SUM(MIN(a.QuedasGanhas, b.QuedasGanhas)) + SUM(MIN(a.QuedasPerdidas, b.QuedasPerdidas)) > 0")
    List<DuplaResumo> getDuplasByPartida(long partidaID);

    //duplas de cada partida separadas (juntadas com a mesa de cada mão no DuplasUtil)
    @Query("SELECT a.PartidaID, a.JogadorID AS Jogador1ID, b.JogadorID AS Jogador2ID, MAX(a.TimeJogadorID) AS TimeID, " +
            " 1 AS Partidas, " +
            " MIN(a.QuedasGanhas, b.QuedasGanhas) AS QuedasGanhas, " +
            " MIN(a.QuedasPerdidas, b.QuedasPerdidas) AS QuedasPerdidas " +
            " FROM PartidaJogador a " +
            " JOIN PartidaJogador b ON b.PartidaID = a.PartidaID AND b.TimeJogadorID = a.TimeJogadorID AND b.JogadorID > a.JogadorID " +
            " WHERE a.TimeJogadorID > 0 " +
            " GROUP BY a.PartidaID, a.JogadorID, b.JogadorID")
    List<DuplaResumo> getDuplasPorPartida();

    //saldo de cada jogador em cada partida, em ordem de partida (gráfico de evolução do Ranking)
    @Query("SELECT * FROM PartidaJogador WHERE QuedasGanhas + QuedasPerdidas > 0 ORDER BY PartidaID")
    List<PartidaJogador> getComQuedas();

    //duplas de um conjunto de partidas (períodos do Ranking)
    @Query("SELECT 0 AS PartidaID, a.JogadorID AS Jogador1ID, b.JogadorID AS Jogador2ID, 0 AS TimeID, " +
            " COUNT(*) AS Partidas, " +
            " SUM(MIN(a.QuedasGanhas, b.QuedasGanhas)) AS QuedasGanhas, " +
            " SUM(MIN(a.QuedasPerdidas, b.QuedasPerdidas)) AS QuedasPerdidas " +
            " FROM PartidaJogador a " +
            " JOIN PartidaJogador b ON b.PartidaID = a.PartidaID AND b.TimeJogadorID = a.TimeJogadorID AND b.JogadorID > a.JogadorID " +
            " WHERE a.TimeJogadorID > 0 AND a.PartidaID IN (:partidasID)" +
            " GROUP BY a.JogadorID, b.JogadorID " +
            " HAVING SUM(MIN(a.QuedasGanhas, b.QuedasGanhas)) + SUM(MIN(a.QuedasPerdidas, b.QuedasPerdidas)) > 0")
    List<DuplaResumo> getDuplasByPartidas(List<Long> partidasID);

    //time em que o jogador mais jogou (empate: o da partida mais recente); 0 se não houver registro
    @Query("SELECT TimeJogadorID FROM PartidaJogador WHERE JogadorID = :jogadorID AND TimeJogadorID > 0 " +
            "GROUP BY TimeJogadorID ORDER BY COUNT(*) DESC, MAX(PartidaID) DESC LIMIT 1")
    long getTimeMaisFrequente(long jogadorID);

    //corrige o time gravado dos jogadores de uma partida (troca de time na partida)
    @Query("UPDATE PartidaJogador SET TimeJogadorID = :timeNovoID WHERE PartidaID = :partidaID AND TimeJogadorID = :timeAntigoID")
    void trocarTime(long partidaID, long timeAntigoID, long timeNovoID);

    @Query("SELECT * FROM PartidaJogador WHERE JogadorID = :jogadorid ORDER BY PartidaID DESC LIMIT :limit")
    List<PartidaJogador> getLastByJogador(long jogadorid, int limit);


    @Query("SELECT MAX(PartidaJogadorID) AS PartidaJogadorID," +
            "      0 AS TimeJogadorID," +
            "      0 AS PartidaID," +
            "      JogadorID," +
            "      SUM(Vitoria) AS Vitoria," +
            "      SUM(Derrota) AS Derrota," +
            "      SUM(PontosGanhos) AS PontosGanhos," +
            "      SUM(PontosPerdidos) AS PontosPerdidos" +
            "      ,SUM(QuedasGanhas) AS QuedasGanhas" +
            "      ,SUM(QuedasPerdidas) AS QuedasPerdidas" +
            " FROM PartidaJogador " +
            " WHERE (Vitoria > 0 OR Derrota > 0 OR QuedasGanhas > 0 OR QuedasPerdidas > 0) " +
            "GROUP BY JogadorID")
    List<PartidaJogador> getAllConsolidado();


    @Query("SELECT MAX(PartidaJogadorID) AS PartidaJogadorID," +
            "      0 AS TimeJogadorID," +
            "      0 AS PartidaID," +
            "      JogadorID," +
            "      SUM(Vitoria) AS Vitoria," +
            "      SUM(Derrota) AS Derrota," +
            "      SUM(PontosGanhos) AS PontosGanhos," +
            "      SUM(PontosPerdidos) AS PontosPerdidos" +
            "      ,SUM(QuedasGanhas) AS QuedasGanhas" +
            "      ,SUM(QuedasPerdidas) AS QuedasPerdidas" +
            " FROM PartidaJogador " +
            " WHERE PartidaID in (:partidasID) " +
            " AND (Vitoria > 0 OR Derrota > 0 OR QuedasGanhas > 0 OR QuedasPerdidas > 0) " +
            "GROUP BY JogadorID")
    List<PartidaJogador> getByPartidas(List<Long> partidasID);

    @Insert
    long insert(PartidaJogador partidajogador);

    @Delete
    void delete(PartidaJogador partidajogador);

    @Update
    void update(PartidaJogador partidajogador);

    @Query("DELETE FROM PartidaJogador")
    int deleteAll();

    @Query("DELETE FROM PartidaJogador WHERE JogadorID = :jogadorID")
    void deleteByJogador(long jogadorID);

    @Query("DELETE FROM PartidaJogador WHERE PartidaID = :partidaID")
    int deleteByPartida(long partidaID);





}
