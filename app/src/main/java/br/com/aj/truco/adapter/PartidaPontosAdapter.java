package br.com.aj.truco.adapter;

import android.content.Context;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import br.com.aj.truco.R;
import br.com.aj.truco.classe.Jogador;
import br.com.aj.truco.classe.Partida;
import br.com.aj.truco.classe.PartidaPontos;
import br.com.aj.truco.classe.PedidoTruco;
import br.com.aj.truco.dao.AppRoomDatabase;
import br.com.aj.truco.generic.GenericAdapter;
import br.com.aj.truco.generic.GenericViewHolder;
import br.com.aj.truco.generic.RecyclerViewListenerHack;

public class PartidaPontosAdapter extends GenericAdapter<PartidaPontos, PartidaPontosAdapter.ViewHolder> {

    AppRoomDatabase dbs;
    Context mcontext;
    private long jogadorID;
    //time 1 de cada partida (para a cor de fundo das linhas), carregado uma vez por partida
    private final Map<Long, Long> time1PorPartida = new HashMap<>();

    public PartidaPontosAdapter(Context context, List<PartidaPontos> objects) {
        super(context, objects);
        mcontext = context;
        dbs = AppRoomDatabase.getDatabase(context);
    }

    public PartidaPontosAdapter(Context context, List<PartidaPontos> objects, RecyclerViewListenerHack.OnClickListener clickListener, RecyclerViewListenerHack.OnLongClickListener longClickListener) {
        super(context, objects, clickListener, longClickListener);
        mcontext = context;
        dbs = AppRoomDatabase.getDatabase(context);
    }

    public PartidaPontosAdapter(Context context, List<PartidaPontos> objects,
                                RecyclerViewListenerHack.OnClickListener clickListener,
                                RecyclerViewListenerHack.OnLongClickListener longClickListener,
                                long _jogadorID) {
        super(context, objects, clickListener, longClickListener);
        mcontext = context;
        dbs = AppRoomDatabase.getDatabase(context);
        jogadorID = _jogadorID;
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View itemView = mLayoutInflater.inflate(R.layout.item_partida_pontos_jogados, parent, false);
        return new ViewHolder(itemView);
    }

