package br.com.aj.truco.adapter;

import android.content.Context;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import br.com.aj.truco.util.DestaquesUtil;
import br.com.aj.truco.R;
import br.com.aj.truco.classe.Jogador;
import br.com.aj.truco.classe.PartidaJogador;
import br.com.aj.truco.classe.PedidoTrucoResumo;
import br.com.aj.truco.dao.AppRoomDatabase;
import br.com.aj.truco.generic.GenericAdapter;
import br.com.aj.truco.generic.GenericViewHolder;
import br.com.aj.truco.generic.RecyclerViewListenerHack;

public class PartidaJogadoresAdapter extends GenericAdapter<PartidaJogador, PartidaJogadoresAdapter.ViewHolder> {

    AppRoomDatabase dbs;
    Context mcontext;
    private boolean mostrarQuedas = false;

    public void setMostrarQuedas(boolean mostrarQuedas) {
        this.mostrarQuedas = mostrarQuedas;
    }

    private DestaquesUtil destaques;

    /** Selos de destaque (👑 🎯 ⬆) ao lado do nome dos jogadores destacados. */
    public void setDestaques(DestaquesUtil destaques) {
        this.destaques = destaques;
    }

    //azul e vermelho do tema (saldo e trucada)
    private int corPositiva, corNegativa;

    private void lerCores() {
        TypedValue typedValue = new TypedValue();
        mcontext.getTheme().resolveAttribute(R.attr.textColorPositivo, typedValue, true);
        corPositiva = ContextCompat.getColor(mcontext, typedValue.resourceId);
        mcontext.getTheme().resolveAttribute(R.attr.textColorNegativo, typedValue, true);
        corNegativa = ContextCompat.getColor(mcontext, typedValue.resourceId);
    }

    private final Map<Long, PedidoTrucoResumo> pedidos = new HashMap<>();

    public void setPedidos(List<PedidoTrucoResumo> resumos) {
        pedidos.clear();
        if (resumos != null)
            for (PedidoTrucoResumo resumo : resumos)
                pedidos.put(resumo.JogadorID, resumo);
    }

    public PartidaJogadoresAdapter(Context context, List<PartidaJogador> objects) {
        super(context, objects);
        mcontext = context;
        dbs = AppRoomDatabase.getDatabase(context);
        lerCores();
    }

    public PartidaJogadoresAdapter(Context context, List<PartidaJogador> objects, RecyclerViewListenerHack.OnClickListener clickListener, RecyclerViewListenerHack.OnLongClickListener longClickListener) {
        super(context, objects, clickListener, longClickListener);
        mcontext = context;
        dbs = AppRoomDatabase.getDatabase(context);
        lerCores();

    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View itemView = mLayoutInflater.inflate(R.layout.item_partida_jogador, parent, false);
        return new ViewHolder(itemView);
    }

