package br.com.aj.truco.ui;

import android.os.Bundle;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;

import br.com.aj.truco.R;
import br.com.aj.truco.databinding.FragmentDestaquesBinding;
import br.com.aj.truco.util.BaseFragment;
import br.com.aj.truco.util.CompartilharUtil;
import br.com.aj.truco.util.DestaquesUtil;

///Todos os destaques com a explicação de cada um, para mandar uma vez no grupo (em texto)
public class DestaquesFragment extends BaseFragment {

    private FragmentDestaquesBinding binding;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentDestaquesBinding.inflate(inflater, container, false);

        StringBuilder texto = new StringBuilder(getString(R.string.destaques_legenda_titulo));
        adicionarSecao(texto, R.string.destaques_jogadores, false);
        adicionarSecao(texto, R.string.destaques_times, true);

        binding.destaquesCompartilhar.setOnClickListener(v ->
                CompartilharUtil.compartilharTexto(requireActivity(), texto.toString()));
        return binding.getRoot();
    }

    /** Título da seção e uma linha por destaque (na tela e no texto compartilhado). */
    private void adicionarSecao(StringBuilder texto, int titulo, boolean deTime) {
        TextView secao = novoTexto(getString(titulo), 18);
        secao.setTypeface(null, android.graphics.Typeface.BOLD);
        secao.setPadding(0, dp(16), 0, dp(4));
        binding.destaquesLista.addView(secao);
        texto.append("\n\n").append(getString(titulo));

        for (DestaquesUtil.Tipo tipo : DestaquesUtil.TIPOS) {
            if (tipo.deTime != deTime)
                continue;
            String linha = DestaquesUtil.explicacao(requireContext(), tipo);
            TextView item = novoTexto(linha, 15);
            item.setPadding(0, dp(6), 0, dp(6));
            binding.destaquesLista.addView(item);
            texto.append("\n").append(linha);
        }
    }

    private TextView novoTexto(String texto, int tamanhoSp) {
        TextView view = new TextView(requireContext());
        view.setText(texto);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, tamanhoSp);
        return view;
    }

    private int dp(int valor) {
        return (int) (valor * getResources().getDisplayMetrics().density);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
