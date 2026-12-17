package br.com.aj.truco.ui;

import android.content.DialogInterface;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.color.MaterialColors;

import java.util.ArrayList;
import java.util.List;

import br.com.aj.truco.R;
import br.com.aj.truco.adapter.TimesAdapter;
import br.com.aj.truco.classe.Partida;
import br.com.aj.truco.classe.Time;
import br.com.aj.truco.dao.AppRoomDatabase;
import br.com.aj.truco.databinding.FragmentTimesBinding;
import br.com.aj.truco.generic.RecyclerViewListenerHack;
import br.com.aj.truco.util.CorTimeUtil;
import br.com.aj.truco.util.PartidaUtil;
import br.com.aj.truco.util.SharedPreferencesUtil;


public class TimesFragment extends Fragment {

    /** Argumento: abre a tela já no modo Escolher times. */
    public static final String ARG_ESCOLHER = "escolher_times";

    private FragmentTimesBinding binding;
    //modo Escolher times: os escolhidos (o primeiro será o Time 1) só vão para o banco no Confirmar
    private boolean escolhendo = false;
    private final List<Long> escolhidos = new ArrayList<>();
    private List<Time> times = new ArrayList<>();
    //tocou em Escolher times sem 2 times: ao salvar o que faltava, entra na escolha
    private boolean escolherDepois = false;
    private ColorStateList corDicaPadrao;
    private RecyclerView recyclerView;
    private TimesAdapter adapter;
    private AppRoomDatabase dbs;
    private Time timeNovo;
    private int corSelecionada;


    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        binding = FragmentTimesBinding.inflate(inflater, container, false);

        dbs = AppRoomDatabase.getDatabase(getContext());

        recyclerView = binding.timesRecycleview;

        LinearLayoutManager linearLayoutManager = new LinearLayoutManager(getActivity());
        linearLayoutManager.setOrientation(LinearLayoutManager.VERTICAL);
        recyclerView.setLayoutManager(linearLayoutManager);
        recyclerView.setHasFixedSize(true);

        binding.buttonNovo.setOnClickListener(novoClick);
        binding.timesGravar.setOnClickListener(timesGravarClick);
        binding.timesDeletar.setOnClickListener(timesDeletarClick);
        binding.timesCancelar.setOnClickListener(timessCancelarClick);
        binding.buttonEscolher.setOnClickListener(v -> EscolherOuCadastrar());
        corDicaPadrao = binding.timesDica.getTextColors();
        binding.buttonConfirmarTimes.setOnClickListener(v -> ConfirmarTimes());
        binding.buttonCancelarTimes.setOnClickListener(v -> SairEscolha());

        carregar();

        //vindo do placar sem partida (uma vez só): escolhe os times ou, com menos de 2, cadastra
        if (getArguments() != null && getArguments().getBoolean(ARG_ESCOLHER)) {
            getArguments().remove(ARG_ESCOLHER);
            EscolherOuCadastrar();
        }

