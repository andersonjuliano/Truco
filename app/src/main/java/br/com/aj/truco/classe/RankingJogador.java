package br.com.aj.truco.classe;

///Uma linha do ranking: jogador, valor principal (saldo ou percentual) e detalhe
public class RankingJogador {

    public long JogadorID;
    //segundo jogador da dupla; 0 = não é dupla
    public long Jogador2ID;
    public String Nome;
    public Time Time;
    //valor usado na ordenação e exibido (saldo ou percentual)
    public int Valor;
    //critério de desempate (ex.: total de quedas ganhas, de mãos ou de pedidos)
    public int Desempate;
    public boolean Percentual;
    //contagem (ex.: sequência): mostra o número sem sinal
    public boolean Contagem;
    public String Detalhe;
}
