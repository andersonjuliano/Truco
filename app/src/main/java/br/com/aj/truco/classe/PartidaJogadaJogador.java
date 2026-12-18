package br.com.aj.truco.classe;

import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

///Quem estava na mesa em cada mão (PartidaJogada) e em que time: uma linha por jogador
@Entity(tableName = "PartidaJogadaJogador",
        indices = {@Index("PartidaJogadaID"), @Index("PartidaID")})
public class PartidaJogadaJogador {

    @PrimaryKey(autoGenerate = true)
    private long PartidaJogadaJogadorID;
    private long PartidaJogadaID;
    private long PartidaID;
    private long JogadorID;
    private long TimeID;

    public long getPartidaJogadaJogadorID() {
        return PartidaJogadaJogadorID;
    }

    public void setPartidaJogadaJogadorID(long partidaJogadaJogadorID) {
        PartidaJogadaJogadorID = partidaJogadaJogadorID;
    }

    public long getPartidaJogadaID() {
        return PartidaJogadaID;
    }

    public void setPartidaJogadaID(long partidaJogadaID) {
        PartidaJogadaID = partidaJogadaID;
    }

    public long getPartidaID() {
        return PartidaID;
    }

    public void setPartidaID(long partidaID) {
        PartidaID = partidaID;
    }

    public long getJogadorID() {
        return JogadorID;
    }

    public void setJogadorID(long jogadorID) {
        JogadorID = jogadorID;
    }

    public long getTimeID() {
        return TimeID;
    }

    public void setTimeID(long timeID) {
        TimeID = timeID;
    }
}