        return binding.getRoot();

    }


    private void carregar() {
        times = dbs.timeDAO().getAll();
        if (escolhendo)
            MarcarEscolhidos();
        adapter = new TimesAdapter(getActivity(), times, listClickListener, listLongClickListener);
        recyclerView.setAdapter(adapter);
        AtualizarDica();
    }

    /** Com 2 times ou mais, entra na escolha; senão abre o cadastro (e escolhe depois). */
    private void EscolherOuCadastrar() {
        if (times.size() >= 2) {
            EntrarEscolha();
        } else {
            escolherDepois = true;
            novoClick.onClick(binding.buttonNovo);
        }
    }

    /**
     * Com menos de 2 times, a dica vira um aviso em destaque (visível também no cadastro);
     * senão mostra a dica da tela ou a instrução da escolha.
     */
    private void AtualizarDica() {
        int faltam = 2 - times.size();
        if (faltam > 0) {
            binding.timesDica.setText(faltam == 2 ? R.string.times_minimo_nenhum : R.string.times_minimo_falta_um);
            binding.timesDica.setTextColor(MaterialColors.getColor(binding.timesDica, androidx.appcompat.R.attr.colorPrimary));
            binding.timesDica.setTypeface(null, Typeface.BOLD);
        } else {
            binding.timesDica.setText(escolhendo ? R.string.escolher_times_instrucao : R.string.dica_times);
            binding.timesDica.setTextColor(corDicaPadrao);
            binding.timesDica.setTypeface(null, Typeface.NORMAL);
        }
    }

    /** Abre ou fecha o formulário do time; com ele aberto, os botões flutuantes somem. */
    private void MostrarFormulario(boolean aberto) {
        binding.timesNovoTime.setVisibility(aberto ? View.VISIBLE : View.GONE);
        //o aviso de "pelo menos 2 times" fica visível também no cadastro
        binding.timesDica.setVisibility(!aberto || times.size() < 2 ? View.VISIBLE : View.GONE);
        int normal = !aberto && !escolhendo ? View.VISIBLE : View.GONE;
        int escolha = !aberto && escolhendo ? View.VISIBLE : View.GONE;
        binding.buttonNovo.setVisibility(normal);
        binding.buttonEscolher.setVisibility(normal);
        binding.buttonConfirmarTimes.setVisibility(escolha);
        binding.buttonCancelarTimes.setVisibility(escolha);
    }

    /** Modo Escolher times: desmarca os ativos (só na tela) e espera dois toques. */
    private void EntrarEscolha() {
        escolhendo = true;
        escolhidos.clear();
        binding.buttonNovo.setVisibility(View.GONE);
        binding.buttonEscolher.setVisibility(View.GONE);
        binding.buttonConfirmarTimes.setVisibility(View.VISIBLE);
        binding.buttonCancelarTimes.setVisibility(View.VISIBLE);
        carregar();
        AtualizarConfirmar();
    }

    /** Sai do modo de escolha sem gravar: a tela volta a mostrar os ativos do banco. */
    private void SairEscolha() {
        escolhendo = false;
        escolhidos.clear();
        binding.buttonNovo.setVisibility(View.VISIBLE);
        binding.buttonEscolher.setVisibility(View.VISIBLE);
        binding.buttonConfirmarTimes.setVisibility(View.GONE);
        binding.buttonCancelarTimes.setVisibility(View.GONE);
        carregar();
    }

    /** Mostra os escolhidos como ativos (1 e 2), sem gravar. */
    private void MarcarEscolhidos() {
        for (Time time : times) {
            int posicao = escolhidos.indexOf(time.getTimeID());
            time.setAtivo(posicao >= 0);
            time.setOrdem(posicao + 1);
        }
    }

    private void AtualizarConfirmar() {
        binding.buttonConfirmarTimes.setEnabled(escolhidos.size() == 2);
    }

    /**
     * Grava os dois times. Sem partida em andamento, abre Jogadores já no Montar mesa; com
     * partida, o time que saiu é trocado na partida e os jogadores continuam.
     */
    private void ConfirmarTimes() {
        Time primeiro = dbs.timeDAO().getTime(escolhidos.get(0));
        Time segundo = dbs.timeDAO().getTime(escolhidos.get(1));
        if (primeiro == null || segundo == null)
            return;
        boolean emAndamento = PartidaUtil.escolherTimes(requireContext(), primeiro, segundo);
        SairEscolha();
        avisarMesmaCor();
        if (!emAndamento) {
            Bundle argumentos = new Bundle();
            argumentos.putBoolean(JogadoresFragment.ARG_MONTAR_MESA, true);
            Navigation.findNavController(requireView()).navigate(R.id.nav_jogadores, argumentos);
        }
    }

    /**
     * Avisa (sem bloquear) quando os dois times ativos ficam com a mesma cor.
     */
    private void avisarMesmaCor() {
        List<Time> ativos = dbs.timeDAO().getAtivos();
        if (ativos.size() < 2)
            return;
        int cor1 = CorTimeUtil.getCor(getContext(), ativos.get(0));
        int cor2 = CorTimeUtil.getCor(getContext(), ativos.get(1));
        if (cor1 != 0 && cor1 == cor2)
            Toast.makeText(getContext(), R.string.aviso_mesma_cor, Toast.LENGTH_LONG).show();
    }

    /**
     * Monta os círculos da paleta; a cor selecionada mostra o ✓. Tocar na selecionada tira a seleção
     * (o time volta a usar a cor padrão pela ordem).
     */
    private void montarCores() {
        LinearLayout layoutCores = binding.timesCores;
        layoutCores.removeAllViews();

        float densidade = getResources().getDisplayMetrics().density;
        int tamanho = (int) (36 * densidade);
        int margem = (int) (6 * densidade);
        int espaco = (int) (6 * densidade);

        for (int indice = 1; indice <= CorTimeUtil.CORES.length; indice++) {
            final int cor = indice;

            ImageView circulo = new ImageView(getContext());
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(tamanho, tamanho);
            params.setMarginStart(margem);
            circulo.setLayoutParams(params);
            circulo.setPadding(espaco, espaco, espaco, espaco);
            circulo.setBackgroundResource(R.drawable.circulo_cor);
            circulo.setBackgroundTintList(ColorStateList.valueOf(CorTimeUtil.getCorPorIndice(getContext(), cor)));
            circulo.setContentDescription(getString(R.string.cor) + " " + cor);
            if (cor == corSelecionada)
                circulo.setImageResource(R.drawable.baseline_check_24);

            circulo.setOnClickListener(v -> {
                corSelecionada = (corSelecionada == cor) ? 0 : cor;
                montarCores();
            });

            layoutCores.addView(circulo);
        }
    }

    private RecyclerViewListenerHack.OnClickListener listClickListener = new RecyclerViewListenerHack.OnClickListener<Time>() {
        @Override
        public void onClickListener(View view, int position, Time time) {
            //fora do modo de escolha, tocar não muda nada (segurar edita)
            if (!escolhendo) {
                Toast.makeText(getContext(), R.string.dica_escolher_times, Toast.LENGTH_SHORT).show();
                return;
            }
            if (escolhidos.contains(time.getTimeID()))
                escolhidos.remove(time.getTimeID());
            else if (escolhidos.size() < 2)
                escolhidos.add(time.getTimeID());
            else
                return;
            MarcarEscolhidos();
            adapter.notifyItemRangeChanged(0, times.size());
            AtualizarConfirmar();
        }
    };

    private RecyclerViewListenerHack.OnLongClickListener listLongClickListener = new RecyclerViewListenerHack.OnLongClickListener<Time>() {
        @Override
        public void onLongPressClickListener(View view, int position, Time time) {
            timeNovo = time;
            MostrarFormulario(true);
            binding.timesNome.setText(timeNovo.getNome());
            corSelecionada = timeNovo.getCor();
            //o "+ Novo time" esconde o Excluir; editando um time existente, ele volta
            binding.timesDeletar.setVisibility(View.VISIBLE);
            montarCores();
        }
    };

    private View.OnClickListener novoClick = new View.OnClickListener() {
        @Override
        public void onClick(View v) {
            timeNovo = new Time();
            binding.timesNome.setText("");
            MostrarFormulario(true);
            corSelecionada = 0;
            montarCores();
            binding.timesDeletar.setVisibility(View.GONE);
        }
    };
    private View.OnClickListener timesGravarClick = new View.OnClickListener() {
        @Override
        public void onClick(View v) {

            if (timeNovo == null)
                timeNovo = new Time();

            timeNovo.setNome(binding.timesNome.getText().toString());
            timeNovo.setCor(corSelecionada);

            if (timeNovo.getTimeID() == 0) {
                dbs.timeDAO().insert(timeNovo);
            } else {
                dbs.timeDAO().update(timeNovo);
            }

//se tiver uma partida iniciada, atualiza o nome do time
            long partidaID = SharedPreferencesUtil.getAppSharedPreferences(getContext()).getLong(SharedPreferencesUtil.KEY_PARTIDAID_ATIVA, 0);
            if (partidaID > 0) {
                Partida partida = dbs.partidaDAO().getPartida(partidaID);
                //só pergunta se o time está na partida ativa e o nome mudou
                String nomeNaPartida = null;
                if (partida != null && timeNovo.getTimeID() == partida.getTime1ID())
                    nomeNaPartida = partida.getNomeTime1();
                else if (partida != null && timeNovo.getTimeID() == partida.getTime2ID())
                    nomeNaPartida = partida.getNomeTime2();
                if (partida != null && timeNovo.getTimeID() != 0
                        && (partida.getTime1ID() == timeNovo.getTimeID() || partida.getTime2ID() == timeNovo.getTimeID())
                        && !timeNovo.getNome().equals(nomeNaPartida)) {
                    new android.app.AlertDialog.Builder(getContext())
                            .setMessage(getString(R.string.msg_dialog_alterar_time))
                            .setCancelable(false)
                            .setNegativeButton(R.string.nao, null)
                            .setPositiveButton(R.string.sim, new DialogInterface.OnClickListener() {
                                @Override
                                public void onClick(DialogInterface dialogInterface, int i) {

                                    if (timeNovo.getTimeID() == partida.getTime1ID()) {
                                        partida.setNomeTime1(timeNovo.getNome());
                                    } else if (timeNovo.getTimeID() == partida.getTime2ID()) {
                                        partida.setNomeTime2(timeNovo.getNome());
                                    }
                                    dbs.partidaDAO().update(partida);
                                }
                            }).show();
                }
            }

            carregar();
            MostrarFormulario(false);
            avisarMesmaCor();
            //veio do Escolher times e agora há 2 times: segue para a escolha
            if (escolherDepois && times.size() >= 2) {
                escolherDepois = false;
                EntrarEscolha();
            }

        }
    };
    private View.OnClickListener timesDeletarClick = new View.OnClickListener() {
        @Override
        public void onClick(View v) {
            if (timeNovo != null) {

                long jogadas = dbs.timeDAO().getCountByTime(timeNovo.getTimeID());

                new android.app.AlertDialog.Builder(getContext())
                        .setMessage(getString(jogadas > 0 ? R.string.msg_dialog_exclusao_time_registro : R.string.msg_dialog_exclusao_time))
                        .setCancelable(false)
                        .setNegativeButton(R.string.cancelar, null)
                        .setPositiveButton(R.string.ok, new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialogInterface, int i) {

                                dbs.timeDAO().delete(timeNovo);

                                carregar();
                                MostrarFormulario(false);
                            }
                        }).show();


            } else {
                Toast.makeText(getContext(), "Erro o excluir time", Toast.LENGTH_LONG).show();
            }
        }
    };
    private View.OnClickListener timessCancelarClick = new View.OnClickListener() {
        @Override
        public void onClick(View v) {
            escolherDepois = false;
            carregar();
            MostrarFormulario(false);
        }
    };
}