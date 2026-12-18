package br.com.aj.truco.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.view.OneShotPreDrawListener;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import br.com.aj.truco.adapter.JogadoresTimesAdapter;
import br.com.aj.truco.adapter.PartidaJogadoresAdapter;
import br.com.aj.truco.adapter.ResultadoPartidasAdapter;
import br.com.aj.truco.classe.Jogador;
import br.com.aj.truco.classe.Corrida;
import br.com.aj.truco.classe.Mao;
import br.com.aj.truco.classe.MaoDeOnze;
import br.com.aj.truco.classe.Partida;
import br.com.aj.truco.classe.PartidaJogada;
import br.com.aj.truco.classe.PartidaJogador;
import br.com.aj.truco.classe.PedidoTrucoResumo;
import br.com.aj.truco.classe.PartidaSelecao;
import br.com.aj.truco.dao.AppRoomDatabase;
import br.com.aj.truco.R;
import br.com.aj.truco.databinding.FragmentEstatisticaBinding;
import br.com.aj.truco.generic.RecyclerViewListenerHack;
import br.com.aj.truco.util.CompartilharUtil;
import br.com.aj.truco.util.CorTimeUtil;
import br.com.aj.truco.util.DestaquesUtil;
import br.com.aj.truco.util.PartidaUtil;
import br.com.aj.truco.util.SharedPreferencesUtil;
import br.com.aj.truco.util.TempoUtil;

public class EstatisticaFragment extends Fragment {

    //resumo da partida encerrada: mostrar esta partida e já abrir o compartilhar da imagem
    public static final String ARG_PARTIDA_ID = "partidaID";
    public static final String ARG_COMPARTILHAR = "compartilhar";

    //private EstatisticaViewModel estatisticaViewModel;
    private FragmentEstatisticaBinding binding;

