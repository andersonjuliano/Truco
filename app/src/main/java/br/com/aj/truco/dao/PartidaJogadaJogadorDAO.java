package br.com.aj.truco.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

import br.com.aj.truco.classe.PartidaJogadaJogador;

///Mesa de cada mão (quem estava jogando e em que time)
@Dao
public interface PartidaJogadaJogadorDAO {

    @Insert
    void insert(List<PartidaJogadaJogador> mesa);

    @Query("SELECT * FROM PartidaJogadaJogador WHERE PartidaJogadaID = :partidaJogadaID")
    List<PartidaJogadaJogador> getByPartidaJogada(long partidaJogadaID);

    @Query("SELECT * FROM PartidaJogadaJogador WHERE PartidaID = :partidaID")
    List<PartidaJogadaJogador> getByPartida(long partidaID);

    @Query("SELECT * FROM PartidaJogadaJogador")
    List<PartidaJogadaJogador> getAll();

    @Query("DELETE FROM PartidaJogadaJogador WHERE PartidaJogadaID = :partidaJogadaID")
    void deleteByPartidaJogada(long partidaJogadaID);

    @Query("DELETE FROM PartidaJogadaJogador WHERE PartidaID = :partidaID")
    void deleteByPartida(long partidaID);

    //o jogador excluído e as mesas das mãos que foram apagadas junto com ele
    @Query("DELETE FROM PartidaJogadaJogador WHERE JogadorID = :jogadorID " +
            " OR PartidaJogadaID NOT IN (SELECT PartidaJogadaID FROM PartidaJogada)")
    void deleteByJogador(long jogadorID);

    @Query("DELETE FROM PartidaJogadaJogador")
    void deleteAll();

    //corrige o time gravado na mesa das mãos de uma partida (troca de time na partida)
    @Query("UPDATE PartidaJogadaJogador SET TimeID = :timeNovoID WHERE PartidaID = :partidaID AND TimeID = :timeAntigoID")
    void trocarTime(long partidaID, long timeAntigoID, long timeNovoID);
}
