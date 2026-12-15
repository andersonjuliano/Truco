package br.com.aj.truco.classe;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity
public class Time {
    @PrimaryKey(autoGenerate = true)
    @NonNull
    private long TimeID;
    private String Nome;
    private int Ordem;

    public long getTimeID() {
        return TimeID;
    }

    public void setTimeID(long timeID) {
        TimeID = timeID;
    }

    public String getNome() {
        return Nome;
    }

    public void setNome(String nome) {
        Nome = nome;
    }

    //region versão 10
    private Boolean Ativo;
    public Boolean isAtivo() {
        if (Ativo == null) {
            Ativo = false;
        }
        return Ativo;
    }
    public void setAtivo(Boolean ativo) {
        Ativo = ativo;
    }

    public int getOrdem() {
        return Ordem;
    }

    public void setOrdem(int pOrdem) {
        Ordem = pOrdem;
    }
    //endregion

    //region versão 14
    private int Cor;   // posição na paleta (1..8); 0 = sem cor escolhida

    public int getCor() {
        return Cor;
    }

    public void setCor(int cor) {
        Cor = cor;
    }
    //endregion
}
