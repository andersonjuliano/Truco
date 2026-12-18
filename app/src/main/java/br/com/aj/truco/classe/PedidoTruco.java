package br.com.aj.truco.classe;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

///Guarda quem pediu truco, seis, nove ou doze em cada mão e se o time dele ganhou a mão
@Entity(tableName = "PedidoTruco")
public class PedidoTruco {

    public static final int TRUCO = 3;
    public static final int SEIS = 6;
    public static final int NOVE = 9;
    public static final int DOZE = 12;

    @PrimaryKey(autoGenerate = true)
    @NonNull
    private long PedidoTrucoID;
    private long PartidaJogadaID;
    private long PartidaID;
    private long JogadorID;
    private long TimeID;
    private int Pontos;
    private boolean Ganhou;
    //o adversário correu deste pedido (a mão foi para o time que pediu, com o valor anterior)
    @ColumnInfo(defaultValue = "0")
    private boolean Correu;

    public long getPedidoTrucoID() {
        return PedidoTrucoID;
    }

    public void setPedidoTrucoID(long pedidoTrucoID) {
        PedidoTrucoID = pedidoTrucoID;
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

    public int getPontos() {
        return Pontos;
    }

    public void setPontos(int pontos) {
        Pontos = pontos;
    }

    public boolean isGanhou() {
        return Ganhou;
    }

    public void setGanhou(boolean ganhou) {
        Ganhou = ganhou;
    }

    public boolean isCorreu() {
        return Correu;
    }

    public void setCorreu(boolean correu) {
        Correu = correu;
    }
}