    @Override
    public void onBindViewHolder(ViewHolder holder, int position) {
        PartidaJogador partidaJogador = mList.get(position);


        Jogador jogador = dbs.jogadorDAO().getJogador(partidaJogador.getJogadorID());

        if (jogador != null) {
            String selos = destaques == null ? "" : destaques.selos(jogador.getJogadorID());
            if (selos.isEmpty())
                holder.viewNomeJogador.setText(jogador.getNome());
            else
                holder.viewNomeJogador.setText(mcontext.getString(R.string.nome_com_selos, jogador.getNome(), selos));
        }
        else
            holder.viewNomeJogador.setText(R.string.jogador_excluido);

        holder.viewPontosVitoria.setText(String.valueOf(partidaJogador.getPontosGanhos()));
        holder.viewPontosDerrota.setText(String.valueOf(partidaJogador.getPontosPerdidos()));
        holder.viewPontosSaldo.setText(String.valueOf(partidaJogador.SaldoPontos()));

        int textColorPositivo = corPositiva;
        int textColorNegativo = corNegativa;

        if ((partidaJogador.SaldoPontos()) < 0)
            holder.viewPontosSaldo.setTextColor(textColorNegativo);
        else if ((partidaJogador.SaldoPontos()) > 0)
            holder.viewPontosSaldo.setTextColor(textColorPositivo);

        holder.viewPartidasVitoria.setText(String.valueOf(partidaJogador.getVitoria()));
        holder.viewPartidasDerrota.setText(String.valueOf(partidaJogador.getDerrota()));
        holder.viewPartidasSaldo.setText(String.valueOf(partidaJogador.SaldoVitorias()));
        if ((partidaJogador.SaldoVitorias()) < 0)
            holder.viewPartidasSaldo.setTextColor(textColorNegativo);
        else if ((partidaJogador.SaldoVitorias()) > 0)
            holder.viewPartidasSaldo.setTextColor(textColorPositivo);

        preencherPedidos(holder, pedidos.get(partidaJogador.getJogadorID()));

        holder.layoutQuedas.setVisibility(mostrarQuedas ? View.VISIBLE : View.GONE);
        holder.viewQuedasVitoria.setText(String.valueOf(partidaJogador.getQuedasGanhas()));
        holder.viewQuedasDerrota.setText(String.valueOf(partidaJogador.getQuedasPerdidas()));
        holder.viewQuedasSaldo.setText(String.valueOf(partidaJogador.SaldoQuedas()));
        if (partidaJogador.SaldoQuedas() < 0)
            holder.viewQuedasSaldo.setTextColor(textColorNegativo);
        else if (partidaJogador.SaldoQuedas() > 0)
            holder.viewQuedasSaldo.setTextColor(textColorPositivo);


    }

    /**
     * Mostra a trucada (ganhou/perdeu, só pedidos aceitos) de truco, seis, nove e doze, e todas as
     * trucadas (pedidas/correram) quando houve corrida; esconde o bloco se não houver pedidos.
     */
    private void preencherPedidos(ViewHolder holder, PedidoTrucoResumo resumo) {
        boolean temPedidos = (resumo != null && resumo.temPedidos());
        holder.layoutPedidos.setVisibility(temPedidos ? View.VISIBLE : View.GONE);
        if (!temPedidos)
            return;

        //nenhum pedido aceito: no lugar da Trucada, quantas não foram aceitas
        boolean semAceitos = resumo.aceitos() == 0;
        holder.viewTrucadaTitulo.setVisibility(semAceitos ? View.GONE : View.VISIBLE);
        holder.layoutTrucadaGrade.setVisibility(semAceitos ? View.GONE : View.VISIBLE);
        holder.viewTrucadaNenhuma.setVisibility(semAceitos ? View.VISIBLE : View.GONE);
        if (semAceitos)
            holder.viewTrucadaNenhuma.setText(mcontext.getResources().getQuantityString(
                    R.plurals.trucadas_nenhuma_aceita, resumo.total(), resumo.total()));

        holder.viewPedidosTruco.setText(trucada(resumo.trucoAceitosGanhos(), resumo.trucoAceitosPerdidos()));
        holder.viewPedidosSeis.setText(trucada(resumo.seisAceitosGanhos(), resumo.seisAceitosPerdidos()));
        holder.viewPedidosNove.setText(trucada(resumo.noveAceitosGanhos(), resumo.noveAceitosPerdidos()));
        holder.viewPedidosDoze.setText(trucada(resumo.dozeAceitosGanhos(), resumo.dozeAceitosPerdidos()));

        //sem pedido aceito, o aviso já diz tudo: não mostra todas as trucadas
        boolean houveCorrida = resumo.Corridas > 0 && !semAceitos;
        holder.layoutPedidosTodos.setVisibility(houveCorrida ? View.VISIBLE : View.GONE);
        if (!houveCorrida)
            return;
        holder.viewTodosTruco.setText(mcontext.getString(R.string.pedidos_valor, resumo.Truco, resumo.TrucoCorridos));
        holder.viewTodosSeis.setText(mcontext.getString(R.string.pedidos_valor, resumo.Seis, resumo.SeisCorridos));
        holder.viewTodosNove.setText(mcontext.getString(R.string.pedidos_valor, resumo.Nove, resumo.NoveCorridos));
        holder.viewTodosDoze.setText(mcontext.getString(R.string.pedidos_valor, resumo.Doze, resumo.DozeCorridos));
    }