    @Override
    public void onBindViewHolder(ViewHolder holder, int position) {

        PartidaPontos partidaPontos = mList.get(position);

        holder.viewID.setText(String.valueOf(partidaPontos.PartidaJogadaID));

        holder.viewTime1Nome.setText(partidaPontos.NomeTime1 + ": ");
        holder.viewTime1Pontos.setText(String.valueOf(partidaPontos.PontosTime1));
        holder.viewTime1Partidas.setText(String.valueOf(partidaPontos.VitoriasTime1));

        holder.viewTime2Nome.setText(partidaPontos.NomeTime2 + ": ");
        holder.viewTime2Pontos.setText(String.valueOf(partidaPontos.PontosTime2));
        holder.viewTime2Partidas.setText(String.valueOf(partidaPontos.VitoriasTime2));

        holder.viewJogadorNome.setText(partidaPontos.JogadorNome != null
                ? partidaPontos.JogadorNome : mcontext.getString(R.string.jogador_excluido));
        holder.viewJogadorPontos.setText(String.valueOf(partidaPontos.JogadorPontos));
        holder.viewJogadorPartidas.setText(String.valueOf(partidaPontos.JogadorPartidas));

        TypedValue typedValue = new TypedValue();
        mcontext.getTheme().resolveAttribute(R.attr.textColor, typedValue, true);
        int textColor = ContextCompat.getColor(mcontext, typedValue.resourceId);

        mcontext.getTheme().resolveAttribute(R.attr.textColorPositivo, typedValue, true);
        int textColorPositivo = ContextCompat.getColor(mcontext, typedValue.resourceId);

        mcontext.getTheme().resolveAttribute(R.attr.textColorNegativo, typedValue, true);
        int textColorNegativo = ContextCompat.getColor(mcontext, typedValue.resourceId);

        mcontext.getTheme().resolveAttribute(R.attr.fundoPrincipal, typedValue, true);
        int fundoPrincipal = ContextCompat.getColor(mcontext, typedValue.resourceId);

        mcontext.getTheme().resolveAttribute(R.attr.fundoAlternativo, typedValue, true);
        int fundoAlternativo = ContextCompat.getColor(mcontext, typedValue.resourceId);

        mcontext.getTheme().resolveAttribute(R.attr.fundoDestacado, typedValue, true);
        int fundoDestacado = ContextCompat.getColor(mcontext, typedValue.resourceId);


        if (partidaPontos.Vitoria) {
            holder.viewPonto.setText("+" + String.valueOf(partidaPontos.Pontos));
            holder.viewPonto.setTextColor(textColorPositivo);
        } else {
            holder.viewPonto.setText("-" + String.valueOf(partidaPontos.Pontos));
            holder.viewPonto.setTextColor(textColorNegativo);
        }
        if (partidaPontos.JogadorPontos < 0)
            holder.viewJogadorPontos.setTextColor(textColorNegativo);
        else
            holder.viewJogadorPontos.setTextColor(textColor);

        if (partidaPontos.JogadorPartidas < 0)
            holder.viewJogadorPartidas.setTextColor(textColorNegativo);
        else
            holder.viewJogadorPartidas.setTextColor(textColor);

        int fundo;
        if (partidaPontos.JogadorID == jogadorID) {
            fundo = fundoDestacado;
        } else if (partidaPontos.TimeID == getTime1ID(partidaPontos.PartidaID)) {
            fundo = fundoAlternativo;
        } else {
            fundo = fundoPrincipal;
        }
        holder.viewItem.setBackgroundColor(fundo);

        //quem pediu truco/seis/nove/doze na mão, com o mesmo fundo da linha
        String pedidos = getTextoPedidos(partidaPontos.PartidaJogadaID);
        holder.viewPedidos.setText(pedidos);
        holder.viewPedidos.setBackgroundColor(fundo);
        holder.viewPedidos.setVisibility(pedidos.isEmpty() ? View.GONE : View.VISIBLE);

        if (partidaPontos.PontosTime1 >= 12 || partidaPontos.PontosTime2 >= 12) {
            holder.viewLinha.setVisibility(View.VISIBLE);

            holder.viewTime1Nome.setTypeface(null, Typeface.BOLD);
            holder.viewTime1Pontos.setTypeface(null, Typeface.BOLD);
            holder.viewTime1Partidas.setTypeface(null, Typeface.BOLD);

            holder.viewTime2Nome.setTypeface(null, Typeface.BOLD);
            holder.viewTime2Pontos.setTypeface(null, Typeface.BOLD);
            holder.viewTime2Partidas.setTypeface(null, Typeface.BOLD);

            holder.viewJogadorNome.setTypeface(null, Typeface.BOLD);
            holder.viewJogadorPontos.setTypeface(null, Typeface.BOLD);
            holder.viewJogadorPartidas.setTypeface(null, Typeface.BOLD);
            holder.viewPonto.setTypeface(null, Typeface.BOLD);

            if (partidaPontos.PontosTime1 >= 12) {
                holder.viewTime1Partidas.setText(String.valueOf(partidaPontos.VitoriasTime1 + 1));

                holder.viewTime1Nome.setTextColor(textColorPositivo);
                holder.viewTime1Pontos.setTextColor(textColorPositivo);
                holder.viewTime1Partidas.setTextColor(textColorPositivo);

                holder.viewTime2Nome.setTextColor(textColorNegativo);
                holder.viewTime2Pontos.setTextColor(textColorNegativo);
                holder.viewTime2Partidas.setTextColor(textColorNegativo);

            } else {
                holder.viewTime2Partidas.setText(String.valueOf(partidaPontos.VitoriasTime2 + 1));

                holder.viewTime2Nome.setTextColor(textColorPositivo);
                holder.viewTime2Pontos.setTextColor(textColorPositivo);
                holder.viewTime2Partidas.setTextColor(textColorPositivo);

                holder.viewTime1Nome.setTextColor(textColorNegativo);
                holder.viewTime1Pontos.setTextColor(textColorNegativo);
                holder.viewTime1Partidas.setTextColor(textColorNegativo);

            }
        } else {
            //reset
            holder.viewLinha.setVisibility(View.GONE);

            holder.viewTime1Nome.setTextColor(textColor);
            holder.viewTime1Pontos.setTextColor(textColor);
            holder.viewTime1Partidas.setTextColor(textColor);

            holder.viewTime2Nome.setTextColor(textColor);
            holder.viewTime2Pontos.setTextColor(textColor);
            holder.viewTime2Partidas.setTextColor(textColor);

            holder.viewTime1Nome.setTypeface(null, Typeface.NORMAL);
            holder.viewTime1Pontos.setTypeface(null, Typeface.NORMAL);
            holder.viewTime1Partidas.setTypeface(null, Typeface.NORMAL);
            holder.viewTime2Nome.setTypeface(null, Typeface.NORMAL);
            holder.viewTime2Pontos.setTypeface(null, Typeface.NORMAL);
            holder.viewTime2Partidas.setTypeface(null, Typeface.NORMAL);
            holder.viewJogadorNome.setTypeface(null, Typeface.NORMAL);
            holder.viewJogadorPontos.setTypeface(null, Typeface.NORMAL);
            holder.viewJogadorPartidas.setTypeface(null, Typeface.NORMAL);
            holder.viewPonto.setTypeface(null, Typeface.NORMAL);
        }
    }

