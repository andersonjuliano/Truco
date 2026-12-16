package br.com.aj.truco.dao;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

import br.com.aj.truco.classe.Partida;
import br.com.aj.truco.classe.PartidaPesquisa;

@Dao
public interface PartidaDAO {


    @Query("SELECT * FROM Partida ORDER BY PartidaID DESC")
    List<Partida> getAll();

    //partidas a partir de uma data (períodos do Ranking: este mês, este ano)
    @Query("SELECT PartidaID FROM Partida WHERE DataPartida >= :inicio")
    List<Long> getIDsDesde(long inicio);

    //partidas de um intervalo [inicio, fim) (Retrospectiva do ano)
    @Query("SELECT PartidaID FROM Partida WHERE DataPartida >= :inicio AND DataPartida < :fim")
    List<Long> getIDsEntre(long inicio, long fim);

    //anos com partidas, do mais recente para o mais antigo
    @Query("SELECT DISTINCT CAST(strftime('%Y', DataPartida / 1000, 'unixepoch', 'localtime') AS INTEGER) AS Ano " +
            "FROM Partida WHERE DataPartida > 0 ORDER BY Ano DESC")
    List<Integer> getAnos();

    @Query("SELECT p.*, DataPartida as DataPartidaInicio, DataPartida as DataPartidaFim FROM Partida p ORDER BY PartidaID DESC")
    List<PartidaPesquisa> getAllP();

    @Query("SELECT 0 as PartidaID " +
            ",MAX(DataPartida) as DataPartida" +
            ",MAX(DataPartida) as DataPartidaFim" +
            ",MIN(DataPartida) as DataPartidaInicio" +
            ",0 as JogadorID" +
            ",SUM(PontosTime1) as PontosTime1" +
            ",SUM(PontosTime2) as PontosTime2" +
            ",SUM(VitoriaTime1) as VitoriaTime1" +
            ",SUM(VitoriaTime2) as VitoriaTime2" +
            " ,Time1ID" +
            " ,NomeTime1" +
            " ,Time2ID" +
            " ,NomeTime2" +
            " FROM (SELECT * FROM Partida ORDER BY PartidaID DESC LIMIT :limit)" +
            "GROUP BY Time1ID, Time2ID, NomeTime1, NomeTime2")
    List<PartidaPesquisa> getLastPartidas(int limit);


    @Query("SELECT 0 as PartidaID" +
            " ,MAX(DataPartida) as DataPartida" +
            " ,MAX(DataPartida) as DataPartidaFim" +
            " ,MIN(DataPartida) as DataPartidaInicio" +
            " ,0 as JogadorID" +
            " ,SUM(PontosTime1) as PontosTime1" +
            " ,SUM(PontosTime2) as PontosTime2" +
            " ,SUM(VitoriaTime1) as VitoriaTime1" +
            " ,SUM(VitoriaTime2) as VitoriaTime2" +
            " ,Time1ID" +
            " ,NomeTime1" +
            " ,Time2ID" +
            " ,NomeTime2" +
            " FROM Partida " +
            "GROUP BY Time1ID, Time2ID, NomeTime1, NomeTime2")
    List<PartidaPesquisa> getTotalPartidas();


    @Query("SELECT * FROM Partida WHERE PartidaID = :id")
    Partida getPartida(long id);

    @Query("SELECT * FROM Partida ORDER BY PartidaID DESC")
    Partida getLastPartida();

    @Query("SELECT * FROM Partida WHERE date(DataPartida / 1000,'unixepoch')  = date(:data / 1000,'unixepoch')")
    Partida getPartidasByData(long data);

    @Insert
    long insert(Partida partida);

    @Delete
    void delete(Partida partida);

    @Update
    void update(Partida partida);

    @Query("DELETE FROM Partida")
    int deleteAll();

    //partidas sem nenhuma mão marcada, menos a ativa (para excluir)
    @Query("SELECT PartidaID FROM Partida p WHERE PartidaID != :partidaAtivaID " +
            " AND NOT EXISTS (SELECT 1 FROM PartidaJogada j WHERE j.PartidaID = p.PartidaID)")
    List<Long> getSemMaos(long partidaAtivaID);

    @Query("DELETE FROM Partida WHERE (PontosTime1 + PontosTime2 + VitoriaTime1 + VitoriaTime2) = 0 AND PartidaID != :partidaID")
    int deleteNull(long partidaID);

}