    private RecyclerView recyclerView;
    private Activity activity;
    private PartidaJogadoresAdapter adapter;
    private ColorStateList corTextoPadrao;   //cor original do texto, para desfazer destaques


    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {

        //estatisticaViewModel = new ViewModelProvider(this).get(EstatisticaViewModel.class);

        binding = FragmentEstatisticaBinding.inflate(inflater, container, false);
        View root = binding.getRoot();

        activity = getActivity();

        recyclerView = binding.estatisticaRecycleview;

        AppRoomDatabase dbs = AppRoomDatabase.getDatabase(getContext());
        long partidaID = PartidaMostrada(dbs);

        corTextoPadrao = binding.time1Vitorias.getTextColors();
        Partida partida = dbs.partidaDAO().getPartida(partidaID);
        if (partida != null)
            binding.estatisticaPartidaText.setText(getString(R.string.partida_titulo, partida.getTitulo()));
        CarregarResumoPartida(dbs, partida);


        List<PartidaJogador> partidaJogadores = dbs.partidaJogadorDAO().getEstatisticaByPartida(partidaID);

        LinearLayoutManager linearLayoutManager = new LinearLayoutManager(activity);
        linearLayoutManager.setOrientation(LinearLayoutManager.VERTICAL);
        recyclerView.setLayoutManager(linearLayoutManager);
        recyclerView.setHasFixedSize(true);

        adapter = new PartidaJogadoresAdapter(activity, partidaJogadores, listClickListener, null);
        boolean mostrarQuedas = PartidaJogador.houveTrocaDeIntegrantes(partidaJogadores);
        List<PedidoTrucoResumo> pedidosPartida = dbs.pedidoTrucoDAO().getResumoByPartida(partidaID);
        adapter.setMostrarQuedas(mostrarQuedas);
        adapter.setPedidos(pedidosPartida);
        DestaquesUtil destaques = DestaquesUtil.calcular(partidaJogadores, pedidosPartida,
                MaosDeOnze(Collections.singletonList(partidaID)), Maos(Collections.singletonList(partidaID)),
                SharedPreferencesUtil.getDesvantagemVirada(getContext()), mostrarQuedas)
                .comCorridas(Corridas(Collections.singletonList(partidaID)))
                .comMesa(PartidaUtil.mesaPorMao(dbs.partidaJogadaJogadorDAO().getByPartida(partidaID)));
        adapter.setDestaques(destaques);
        MostrarDestaques(partida != null ? destaques : null);
        recyclerView.setAdapter(adapter);

        //imagem de toda a tela (sem o próprio botão) para mandar no WhatsApp etc.
        binding.estatisticaCompartilhar.setOnClickListener(v -> CompartilharImagem());
        binding.estatisticaVerDestaques.setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.nav_destaques));

        binding.estatisticaPartidaText.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                AlertDialog.Builder builderSingle = new AlertDialog.Builder(getContext());
                //builderSingle.setIcon(R.drawable.ic_launcher);
                builderSingle.setTitle(R.string.selecione_partida);

                List<Partida> partidaList = dbs.partidaDAO().getAll();
                final ArrayAdapter<PartidaSelecao> arrayPartidasSelecionadas = new ArrayAdapter<PartidaSelecao>(getContext(), android.R.layout.select_dialog_multichoice);
                final boolean[] arraySelecionadas = new boolean[partidaList.size() + 1];
                final String[] arrayPartidas = new String[partidaList.size() + 1];


                arrayPartidasSelecionadas.add(new PartidaSelecao(0, "Todas as Partidas", false));
                arraySelecionadas[0] = false;
                arrayPartidas[0] = "Todas as Partidas";

                int i = 1;

                for (Partida partida1 : partidaList) {
                    arraySelecionadas[i] = false;
                    arrayPartidas[i] = partida1.getTitulo();
                    arrayPartidasSelecionadas.add(new PartidaSelecao(partida1.getPartidaID(), partida1.getTitulo(), false));
                    i++;
                }


                builderSingle.setNegativeButton(R.string.cancelar, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        dialog.dismiss();
                    }
                });


                builderSingle.setPositiveButton(R.string.ok, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {

                        List<Long> partidas = new ArrayList<>();
                        List<PartidaJogador> partidaJogadores = new ArrayList<>();
                        List<PedidoTrucoResumo> pedidos = new ArrayList<>();
                        boolean todos = false;
                        boolean consolidado = false;
                        String titulo = "";
                        for (int i = 0; i < arrayPartidasSelecionadas.getCount(); i++) {
                            if (arrayPartidasSelecionadas.getItem(i).Selecionada) {
                                if (arrayPartidasSelecionadas.getItem(i).PartidaID == 0) {
                                    partidaJogadores = dbs.partidaJogadorDAO().getAllConsolidado();
                                    pedidos = dbs.pedidoTrucoDAO().getResumoTodos();
                                    todos = true;
                                    titulo = getString(R.string.todas_as_partidas);
                                    break;
                                } else {
                                    partidas.add(arrayPartidasSelecionadas.getItem(i).PartidaID);
                                    titulo = getString(R.string.partida_titulo, arrayPartidasSelecionadas.getItem(i).Nome);
                                }
                            }
                        }
                        if (!todos) {
                            if (partidas.stream().count() == 1) {
                                partidaJogadores = dbs.partidaJogadorDAO().getEstatisticaByPartida(partidas.get(0));
                                pedidos = dbs.pedidoTrucoDAO().getResumoByPartida(partidas.get(0));
                            } else if (partidas.stream().count() > 0) {
                                partidaJogadores = dbs.partidaJogadorDAO().getByPartidas(partidas);
                                pedidos = dbs.pedidoTrucoDAO().getResumoByPartidas(partidas);
                                if (partidas.stream().count() > 1) {
                                    titulo = "Partidas Selecionadas";
                                    consolidado = true;
                                }
                            } else {
                                long partidaID = PartidaMostrada(dbs);
                                Partida partida = dbs.partidaDAO().getPartida(partidaID);
                                if (partida != null)
                                    titulo = getString(R.string.partida_titulo, partida.getTitulo());

                                partidaJogadores = dbs.partidaJogadorDAO().getEstatisticaByPartida(partidaID);
                                pedidos = dbs.pedidoTrucoDAO().getResumoByPartida(partidaID);
                            }
                        }

                        //somente carrega a tela se tiver registros
                        if (partidaJogadores != null && partidaJogadores.stream().count() > 0) {
                            binding.estatisticaPartidaText.setText(titulo);
                            adapter = new PartidaJogadoresAdapter(activity, partidaJogadores, listClickListener, null);
                            //várias partidas não têm um time de referência: mostra se alguém tem quedas
                            boolean consolidadoOuTodos = consolidado || todos;
                            boolean mostrarQuedasFiltro = consolidadoOuTodos
                                    ? PartidaJogador.temQuedas(partidaJogadores)
                                    : PartidaJogador.houveTrocaDeIntegrantes(partidaJogadores);
                            adapter.setMostrarQuedas(mostrarQuedasFiltro);
                            adapter.setPedidos(pedidos);
                            //mãos de onze das partidas mostradas (Rei do 11); sem partida escolhida, a ativa (ou a última)
                            List<Long> partidasMostradas = todos ? null : !partidas.isEmpty() ? partidas
                                    : Collections.singletonList(PartidaMostrada(dbs));
                            DestaquesUtil destaquesFiltro = DestaquesUtil.calcular(partidaJogadores, pedidos,
                                    MaosDeOnze(partidasMostradas), Maos(partidasMostradas),
                                    SharedPreferencesUtil.getDesvantagemVirada(getContext()), mostrarQuedasFiltro)
                                    .comCorridas(Corridas(partidasMostradas))
                                    .comMesa(PartidaUtil.mesaPorMao(dbs.partidaJogadaJogadorDAO().getAll()));
                            adapter.setDestaques(destaquesFiltro);
                            recyclerView.setAdapter(adapter);

                            //card da partida: a partida escolhida (ou a ativa, ou a última); várias partidas não têm vencedor
                            Partida partidaCard = null;
                            if (!consolidadoOuTodos)
                                partidaCard = dbs.partidaDAO().getPartida(partidas.size() == 1 ? partidas.get(0) : PartidaMostrada(dbs));
                            CarregarResumoPartida(dbs, partidaCard);
                            MostrarDestaques(partidaCard != null ? destaquesFiltro : null);
                        }
                    }
                });

                builderSingle.setMultiChoiceItems(arrayPartidas, arraySelecionadas, new DialogInterface.OnMultiChoiceClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which, boolean isChecked) {
                        arrayPartidasSelecionadas.getItem(which).Selecionada = isChecked;
                        //Toast.makeText(getContext(), arrayPartidasSelecionadas.getItem(which).Nome + " " + isChecked, Toast.LENGTH_SHORT).show();
                    }
                });


