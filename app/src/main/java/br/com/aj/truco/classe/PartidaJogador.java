package br.com.aj.truco.classe;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

import java.util.List;

///Guarda a quantidade de vitórias e derrotas (pontos e quedas) do jogar na partida
@Entity
public class PartidaJogador {

    @Ignore
    public static final String EXTRA_KEY = PartidaJogador.class.getName();


    @PrimaryKey(autoGenerate = true)
    @NonNull
    private long PartidaJogadorID;
    private long TimeJogadorID;
    private long PartidaID;
    private long JogadorID;
    private int Vitoria;
    private int Derrota;
    private int PontosGanhos;
    private int PontosPerdidos;
    private int QuedasGanhas;
    private int QuedasPerdidas;


    public long getPartidaJogadorID() {
        return PartidaJogadorID;
    }

    public void setPartidaJogadorID(long partidaJogadorID) {
        PartidaJogadorID = partidaJogadorID;
    }

    public long getTimeJogadorID() {
        return TimeJogadorID;
    }

    public void setTimeJogadorID(long timeJogadorID) {
        TimeJogadorID = timeJogadorID;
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

    public int getVitoria() {
        return Vitoria;
    }

    public void setVitoria(int vitoria) {
        Vitoria = vitoria;
    }

    public void somarVitoria() {
        Vitoria += 1;
    }

    public void deduzirVitoria() {
        Vitoria -= 1;
    }

    public int getDerrota() {
        return Derrota;
    }

    public void setDerrota(int derrota) {
        Derrota = derrota;
    }

    public void somarDerrota() {
        Derrota += 1;
    }

    public void deduzirDerrota() {
        Derrota -= 1;
    }

    public int getPontosGanhos() {
        return PontosGanhos;
    }

    public void setPontosGanhos(int pontosGanhos) {
        PontosGanhos = pontosGanhos;
    }

    public void somarPontosGanhos(int pontosGanhos) {
        PontosGanhos += pontosGanhos;
    }

    public int getPontosPerdidos() {
        return PontosPerdidos;
    }

    public void setPontosPerdidos(int pontosPerdidos) {
        PontosPerdidos = pontosPerdidos;
    }

    public void somarPontosPerdidos(int pontosPerdidos) {
        PontosPerdidos += pontosPerdidos;
    }

    public int SaldoPontos() {
        return PontosGanhos - PontosPerdidos;
    }

    public int SaldoVitorias() {
        return Vitoria - Derrota;
    }

    public int SaldoQuedas() {
        return QuedasGanhas - QuedasPerdidas;
    }

    /**
     * Indica se houve troca de integrantes nos times da partida: sem troca, todos os jogadores
     * têm as mesmas quedas (ganhas/perdidas) do seu time, ou seja, (X, Y) ou (Y, X).
     */
    public static boolean houveTrocaDeIntegrantes(List<PartidaJogador> partidaJogadores) {
        if (partidaJogadores == null || partidaJogadores.isEmpty())
            return false;

        int ganhas = partidaJogadores.get(0).getQuedasGanhas();
        int perdidas = partidaJogadores.get(0).getQuedasPerdidas();

        for (PartidaJogador p : partidaJogadores) {
            boolean mesmoTime = (p.getQuedasGanhas() == ganhas && p.getQuedasPerdidas() == perdidas);
            boolean timeAdversario = (p.getQuedasGanhas() == perdidas && p.getQuedasPerdidas() == ganhas);
            if (!mesmoTime && !timeAdversario)
                return true;
        }
        return false;
    }

    /**
     * Indica se algum jogador da lista tem quedas registradas.
     */
    public static boolean temQuedas(List<PartidaJogador> partidaJogadores) {
        if (partidaJogadores == null)
            return false;
        return partidaJogadores.stream().anyMatch(p -> p.getQuedasGanhas() > 0 || p.getQuedasPerdidas() > 0);
    }

    public int getQuedasGanhas() {
        return QuedasGanhas;
    }

    public void setQuedasGanhas(int pQuedasGanhas) {
        QuedasGanhas = pQuedasGanhas;
    }

    public void somarQuedasGanhas() {
        QuedasGanhas += 1;
    }

    public void deduzirQuedasGanhas() {
        QuedasGanhas -= 1;
    }

    public int getQuedasPerdidas() {
        return QuedasPerdidas;
    }

    public void setQuedasPerdidas(int pQuedasPerdidas) {
        QuedasPerdidas = pQuedasPerdidas;
    }

    public void somarQuedasPerdidas() {
        QuedasPerdidas += 1;
    }

    public void deduzirQuedasPerdidas() {
        QuedasPerdidas -= 1;
    }
}
