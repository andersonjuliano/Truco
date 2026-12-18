package br.com.aj.truco.classe;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "PartidaJogada")
public class PartidaJogada {

    //mão de 11 (só um time com 11): o time com 11 jogou ou correu; 0 = mão normal ou antiga
    public static final int MAO_DE_ONZE_JOGOU = 1;
    public static final int MAO_DE_ONZE_CORREU = 2;

    @PrimaryKey(autoGenerate = true)
    @NonNull
    private long PartidaJogadaID;
    private long PartidaID;
    private Long TimeID;
    private long JogadorID;
    private int Pontos;
    private int PontosTime1;
    private int PontosTime2;
    private int VitoriasTime1;
    private int VitoriasTime2;
    private boolean Vitoria;
    @ColumnInfo(defaultValue = "0")
    private int MaoDeOnze;
    //quando a mão foi marcada (milissegundos); 0 = mão antiga, sem hora
    @ColumnInfo(defaultValue = "0")
    private long DataHora;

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

    public Long getTimeID() {
        return TimeID;
    }

    public void setTimeID(Long timeID) {
        TimeID = timeID;
    }

    public long getJogadorID() {
        return JogadorID;
    }

    public void setJogadorID(long jogadorID) {
        JogadorID = jogadorID;
    }

    public int getPontos() {
        return Pontos;
    }

    public void setPontos(int pontos) {
        Pontos = pontos;
    }

    public int getPontosTime1() {
        return PontosTime1;
    }

    public void setPontosTime1(int pontosTime1) {
        PontosTime1 = pontosTime1;
    }

    public int getPontosTime2() {
        return PontosTime2;
    }

    public void setPontosTime2(int pontosTime2) {
        PontosTime2 = pontosTime2;
    }

    public int getVitoriasTime1() {
        return VitoriasTime1;
    }

    public void setVitoriasTime1(int vitoriasTime1) {
        VitoriasTime1 = vitoriasTime1;
    }

    public int getVitoriasTime2() {
        return VitoriasTime2;
    }

    public void setVitoriasTime2(int vitoriasTime2) {
        VitoriasTime2 = vitoriasTime2;
    }

    public boolean isVitoria() {
        return Vitoria;
    }

    public void setVitoria(boolean vitoria) {
        Vitoria = vitoria;
    }

    public int getMaoDeOnze() {
        return MaoDeOnze;
    }

    public void setMaoDeOnze(int maoDeOnze) {
        MaoDeOnze = maoDeOnze;
    }

    public long getDataHora() {
        return DataHora;
    }

    public void setDataHora(long dataHora) {
        DataHora = dataHora;
    }
}