    private long getTime1ID(long partidaID) {
        Long time1ID = time1PorPartida.get(partidaID);
        if (time1ID == null) {
            Partida partida = dbs.partidaDAO().getPartida(partidaID);
            time1ID = (partida != null) ? partida.getTime1ID() : 0L;
            time1PorPartida.put(partidaID, time1ID);
        }
        return time1ID;
    }

    /**
     * Monta o texto dos pedidos da mão, ex.: "Truco: Juliano · Seis: Zé"; vazio se não houve pedido.
     */
    private String getTextoPedidos(long partidaJogadaID) {
        List<String> itens = new ArrayList<>();
        for (PedidoTruco pedido : dbs.pedidoTrucoDAO().getByPartidaJogada(partidaJogadaID)) {
            Jogador jogador = dbs.jogadorDAO().getJogador(pedido.getJogadorID());
            String nome = (jogador != null) ? jogador.getNome() : mcontext.getString(R.string.jogador_excluido);
            itens.add(mcontext.getString(R.string.pedido_item, getNomePedido(pedido.getPontos()), nome));
        }
        return String.join(mcontext.getString(R.string.pedido_separador), itens);
    }

    private String getNomePedido(int pontos) {
        if (pontos == PedidoTruco.TRUCO)
            return mcontext.getString(R.string.truco);
        else if (pontos == PedidoTruco.SEIS)
            return mcontext.getString(R.string.seis);
        else if (pontos == PedidoTruco.NOVE)
            return mcontext.getString(R.string.nove);
        else
            return mcontext.getString(R.string.doze);
    }

    @Override
    public int getItemCount() {
        return mList.size();
    }

    public class ViewHolder extends GenericViewHolder {

        private TextView viewTime1Nome, viewTime1Pontos, viewTime1Partidas,
                viewTime2Nome, viewTime2Pontos, viewTime2Partidas,
                viewJogadorNome, viewJogadorPontos, viewJogadorPartidas,
                viewID, viewPonto, viewPedidos;
        private View viewLinha, viewItem;


        public ViewHolder(View itemView) {
            super(itemView);


            viewID = itemView.findViewById(R.id.item_partida_pontos_id);

            viewTime1Nome = itemView.findViewById(R.id.item_partida_pontos_time1_nome);
            viewTime1Pontos = itemView.findViewById(R.id.item_partida_pontos_time1_pontos);
            viewTime1Partidas = itemView.findViewById(R.id.item_partida_pontos_time1_partidas);

            viewTime2Nome = itemView.findViewById(R.id.item_partida_pontos_time2_nome);
            viewTime2Pontos = itemView.findViewById(R.id.item_partida_pontos_time2_pontos);
            viewTime2Partidas = itemView.findViewById(R.id.item_partida_pontos_time2_partidas);

            viewJogadorNome = itemView.findViewById(R.id.item_partida_pontos_jogador_nome);
            viewJogadorPontos = itemView.findViewById(R.id.item_partida_pontos_jogador_pontos);
            viewJogadorPartidas = itemView.findViewById(R.id.item_partida_pontos_jogador_partidas);

            viewLinha = itemView.findViewById(R.id.item_partida_pontos_linha);
            viewPonto = itemView.findViewById(R.id.item_partida_pontos_partida_ponto);
            viewItem = itemView.findViewById(R.id.item_partida_pontos);
            viewPedidos = itemView.findViewById(R.id.item_partida_pontos_pedidos);


        }

        @Override
        public void onClick(View view) {
            PartidaPontosAdapter.this.onClick(view, getAdapterPosition());
        }

    }
}
