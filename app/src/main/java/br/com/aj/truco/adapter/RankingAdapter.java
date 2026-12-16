package br.com.aj.truco.adapter;

import android.content.Context;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import java.util.List;

import br.com.aj.truco.R;
import br.com.aj.truco.classe.RankingJogador;
import br.com.aj.truco.generic.GenericAdapter;
import br.com.aj.truco.generic.GenericViewHolder;
import br.com.aj.truco.util.CorTimeUtil;

public class RankingAdapter extends GenericAdapter<RankingJogador, RankingAdapter.ViewHolder> {

    private final int textColor, textColorPositivo, textColorNegativo;

    public RankingAdapter(Context context, List<RankingJogador> objects) {
        super(context, objects);

        TypedValue typedValue = new TypedValue();
        context.getTheme().resolveAttribute(R.attr.textColor, typedValue, true);
        textColor = ContextCompat.getColor(context, typedValue.resourceId);
        context.getTheme().resolveAttribute(R.attr.textColorPositivo, typedValue, true);
        textColorPositivo = ContextCompat.getColor(context, typedValue.resourceId);
        context.getTheme().resolveAttribute(R.attr.textColorNegativo, typedValue, true);
        textColorNegativo = ContextCompat.getColor(context, typedValue.resourceId);
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View itemView = mLayoutInflater.inflate(R.layout.item_ranking, parent, false);
        return new ViewHolder(itemView);
    }

    @Override
    public void onBindViewHolder(ViewHolder holder, int position) {
        RankingJogador item = mList.get(position);

        holder.viewPosicao.setText(mContext.getString(R.string.ranking_posicao, position + 1));
        holder.viewNome.setText(item.Nome);
        holder.viewDetalhe.setText(item.Detalhe);

        //faixa com a cor do time atual do jogador
        int cor = CorTimeUtil.getCor(mContext, item.Time);
        if (cor != 0) {
            holder.viewCorTime.setBackgroundColor(cor);
            holder.viewCorTime.setVisibility(View.VISIBLE);
        } else {
            holder.viewCorTime.setVisibility(View.INVISIBLE);
        }

        if (item.Percentual) {
            holder.viewValor.setText(mContext.getString(R.string.ranking_percentual, item.Valor));
            holder.viewValor.setTextColor(item.Valor >= 50 ? textColorPositivo : textColorNegativo);
        } else if (item.Contagem) {
            holder.viewValor.setText(String.valueOf(item.Valor));
            holder.viewValor.setTextColor(item.Valor > 0 ? textColorPositivo : textColor);
        } else {
            holder.viewValor.setText(item.Valor > 0 ? "+" + item.Valor : String.valueOf(item.Valor));
            holder.viewValor.setTextColor(item.Valor > 0 ? textColorPositivo : item.Valor < 0 ? textColorNegativo : textColor);
        }
    }

    public class ViewHolder extends GenericViewHolder {

        private final TextView viewPosicao, viewNome, viewDetalhe, viewValor;
        private final View viewCorTime;

        public ViewHolder(View itemView) {
            super(itemView);
            viewPosicao = itemView.findViewById(R.id.item_ranking_posicao);
            viewNome = itemView.findViewById(R.id.item_ranking_nome);
            viewDetalhe = itemView.findViewById(R.id.item_ranking_detalhe);
            viewValor = itemView.findViewById(R.id.item_ranking_valor);
            viewCorTime = itemView.findViewById(R.id.item_ranking_cor_time);
        }
    }
}
