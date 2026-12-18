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

///Todos os destaques com a explicação de cada um, para mandar uma vez no grupo (como imagem)
public class DestaquesFragment extends BaseFragment {

    private FragmentDestaquesBinding binding;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentDestaquesBinding.inflate(inflater, container, false);

        adicionarSecao(R.string.destaques_jogadores, false);
        adicionarSecao(R.string.destaques_times, true);

        binding.destaquesCompartilhar.setOnClickListener(v ->
                CompartilharUtil.compartilharImagem(requireActivity(), binding.destaquesConteudo));
        return binding.getRoot();
    }

    /** Título da seção e uma linha por destaque. */
    private void adicionarSecao(int titulo, boolean deTime) {
        TextView secao = novoTexto(getString(titulo), 18);
        secao.setTypeface(null, android.graphics.Typeface.BOLD);
        secao.setPadding(0, dp(16), 0, dp(4));
        binding.destaquesLista.addView(secao);

        for (DestaquesUtil.Tipo tipo : DestaquesUtil.TIPOS) {
            if (tipo.deTime != deTime)
                continue;
            String linha = DestaquesUtil.explicacao(requireContext(), tipo);
            TextView item = novoTexto(linha, 15);
            item.setPadding(0, dp(6), 0, dp(6));
            binding.destaquesLista.addView(item);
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