//                builderSingle.setAdapter(arrayPartidas, new DialogInterface.OnClickListener() {
//                    @Override
//                    public void onClick(DialogInterface dialog, int which) {
//                        long partidaID = Long.parseLong(arrayPartidas.getItem(which).split("-")[0].trim());
//                        List<PartidaJogador> partidaJogadores;
//                        if (partidaID > 0) {
//                            partidaJogadores = dbs.partidaJogadorDAO().getByPartida(partidaID);
//                        } else {
//                            partidaJogadores = dbs.partidaJogadorDAO().getAllConsolidado();
//                        }
//
//                        adapter = new PartidaJogadoresAdapter(activity, partidaJogadores, null, null);
//                        recyclerView.setAdapter(adapter);
//
//                    }
//                });
                builderSingle.show();
            }
        });

//        final TextView textView = binding.textSlideshow;
//        estatisticaViewModel.getText().observe(getViewLifecycleOwner(), new Observer<String>() {
//            @Override
//            public void onChanged(@Nullable String s) {
//
//            }
//        });

        //veio do resumo da partida encerrada: compartilha a imagem uma vez só (não ao girar a tela)
        Bundle args = getArguments();
        if (args != null && args.getBoolean(ARG_COMPARTILHAR, false)) {
            args.putBoolean(ARG_COMPARTILHAR, false);
            CompartilharImagem();
        }
        return root;
    }

    /**
     * Partida da tela quando nenhuma foi escolhida: a ativa ou, sem partida em andamento (ex.:
     * acabou de encerrar), a última. 0 se não houver partidas.
     */
    private long PartidaMostrada(AppRoomDatabase dbs) {
        //partida pedida pelo resumo da partida encerrada (na "Nova partida" a ativa já é a nova)
        long pedida = getArguments() == null ? 0 : getArguments().getLong(ARG_PARTIDA_ID, 0);
        if (pedida > 0 && dbs.partidaDAO().getPartida(pedida) != null)
            return pedida;
        long partidaID = SharedPreferencesUtil.getAppSharedPreferences(getContext()).getLong(SharedPreferencesUtil.KEY_PARTIDAID_ATIVA, 0);
        if (dbs.partidaDAO().getPartida(partidaID) != null)
            return partidaID;
        Partida ultima = dbs.partidaDAO().getLastPartida();
        return ultima == null ? 0 : ultima.getPartidaID();
    }

    /**
     * Card da partida: times, quedas com destaque do vencedor, empate, queda atual, jogadores
     * e resultados; esconde o card se não houver partida (ex.: várias partidas selecionadas).
     */
    private void CarregarResumoPartida(AppRoomDatabase dbs, Partida partida) {
        if (partida == null) {
            binding.estatisticaResumoPartida.setVisibility(View.GONE);
            return;
        }
        binding.estatisticaResumoPartida.setVisibility(View.VISIBLE);

            binding.time1Nome.setText(partida.getNomeTime1());
            binding.time1Vitorias.setText(String.valueOf(partida.getVitoriaTime1()));
            binding.time2Nome.setText(partida.getNomeTime2());
            binding.time2Vitorias.setText(String.valueOf(partida.getVitoriaTime2()));

            //nomes dos times em etiqueta na cor de cada time
            int corTime1 = CorTimeUtil.getCor(getContext(), dbs.timeDAO().getTime(partida.getTime1ID()));
            CorTimeUtil.aplicarEtiqueta(binding.time1Nome, corTime1, corTextoPadrao);
            int corTime2 = CorTimeUtil.getCor(getContext(), dbs.timeDAO().getTime(partida.getTime2ID()));
            CorTimeUtil.aplicarEtiqueta(binding.time2Nome, corTime2, corTextoPadrao);

            LinearLayoutManager linearLayoutManager = new LinearLayoutManager(getContext());
            linearLayoutManager.setOrientation(LinearLayoutManager.VERTICAL);
            binding.recycleviewJogadorTime1.setLayoutManager(linearLayoutManager);
            List<Jogador> jogadores1 = dbs.jogadorDAO().getJogadoresByPartidaTime(partida.getPartidaID(), partida.getTime1ID());
            JogadoresTimesAdapter adapter1 = new JogadoresTimesAdapter(activity, jogadores1, null, null);
            binding.recycleviewJogadorTime1.setAdapter(adapter1);

            LinearLayoutManager linearLayoutManager2 = new LinearLayoutManager(getContext());
            linearLayoutManager2.setOrientation(LinearLayoutManager.VERTICAL);
            binding.recycleviewJogadorTime2.setLayoutManager(linearLayoutManager2);
            List<Jogador> jogadores2 = dbs.jogadorDAO().getJogadoresByPartidaTime(partida.getPartidaID(), partida.getTime2ID());
            JogadoresTimesAdapter adapter2 = new JogadoresTimesAdapter(activity, jogadores2, null, null);
            binding.recycleviewJogadorTime2.setAdapter(adapter2);

            LinearLayoutManager linearLayoutManager3 = new LinearLayoutManager(getContext());
            linearLayoutManager3.setOrientation(LinearLayoutManager.VERTICAL);
            binding.recycleviewPartidas.setLayoutManager(linearLayoutManager3);
            binding.recycleviewPartidas.setHasFixedSize(true);
            List<PartidaJogada> partidaJogada = dbs.partidaJogadaDAO().getResultadosByPartida(partida.getPartidaID(), partida.getTime1ID(), partida.getTime2ID());
            ResultadoPartidasAdapter adapter3 = new ResultadoPartidasAdapter(activity, partidaJogada, null, null, partida);
            binding.recycleviewPartidas.setAdapter(adapter3);

        //partida em andamento ainda está "Vencendo"; encerrada (ou escolhida no filtro), "Vencedor"
        long ativaID = SharedPreferencesUtil.getAppSharedPreferences(getContext()).getLong(SharedPreferencesUtil.KEY_PARTIDAID_ATIVA, 0);
        int selo = partida.getPartidaID() == ativaID ? R.string.vencendo : R.string.vencedor;
        binding.time1Vencedor.setText(selo);
        binding.time2Vencedor.setText(selo);

        //destaque do vencedor: mais quedas; o perdedor fica mais apagado
        int quedas1 = partida.getVitoriaTime1();
        int quedas2 = partida.getVitoriaTime2();
        DestacarTime(binding.time1Nome, binding.time1Vitorias, binding.time1Vencedor, corTime1, quedas1 > quedas2, quedas2 > quedas1);
        DestacarTime(binding.time2Nome, binding.time2Vitorias, binding.time2Vencedor, corTime2, quedas2 > quedas1, quedas1 > quedas2);
        binding.estatisticaEmpate.setVisibility(quedas1 == quedas2 && quedas1 > 0 ? View.VISIBLE : View.GONE);

        //placar da queda em andamento
        if (partida.getPontosTime1() > 0 || partida.getPontosTime2() > 0) {
            binding.estatisticaQuedaAtual.setText(getString(R.string.compartilhar_queda_atual, partida.getPontosTime1(), partida.getPontosTime2()));
            binding.estatisticaQuedaAtual.setVisibility(View.VISIBLE);
        } else
            binding.estatisticaQuedaAtual.setVisibility(View.GONE);

        //tempo de jogo e ritmo (só das mãos marcadas com hora)
        String tempo = TempoUtil.linhaPartida(requireContext(), dbs.partidaJogadaDAO().getMaosByPartida(partida.getPartidaID()),
                SharedPreferencesUtil.getLimitePausa(requireContext()));
        binding.estatisticaTempo.setText(tempo);
        binding.estatisticaTempo.setVisibility(tempo != null ? View.VISIBLE : View.GONE);
    }

    private void DestacarTime(TextView nome, TextView quedas, TextView selo, int cor, boolean vencedor, boolean perdedor) {
        //perdedor: invisible (reserva o espaço e mantém o alinhamento); empate/sem quedas: some a linha
        selo.setVisibility(vencedor ? View.VISIBLE : (perdedor ? View.INVISIBLE : View.GONE));
        if (cor != 0)
            selo.setTextColor(cor);
        quedas.setTextSize(TypedValue.COMPLEX_UNIT_SP, vencedor ? 24 : 18);
        if (vencedor && cor != 0)
            quedas.setTextColor(cor);
        else
            quedas.setTextColor(corTextoPadrao);
        float alpha = perdedor ? 0.6f : 1f;
        nome.setAlpha(alpha);
        quedas.setAlpha(alpha);
    }

    /** Todas as mãos das partidas (null = todas), em ordem, para as viradas. */
    /** Corridas (pedidos de que o adversário correu) das partidas; null = todas. */
    private List<Corrida> Corridas(List<Long> partidas) {
        List<Corrida> corridas = new ArrayList<>();
        for (Corrida c : AppRoomDatabase.getDatabase(getContext()).pedidoTrucoDAO().getCorridas())
            if (partidas == null || partidas.contains(c.PartidaID))
                corridas.add(c);
        return corridas;
    }

    private List<Mao> Maos(List<Long> partidas) {
        List<Mao> maos = new ArrayList<>();
        for (Mao m : AppRoomDatabase.getDatabase(getContext()).partidaJogadaDAO().getMaos())
            if (partidas == null || partidas.contains(m.PartidaID))
                maos.add(m);
        return maos;
    }

    /** Mãos com algum time em 11 das partidas (null = todas), para o Rei do 11. */
    private List<MaoDeOnze> MaosDeOnze(List<Long> partidas) {
        List<MaoDeOnze> maos = new ArrayList<>();
        for (MaoDeOnze m : AppRoomDatabase.getDatabase(getContext()).partidaJogadaDAO().getMaosDeOnze())
            if (partidas == null || partidas.contains(m.PartidaID))
                maos.add(m);
        return maos;
    }

    /**
     * Bloco "Destaques" no card da partida, com o valor de cada linha colorido ("+N" azul,
     * "-N" vermelho); null ou sem destaques esconde o bloco.
     */
    /**
     * Imagem da tela: o botão de compartilhar e o "Ver todos" ficam de fora; a legenda só entra
     * se estiver ligada nas Configurações. Captura depois que a tela se ajusta sem eles.
     */
    private void CompartilharImagem() {
        int legenda = binding.estatisticaLegenda.getVisibility();
        int verTodos = binding.estatisticaVerDestaques.getVisibility();
        binding.estatisticaCompartilhar.setVisibility(View.INVISIBLE);
        binding.estatisticaVerDestaques.setVisibility(View.GONE);
        if (!SharedPreferencesUtil.incluirLegendaAoCompartilhar(requireContext()))
            binding.estatisticaLegenda.setVisibility(View.GONE);
        OneShotPreDrawListener.add(binding.estatisticaConteudo, () -> {
            CompartilharUtil.compartilharImagem(requireActivity(), binding.estatisticaConteudo);
            binding.estatisticaCompartilhar.setVisibility(View.VISIBLE);
            binding.estatisticaLegenda.setVisibility(legenda);
            binding.estatisticaVerDestaques.setVisibility(verTodos);
        });
        binding.estatisticaConteudo.invalidate();
    }

    private void MostrarDestaques(DestaquesUtil destaques) {
        List<String> linhas = destaques == null ? new ArrayList<>() : destaques.linhas(getContext(), true);
        //legenda só dos destaques mostrados
        List<String> legenda = destaques == null ? new ArrayList<>() : destaques.legenda(requireContext());
        binding.estatisticaLegenda.setText(getString(R.string.destaques_bloco_legenda, String.join("\n", legenda)));
        binding.estatisticaLegenda.setVisibility(legenda.isEmpty() ? View.GONE : View.VISIBLE);
        binding.estatisticaVerDestaques.setVisibility(legenda.isEmpty() ? View.GONE : View.VISIBLE);
        if (linhas.isEmpty()) {
            binding.estatisticaDestaques.setVisibility(View.GONE);
            return;
        }
        String texto = getString(R.string.destaques_bloco, String.join("\n", linhas));
        SpannableString colorido = new SpannableString(texto);
        int positivo = corDoTema(R.attr.textColorPositivo), negativo = corDoTema(R.attr.textColorNegativo);
        Matcher valor = Pattern.compile("(?<=\\s)[+-]\\d+").matcher(texto);
        while (valor.find())
            colorido.setSpan(new ForegroundColorSpan(texto.charAt(valor.start()) == '+' ? positivo : negativo),
                    valor.start(), valor.end(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        binding.estatisticaDestaques.setText(colorido);
        binding.estatisticaDestaques.setVisibility(View.VISIBLE);
    }

    private int corDoTema(int atributo) {
        TypedValue typedValue = new TypedValue();
        requireContext().getTheme().resolveAttribute(atributo, typedValue, true);
        return ContextCompat.getColor(requireContext(), typedValue.resourceId);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private RecyclerViewListenerHack.OnClickListener listClickListener = new RecyclerViewListenerHack.OnClickListener<Object>() {
        @Override
        public void onClickListener(View view, int position, Object object) {

            if (object instanceof PartidaJogador) {

//               Intent intent = new Intent(getActivity(), EstatisticaJogadorGraficoActivity.class);
//               intent.putExtra(Jogador.EXTRA_KEY,  ((PartidaJogador) object).getJogadorID());
//                startActivity(intent);

                Intent intent = new Intent(getActivity(), PartidaPontosActivity.class);
                intent.putExtra(Partida.EXTRA_KEY, ((PartidaJogador) object).getPartidaID());
                intent.putExtra(Jogador.EXTRA_KEY, ((PartidaJogador) object).getJogadorID());
                startActivity(intent);

            }
        }
    };


}