    /** "ganhou/perdeu": ganhou em azul e perdeu em vermelho quando maiores que zero. */
    private CharSequence trucada(int ganhou, int perdeu) {
        String texto = mcontext.getString(R.string.pedidos_valor, ganhou, perdeu);
        SpannableStringBuilder sb = new SpannableStringBuilder(texto);
        int barra = texto.indexOf('/');
        if (barra < 0)
            return texto;
        if (ganhou > 0)
            sb.setSpan(new ForegroundColorSpan(corPositiva), 0, barra, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        if (perdeu > 0)
            sb.setSpan(new ForegroundColorSpan(corNegativa), barra + 1, texto.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return sb;
    }

    @Override
    public int getItemCount() {
        return mList.size();
    }

    public class ViewHolder extends GenericViewHolder {

        private TextView viewNomeJogador, viewPontosVitoria, viewPontosDerrota, viewPontosSaldo, viewPartidasVitoria, viewPartidasDerrota, viewPartidasSaldo, viewQuedasVitoria, viewQuedasDerrota, viewQuedasSaldo;
        private View layoutQuedas, layoutPedidos, layoutPedidosTodos, layoutTrucadaGrade;
        private TextView viewTrucadaTitulo, viewTrucadaNenhuma;
        private TextView viewPedidosTruco, viewPedidosSeis, viewPedidosNove, viewPedidosDoze;
        private TextView viewTodosTruco, viewTodosSeis, viewTodosNove, viewTodosDoze;


        public ViewHolder(View itemView) {
            super(itemView);

            viewNomeJogador = itemView.findViewById(R.id.item_partida_nome_jogador);

            viewPontosVitoria = itemView.findViewById(R.id.item_partida_pontos_vitoria);
            viewPontosDerrota = itemView.findViewById(R.id.item_partida_pontos_derrota);
            viewPontosSaldo = itemView.findViewById(R.id.item_partida_pontos_saldo);

            viewPartidasVitoria = itemView.findViewById(R.id.item_partida_partidas_vitoria);
            viewPartidasDerrota = itemView.findViewById(R.id.item_partida_partidas_derrota);
            viewPartidasSaldo = itemView.findViewById(R.id.item_partida_partidas_saldo);

            layoutQuedas = itemView.findViewById(R.id.item_partida_quedas);

            layoutPedidos = itemView.findViewById(R.id.item_partida_pedidos);
            viewPedidosTruco = itemView.findViewById(R.id.item_partida_pedidos_truco);
            viewPedidosSeis = itemView.findViewById(R.id.item_partida_pedidos_seis);
            viewPedidosNove = itemView.findViewById(R.id.item_partida_pedidos_nove);
            viewPedidosDoze = itemView.findViewById(R.id.item_partida_pedidos_doze);
            layoutPedidosTodos = itemView.findViewById(R.id.item_partida_pedidos_todos);
            viewTrucadaTitulo = itemView.findViewById(R.id.item_partida_trucada_titulo);
            layoutTrucadaGrade = itemView.findViewById(R.id.item_partida_trucada_grade);
            viewTrucadaNenhuma = itemView.findViewById(R.id.item_partida_trucada_nenhuma);
            viewTodosTruco = itemView.findViewById(R.id.item_partida_pedidos_todos_truco);
            viewTodosSeis = itemView.findViewById(R.id.item_partida_pedidos_todos_seis);
            viewTodosNove = itemView.findViewById(R.id.item_partida_pedidos_todos_nove);
            viewTodosDoze = itemView.findViewById(R.id.item_partida_pedidos_todos_doze);
            viewQuedasVitoria = itemView.findViewById(R.id.item_partida_quedas_vitoria);
            viewQuedasDerrota = itemView.findViewById(R.id.item_partida_quedas_derrota);
            viewQuedasSaldo = itemView.findViewById(R.id.item_partida_quedas_saldo);

        }

        @Override
        public void onClick(View view) {
            PartidaJogadoresAdapter.this.onClick(view, getAdapterPosition());
        }
    }
}
