package br.com.aj.truco.ui;

import static br.com.aj.truco.R.id;
import static br.com.aj.truco.R.layout;

import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.VibratorManager;
import android.util.Log;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.NumberPicker;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.widget.TooltipCompat;
import androidx.core.content.ContextCompat;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;
import androidx.navigation.Navigation;

import com.google.android.material.button.MaterialButton;

import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import br.com.aj.truco.R;
import br.com.aj.truco.classe.Jogador;
import br.com.aj.truco.classe.Partida;
import br.com.aj.truco.classe.PartidaJogada;
import br.com.aj.truco.classe.PartidaJogadaJogador;
import br.com.aj.truco.classe.PartidaJogador;
import br.com.aj.truco.classe.PedidoTruco;
import br.com.aj.truco.classe.Time;
import br.com.aj.truco.dao.AppRoomDatabase;
import br.com.aj.truco.util.BaseFragment;
import br.com.aj.truco.util.Constantes;
import br.com.aj.truco.util.CorTimeUtil;
import br.com.aj.truco.util.LogUtil;
import br.com.aj.truco.util.NarradorUtil;
import br.com.aj.truco.util.SequenciasUtil;
import br.com.aj.truco.util.PartidaUtil;
import br.com.aj.truco.util.SharedPreferencesUtil;
import br.com.aj.truco.util.ViradasUtil;

public class JogoFragment extends BaseFragment {

    private static final String TAG = JogoFragment.class.getSimpleName();


    private Jogador jogadorPe;
    private Partida partida;
    private NarradorUtil narrador;   //leitor de voz do placar (null quando a narração está desligada)
    private boolean avisoTimesAberto = false;   //evita abrir o aviso de times mais de uma vez
    private int PontoPartida = 1;
    //regra da mão de 11: estado do placar e a corrida da mão de 11 a gravar na próxima mão
    private static final int MAO_NORMAL = 0, MAO_DE_ONZE = 1, MAO_DE_FERRO = 2;
    private boolean emMaoDeOnze;
    private boolean correuMaoDeOnze;
    private PartidaJogador partidaJogador;
    private final List<PedidoTruco> pedidosDaMao = new ArrayList<>();
    private int QtdeJogadores;
    private long partidaID;
    private AppRoomDatabase dbs;

    private ImageButton buttonVitoriaTime1, buttonVitoriaTime2, buttonDesfazer;
    private Button buttonTrucar;
    private MaterialButton buttonCorreu;
    //visual do Correu sem cor de time (borda e texto na cor do tema), para voltar a ele
    private ColorStateList correuTexto, correuBorda, correuFundo;
    private int correuLarguraBorda;
    private TextView textPlacar1, textPlacar2, textPartidas1, textPartidas2, textJogadorPe, textTime1Nome, textTime2Nome, textPontosPartida, textTimePe, textQuemPediu;
    //cores originais, usadas quando o time não tem cor
    private ColorStateList corTextoPadraoQuemPediu, corTextoPadraoTimePe, corTextoPadraoTime1, corTextoPadraoTime2, corPadraoBotaoTime1, corPadraoBotaoTime2;


    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {

        final View root = inflater.inflate(layout.fragment_jogo, container, false);
        dbs = AppRoomDatabase.getDatabase(getContext());

        try {

            buttonVitoriaTime1 = root.findViewById(R.id.button_vitoria_time_1);
            buttonVitoriaTime2 = root.findViewById(R.id.button_vitoria_time_2);
            buttonTrucar = root.findViewById(R.id.button_trucar);
            buttonCorreu = root.findViewById(R.id.button_correu);
            correuTexto = buttonCorreu.getTextColors();
            correuBorda = buttonCorreu.getStrokeColor();
            correuFundo = buttonCorreu.getBackgroundTintList();
            correuLarguraBorda = buttonCorreu.getStrokeWidth();
            buttonDesfazer = root.findViewById(R.id.button_desfazer);

            textPlacar1 = root.findViewById(R.id.text_placar_1);
            textPlacar2 = root.findViewById(R.id.text_placar_2);
            textPartidas1 = root.findViewById(R.id.text_partidas_1);
            textPartidas2 = root.findViewById(R.id.text_partidas_2);
            textJogadorPe = root.findViewById(R.id.text_jogador_pe);
            textTime1Nome = root.findViewById(R.id.text_time1_nome);
            textTime2Nome = root.findViewById(R.id.text_time2_nome);
            textPontosPartida = root.findViewById(R.id.text_pontosPartida);
            textTimePe = root.findViewById(R.id.text_time_pe);
            textQuemPediu = root.findViewById(R.id.text_quem_pediu);
            corTextoPadraoQuemPediu = textQuemPediu.getTextColors();

            corTextoPadraoTimePe = textTimePe.getTextColors();
            corTextoPadraoTime1 = textTime1Nome.getTextColors();
            corTextoPadraoTime2 = textTime2Nome.getTextColors();
            corPadraoBotaoTime1 = buttonVitoriaTime1.getBackgroundTintList();
            corPadraoBotaoTime2 = buttonVitoriaTime2.getBackgroundTintList();

        } catch (Exception e) {
            Log.d(TAG, e.getMessage());
        }


        buttonVitoriaTime1.setOnClickListener(btnVitoriaTime1);
        buttonVitoriaTime2.setOnClickListener(btnVitoriaTime2);
        buttonTrucar.setOnClickListener(btnTruco);
        buttonCorreu.setOnClickListener(btnCorreu);
        buttonDesfazer.setOnClickListener(btnDesfazer);

        textPlacar1.setOnLongClickListener(txtPlacar1LongClick);
        textPlacar2.setOnLongClickListener(txtPlacar2LongClick);
        textPartidas1.setOnLongClickListener(txtVitoria1LongClick);
        textPartidas2.setOnLongClickListener(txtVitoria2LongClick);

        textJogadorPe.setOnLongClickListener(textJogadorPeLongClick);
        textQuemPediu.setOnClickListener(v -> TrocarQuemPediu());

        TooltipCompat.setTooltipText(buttonVitoriaTime1, getContext().getString(R.string.vitoria_time_1));


        IntentFilter intentFilterNovaPartida = new IntentFilter(Constantes.ACTION_NOVA_PARTIDA);
        LocalBroadcastManager.getInstance(getActivity().getApplicationContext()).registerReceiver(mNovaPartidaReceiver, intentFilterNovaPartida);


        partidaID = SharedPreferencesUtil.getAppSharedPreferences(getContext()).getLong(SharedPreferencesUtil.KEY_PARTIDAID_ATIVA, 0);
        QtdeJogadores = dbs.jogadorDAO().getMaxOrdem();
        if (partida == null)
            partida = dbs.partidaDAO().getPartida(partidaID);


        if (partida != null) {

            if (jogadorPe == null) {

                if (partida.getJogadorID() != 0)
                    jogadorPe = dbs.jogadorDAO().getJogador(partida.getJogadorID());

                if (jogadorPe == null)
                    jogadorPe = dbs.jogadorDAO().getFirstJogador();
            }

            Time time = dbs.timeDAO().getTime(partida.getTime1ID());
            if (time != null) {
                textTime1Nome.setText(time.getNome());
            }
            time = dbs.timeDAO().getTime(partida.getTime2ID());
            if (time != null) {
                textTime2Nome.setText(time.getNome());
            }

            AplicarCoresTimes();

        }

        if (jogadorPe == null || QtdeJogadores == 0 || partida == null) {

            MostrarSemPartida(root);

            buttonVitoriaTime1.setOnClickListener(null);
            buttonVitoriaTime2.setOnClickListener(null);
            buttonTrucar.setOnClickListener(null);
            buttonCorreu.setOnClickListener(null);
            buttonDesfazer.setOnClickListener(null);
            textPlacar1.setOnLongClickListener(null);
            textPlacar2.setOnLongClickListener(null);
            textPartidas1.setOnLongClickListener(null);
            textPartidas2.setOnLongClickListener(null);
            textJogadorPe.setOnLongClickListener(null);

        }

        CarregarTela();


        return root;
    }


    private View.OnClickListener btnVitoriaTime1 = new View.OnClickListener() {
        @Override
        public void onClick(View view) {


            PartidaJogada partidaJogada = new PartidaJogada();
            partidaJogada.setPartidaID(partida.getPartidaID());
            partidaJogada.setMaoDeOnze(MaoDeOnzeDaMao());
            partidaJogada.setDataHora(System.currentTimeMillis());
            partidaJogada.setTimeID(jogadorPe.getTimeID());
            partidaJogada.setJogadorID(jogadorPe.getJogadorID());
            partidaJogada.setPontos(PontoPartida);
            partidaJogada.setVitoriasTime1(partida.getVitoriaTime1());
            partidaJogada.setVitoriasTime2(partida.getVitoriaTime2());
            partidaJogada.setPontosTime1(partida.getPontosTime1());
            partidaJogada.setPontosTime2(partida.getPontosTime2());


            if (jogadorPe.getTimeID() == partida.getTime1ID()) {
                //pé é do time 1 - foi uma vitória
                partidaJogador.somarVitoria();
                partidaJogador.somarPontosGanhos(PontoPartida);
                partidaJogada.setVitoria(true);
            } else {
                //pé é do time 2 - foi uma derrota
                partidaJogador.somarDerrota();
                partidaJogador.somarPontosPerdidos(PontoPartida);
                partidaJogada.setVitoria(false);
            }

            int antes1 = partida.getPontosTime1(), antes2 = partida.getPontosTime2();
            partida.SomarPontoTime1(PontoPartida);

            //fechou a queda: queda ganha para quem está na mesa no time 1 e perdida para o time 2
            if (partida.getPontosTime1() == 0 && partida.getPontosTime2() == 0) {
                atualizarQuedas(partida.getTime1ID(), 1);
            }


            long partidaJogadaID = dbs.partidaJogadaDAO().insert(partidaJogada);
            GravarPedidosDaMao(partidaJogadaID, partida.getTime1ID());
            PartidaUtil.gravarMesa(dbs, partida.getPartidaID(), partidaJogadaID);


            boolean fechouQueda = partida.getPontosTime1() == 0 && partida.getPontosTime2() == 0;
            FinalizaRodada();
            NarrarMao(antes1, antes2, true);
            if (fechouQueda)
                AvisarQueda(true);
            else
                AvisarSeteAUm();
        }
    };
    private View.OnClickListener btnVitoriaTime2 = new View.OnClickListener() {
        @Override
        public void onClick(View view) {


            PartidaJogada partidaJogada = new PartidaJogada();
            partidaJogada.setPartidaID(partida.getPartidaID());
            partidaJogada.setMaoDeOnze(MaoDeOnzeDaMao());
            partidaJogada.setDataHora(System.currentTimeMillis());
            partidaJogada.setTimeID(jogadorPe.getTimeID());
            partidaJogada.setJogadorID(jogadorPe.getJogadorID());
            partidaJogada.setPontos(PontoPartida);
            partidaJogada.setVitoriasTime1(partida.getVitoriaTime1());
            partidaJogada.setVitoriasTime2(partida.getVitoriaTime2());
            partidaJogada.setPontosTime1(partida.getPontosTime1());
            partidaJogada.setPontosTime2(partida.getPontosTime2());

            if (jogadorPe.getTimeID() == partida.getTime2ID()) {
                //pé é do time 2 - foi uma vitória
                partidaJogador.somarVitoria();
                partidaJogador.somarPontosGanhos(PontoPartida);
                partidaJogada.setVitoria(true);
            } else {
                //pé é do time 1 - foi uma derrota
                partidaJogador.somarDerrota();
                partidaJogador.somarPontosPerdidos(PontoPartida);
                partidaJogada.setVitoria(false);
            }

            int antes1 = partida.getPontosTime1(), antes2 = partida.getPontosTime2();
            partida.SomarPontoTime2(PontoPartida);

            //fechou a queda: queda ganha para quem está na mesa no time 2 e perdida para o time 1
            if (partida.getPontosTime1() == 0 && partida.getPontosTime2() == 0) {
                atualizarQuedas(partida.getTime2ID(), 1);
            }


            long partidaJogadaID = dbs.partidaJogadaDAO().insert(partidaJogada);
            GravarPedidosDaMao(partidaJogadaID, partida.getTime2ID());
            PartidaUtil.gravarMesa(dbs, partida.getPartidaID(), partidaJogadaID);


            boolean fechouQueda = partida.getPontosTime1() == 0 && partida.getPontosTime2() == 0;
            FinalizaRodada();
            NarrarMao(antes1, antes2, false);
            if (fechouQueda)
                AvisarQueda(false);
            else
                AvisarSeteAUm();
        }
    };
    private View.OnClickListener btnTruco = new View.OnClickListener() {
        @Override
        public void onClick(View view) {

            if (PontoPartida == 12) {
                //voltar: descarta os pedidos da mão
                pedidosDaMao.clear();
                AplicarPontoPartida(1);
            } else if (MarcarPedidos()) {
                SelecionarQuemPediu(ProximoPontoPartida(PontoPartida));
            } else {
                //"Marcar quem pediu" desligado: sobe o valor direto, como "Não informar"
                AplicarPontoPartida(ProximoPontoPartida(PontoPartida));
            }

        }
    };

    /**
     * O adversário correu do último pedido: a mão vai para o time que pediu, com o valor
     * anterior (truco 1, seis 3, nove 6, doze 9), e o pedido fica marcado como corrida.
     */
    private final View.OnClickListener btnCorreu = view -> {
        if (EstadoOnze() == MAO_DE_ONZE) {
            CorrerDaMaoDeOnze(view);
            return;
        }
        PedidoTruco pedido = PedidoQuePodeCorrer();
        if (pedido == null)
            return;
        int valorAnterior = PontoAnterior(pedido.getPontos());
        //a confirmação (que explica o valor anterior) só aparece até a primeira corrida marcada
        if (SharedPreferencesUtil.correuConfirmado(requireContext())) {
            MarcarCorrida(pedido, valorAnterior, view);
            return;
        }
        long timeQueCorreu = pedido.getTimeID() == partida.getTime1ID() ? partida.getTime2ID() : partida.getTime1ID();
        new AlertDialog.Builder(getContext())
                .setTitle(getString(R.string.correu_titulo, NomeDoTime(timeQueCorreu), getNomePedido(pedido.getPontos())))
                .setMessage(getString(R.string.correu_mensagem, NomeDoTime(pedido.getTimeID()), valorAnterior))
                .setPositiveButton(R.string.correu, (dialog, which) -> {
                    SharedPreferencesUtil.setCorreuConfirmado(requireContext());
                    MarcarCorrida(pedido, valorAnterior, view);
                })
                .setNegativeButton(R.string.cancelar, null)
                .show();
    };

    /** Marca a corrida no pedido e dá a mão, com o valor anterior, para o time que pediu. */
    private void MarcarCorrida(PedidoTruco pedido, int valorAnterior, View view) {
        pedido.setCorreu(true);
        AplicarPontoPartida(valorAnterior);
        (pedido.getTimeID() == partida.getTime1ID() ? btnVitoriaTime1 : btnVitoriaTime2).onClick(view);
    }

    /**
     * O time com 11 correu da mão de 11: o adversário ganha 1 ponto e a mão fica marcada como
     * corrida (a confirmação só aparece até a primeira corrida marcada, como no Correu do truco).
     */
    private void CorrerDaMaoDeOnze(View view) {
        long timeComOnze = partida.getPontosTime1() == 11 ? partida.getTime1ID() : partida.getTime2ID();
        long adversario = AdversarioDoOnze();
        Runnable marcar = () -> {
            correuMaoDeOnze = true;
            AplicarPontoPartida(1);
            (adversario == partida.getTime1ID() ? btnVitoriaTime1 : btnVitoriaTime2).onClick(view);
        };
        if (SharedPreferencesUtil.correuConfirmado(requireContext())) {
            marcar.run();
            return;
        }
        new AlertDialog.Builder(getContext())
                .setTitle(getString(R.string.correu_mao_de_onze_titulo, NomeDoTime(timeComOnze)))
                .setMessage(getString(R.string.correu_mao_de_onze_mensagem, NomeDoTime(adversario)))
                .setPositiveButton(R.string.correu, (dialog, which) -> {
                    SharedPreferencesUtil.setCorreuConfirmado(requireContext());
                    marcar.run();
                })
                .setNegativeButton(R.string.cancelar, null)
                .show();
    }

    /** Mão normal, mão de 11 (só um time com 11) ou mão de ferro (11 a 11), com a regra ligada. */
    private int EstadoOnze() {
        if (partida == null || !SharedPreferencesUtil.regraMaoDeOnze(requireContext()))
            return MAO_NORMAL;
        boolean onze1 = partida.getPontosTime1() == 11, onze2 = partida.getPontosTime2() == 11;
        if (onze1 && onze2)
            return MAO_DE_FERRO;
        return onze1 || onze2 ? MAO_DE_ONZE : MAO_NORMAL;
    }

    /** Como gravar a mão que está sendo marcada: jogou ou correu da mão de 11, ou mão normal. */
    private int MaoDeOnzeDaMao() {
        boolean correu = correuMaoDeOnze;
        correuMaoDeOnze = false;
        if (correu)
            return PartidaJogada.MAO_DE_ONZE_CORREU;
        return EstadoOnze() == MAO_DE_ONZE ? PartidaJogada.MAO_DE_ONZE_JOGOU : 0;
    }

    /**
     * Regra da mão de 11: mão de 11 vale 3 e mão de ferro vale 1, as duas sem truco. Ao sair
     * delas (mão marcada, Desfazer, placar editado, regra desligada) o placar volta ao normal.
     */
    private void AplicarMaoDeOnze() {
        if (buttonTrucar == null)
            return;
        int estado = EstadoOnze();
        if (estado == MAO_NORMAL) {
            if (emMaoDeOnze) {
                emMaoDeOnze = false;
                buttonTrucar.setEnabled(true);
                AplicarPontoPartida(1);
            }
            return;
        }
        emMaoDeOnze = true;
        pedidosDaMao.clear();
        AplicarPontoPartida(estado == MAO_DE_ONZE ? 3 : 1);
        buttonTrucar.setText(R.string.truco);
        buttonTrucar.setEnabled(false);
        textPontosPartida.setText(estado == MAO_DE_ONZE ? R.string.vale_mao_de_onze : R.string.vale_mao_de_ferro);
    }

    /** Último pedido da mão, se tem quem pediu e ainda é o valor da mão; null = não dá para correr. */
    private PedidoTruco PedidoQuePodeCorrer() {
        if (partida == null || pedidosDaMao.isEmpty() || !SharedPreferencesUtil.marcarCorreu(requireContext()))
            return null;
        PedidoTruco ultimo = pedidosDaMao.get(pedidosDaMao.size() - 1);
        if (ultimo.getTimeID() == 0 || ultimo.getPontos() != PontoPartida)
            return null;
        return ultimo;
    }

    /** Pedido que deu o valor atual da mão; null se não há pedido ou foi "Não informar". */
    private PedidoTruco PedidoAtual() {
        if (partida == null || pedidosDaMao.isEmpty())
            return null;
        PedidoTruco ultimo = pedidosDaMao.get(pedidosDaMao.size() - 1);
        return ultimo.getPontos() == PontoPartida ? ultimo : null;
    }

    /** Há truco, seis, nove ou doze em andamento (o valor da mão de 11 não é um pedido). */
    private boolean TemPedidoAtivo() {
        return PontoPartida > 1 && EstadoOnze() == MAO_NORMAL;
    }

    /** Desfaz só o último pedido da mão: volta ao valor anterior (nada foi gravado no banco ainda). */
    private void DesfazerPedido() {
        String nomePedido = getNomePedido(PontoPartida);
        PedidoTruco pedido = PedidoAtual();
        if (pedido != null)
            pedidosDaMao.remove(pedido);
        AplicarPontoPartida(PontoAnterior(PontoPartida));
        Toast.makeText(getContext(), getString(R.string.pedido_desfeito, nomePedido), Toast.LENGTH_SHORT).show();
    }

    /** Lembrete de quem pediu ("Truco: Nelson"), na cor do time; some sem pedido ou sem jogador. */
    private void AtualizarQuemPediu() {
        if (textQuemPediu == null)
            return;
        PedidoTruco pedido = PedidoAtual();
        Jogador jogador = pedido == null ? null : dbs.jogadorDAO().getJogador(pedido.getJogadorID());
        textQuemPediu.setVisibility(jogador != null ? View.VISIBLE : View.GONE);
        if (jogador == null)
            return;
        textQuemPediu.setText(getString(R.string.pedido_de, getNomePedido(pedido.getPontos()), jogador.getNome()));
        CorTimeUtil.aplicarEtiqueta(textQuemPediu,
                CorTimeUtil.getCor(requireContext(), dbs.timeDAO().getTime(pedido.getTimeID())), corTextoPadraoQuemPediu);
    }

    /** Corrige quem fez o pedido atual, sem mudar o valor da mão. */
    private void TrocarQuemPediu() {
        PedidoTruco pedido = PedidoAtual();
        if (pedido == null)
            return;
        //quem podia pedir este valor: a alternância olha só os pedidos anteriores
        pedidosDaMao.remove(pedido);
        long timePermitido = TimeQuePodePedir(pedido.getPontos());
        pedidosDaMao.add(pedido);

        EscolherJogador(TituloQuemPediu(pedido.getPontos(), timePermitido), JogadoresQuePodemPedir(timePermitido),
                dbs.jogadorDAO().getJogador(pedido.getJogadorID()), true, jogador -> {
                    if (jogador == null)
                        pedidosDaMao.remove(pedido);
                    else {
                        pedido.setJogadorID(jogador.getJogadorID());
                        pedido.setTimeID(jogador.getTimeID());
                    }
                    AtualizarCorreu();
                });
    }

    /** Atualiza o que depende do pedido da mão: o lembrete de quem pediu e o botão Correu. */
    private void AtualizarCorreu() {
        AtualizarQuemPediu();
        if (buttonCorreu == null)
            return;
        boolean maoDeOnze = EstadoOnze() == MAO_DE_ONZE;
        PedidoTruco pedido = PedidoQuePodeCorrer();
        buttonCorreu.setText(maoDeOnze ? R.string.correu_mao_de_onze : R.string.correu);
        buttonCorreu.setVisibility(maoDeOnze || pedido != null ? View.VISIBLE : View.GONE);

        //cor do time que ganha o ponto se o outro correr: quem pediu, ou o adversário de quem está com 11
        long timeQueGanha = maoDeOnze ? AdversarioDoOnze() : (pedido != null ? pedido.getTimeID() : 0);
        int cor = timeQueGanha > 0 ? CorTimeUtil.getCor(requireContext(), dbs.timeDAO().getTime(timeQueGanha)) : 0;
        if (cor != 0) {
            buttonCorreu.setBackgroundTintList(ColorStateList.valueOf(cor));
            buttonCorreu.setTextColor(ContextCompat.getColor(requireContext(), R.color.white));
            buttonCorreu.setStrokeWidth(0);
        } else {
            buttonCorreu.setBackgroundTintList(correuFundo);
            buttonCorreu.setTextColor(correuTexto);
            buttonCorreu.setStrokeColor(correuBorda);
            buttonCorreu.setStrokeWidth(correuLarguraBorda);
        }
    }

    /** Adversário do time que está com 11 (ganha o ponto se o time com 11 correr). */
    private long AdversarioDoOnze() {
        long timeComOnze = partida.getPontosTime1() == 11 ? partida.getTime1ID() : partida.getTime2ID();
        return timeComOnze == partida.getTime1ID() ? partida.getTime2ID() : partida.getTime1ID();
    }

    private int PontoAnterior(int ponto) {
        if (ponto == PedidoTruco.TRUCO)
            return 1;
        return ponto - 3;
    }

    private int ProximoPontoPartida(int ponto) {
        if (ponto == 1)
            return PedidoTruco.TRUCO;
        else if (ponto == 3)
            return PedidoTruco.SEIS;
        else if (ponto == 6)
            return PedidoTruco.NOVE;
        else
            return PedidoTruco.DOZE;
    }

    private void AplicarPontoPartida(int ponto) {
        PontoPartida = ponto;

        if (PontoPartida == 1)
            buttonTrucar.setText(R.string.truco);
        else if (PontoPartida == 3)
            buttonTrucar.setText(R.string.seis);
        else if (PontoPartida == 6)
            buttonTrucar.setText(R.string.nove);
        else if (PontoPartida == 9)
            buttonTrucar.setText(R.string.doze);
        else if (PontoPartida == 12)
            buttonTrucar.setText(R.string.voltar);

//            buttonDesfazer.setVisibility(View.VISIBLE);
        textPontosPartida.setText(getString(R.string.vale_ponto, PontoPartida));
        AtualizarCorreu();
    }

    /**
     * Pergunta quem pediu o truco/seis/nove/doze; ao escolher, registra o pedido da mão e sobe o valor.
     */
    private void SelecionarQuemPediu(int proximoPonto) {

        //os pedidos alternam de time: só aparece quem pode pedir este valor
        long timePermitido = TimeQuePodePedir(proximoPonto);
        EscolherJogador(TituloQuemPediu(proximoPonto, timePermitido), JogadoresQuePodemPedir(timePermitido), null, true, jogador -> {
            if (jogador != null) {
                PedidoTruco pedido = new PedidoTruco();
                pedido.setJogadorID(jogador.getJogadorID());
                pedido.setTimeID(jogador.getTimeID());
                pedido.setPontos(proximoPonto);
                pedidosDaMao.add(pedido);
            }
            AplicarPontoPartida(proximoPonto);
        });
    }

    /** Jogadores na mesa do time que pode pedir (0 = os dois times). */
    private List<Jogador> JogadoresQuePodemPedir(long timePermitido) {
        List<Jogador> jogadores = new ArrayList<>();
        for (Jogador jogador : dbs.jogadorDAO().getJogadoresNaPartida())
            if (timePermitido == 0 || jogador.getTimeID() == timePermitido)
                jogadores.add(jogador);
        return jogadores;
    }

    private String TituloQuemPediu(int ponto, long timePermitido) {
        return timePermitido == 0
                ? getString(R.string.quem_pediu, getNomePedido(ponto))
                : getString(R.string.quem_pediu_time, getNomePedido(ponto), NomeDoTime(timePermitido));
    }

    /**
     * Diálogo com um card grande por jogador (nome e faixa na cor do time). O marcado ganha um ✓;
     * com "Não informar" no fim, a escolha dele chega como null.
     */
    private void EscolherJogador(String titulo, List<Jogador> jogadores, Jogador marcado, boolean comNaoInformar,
                                 java.util.function.Consumer<Jogador> aoEscolher) {
        LinearLayout lista = new LinearLayout(requireContext());
        lista.setOrientation(LinearLayout.VERTICAL);
        int espaco = Math.round(8 * getResources().getDisplayMetrics().density);
        lista.setPadding(0, espaco, 0, espaco);
        ScrollView rolagem = new ScrollView(requireContext());
        rolagem.addView(lista);

        AlertDialog dialogo = new AlertDialog.Builder(getContext())
                .setTitle(titulo)
                .setView(rolagem)
                .setNegativeButton(R.string.cancelar, null)
                .create();

        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (Jogador jogador : jogadores) {
            View card = inflater.inflate(R.layout.item_quem_pediu, lista, false);
            boolean eMarcado = marcado != null && marcado.getJogadorID() == jogador.getJogadorID();
            ((TextView) card.findViewById(R.id.item_quem_pediu_nome)).setText(eMarcado
                    ? getString(R.string.pe_atual_nome, jogador.getNome()) : jogador.getNome());
            Time time = dbs.timeDAO().getTime(jogador.getTimeID());
            card.findViewById(R.id.item_quem_pediu_cor).setBackgroundColor(CorTimeUtil.getCor(requireContext(), time));
            card.setOnClickListener(v -> {
                dialogo.dismiss();
                aoEscolher.accept(jogador);
            });
            lista.addView(card);
        }
        if (comNaoInformar) {
            View naoInformar = inflater.inflate(R.layout.item_quem_pediu, lista, false);
            TextView textoNaoInformar = naoInformar.findViewById(R.id.item_quem_pediu_nome);
            textoNaoInformar.setText(R.string.nao_informar);
            textoNaoInformar.setTypeface(textoNaoInformar.getTypeface(), android.graphics.Typeface.ITALIC);
            naoInformar.findViewById(R.id.item_quem_pediu_cor).setVisibility(View.GONE);
            naoInformar.setOnClickListener(v -> {
                dialogo.dismiss();
                aoEscolher.accept(null);
            });
            lista.addView(naoInformar);
        }
        dialogo.show();
    }

    /**
     * Time que pode fazer o pedido deste valor, pela alternância (truco de um time, seis do outro,
     * nove do primeiro...), a partir do último pedido informado na mão; 0 = qualquer time.
     */
    private long TimeQuePodePedir(int proximoPonto) {
        for (int i = pedidosDaMao.size() - 1; i >= 0; i--) {
            PedidoTruco anterior = pedidosDaMao.get(i);
            if (anterior.getTimeID() == 0)
                continue;
            int niveis = (proximoPonto - anterior.getPontos()) / 3;
            if (niveis % 2 == 0)
                return anterior.getTimeID();
            return anterior.getTimeID() == partida.getTime1ID() ? partida.getTime2ID() : partida.getTime1ID();
        }
        return 0;
    }

    private String NomeDoTime(long timeID) {
        return (timeID == partida.getTime1ID() ? textTime1Nome : textTime2Nome).getText().toString();
    }

    private String getNomePedido(int ponto) {
        if (ponto == PedidoTruco.TRUCO)
            return getString(R.string.truco);
        else if (ponto == PedidoTruco.SEIS)
            return getString(R.string.seis);
        else if (ponto == PedidoTruco.NOVE)
            return getString(R.string.nove);
        else
            return getString(R.string.doze);
    }

    /**
     * Grava os pedidos da mão que acabou de ser marcada, indicando se o time de quem pediu ganhou.
     */
    private void GravarPedidosDaMao(long partidaJogadaID, long timeVencedorID) {
        for (PedidoTruco pedido : pedidosDaMao) {
            pedido.setPartidaJogadaID(partidaJogadaID);
            pedido.setPartidaID(partida.getPartidaID());
            pedido.setGanhou(pedido.getTimeID() == timeVencedorID);
            dbs.pedidoTrucoDAO().insert(pedido);
        }
        pedidosDaMao.clear();
    }
    private View.OnLongClickListener txtPlacar1LongClick = new View.OnLongClickListener() {
        @Override
        public boolean onLongClick(View v) {

            SelecionaPontos(1);
            return false;
        }
    };
    private View.OnLongClickListener txtPlacar2LongClick = new View.OnLongClickListener() {
        @Override
        public boolean onLongClick(View v) {

            SelecionaPontos(2);
            return false;
        }
    };
    private View.OnLongClickListener txtVitoria1LongClick = new View.OnLongClickListener() {
        @Override
        public boolean onLongClick(View v) {

            SelecionaPartidas(1);
            return false;
        }
    };
    private View.OnLongClickListener txtVitoria2LongClick = new View.OnLongClickListener() {
        @Override
        public boolean onLongClick(View v) {

            SelecionaPartidas(2);
            return false;
        }
    };
    private View.OnLongClickListener textJogadorPeLongClick = new View.OnLongClickListener() {
        @Override
        public boolean onLongClick(View v) {

            SelecionarJogador();
            return false;
        }
    };
    private View.OnClickListener btnDesfazer = new View.OnClickListener() {
        @Override
        public void onClick(View view) {

            try {

                //com um pedido em andamento, desfaz só ele; a mão anterior fica para o próximo toque
                if (TemPedidoAtivo()) {
                    DesfazerPedido();
                    return;
                }

                //mostra exatamente o que será desfeito
                PartidaJogada ultima = dbs.partidaJogadaDAO().getLast(partidaID);
                if (ultima == null || ultima.getJogadorID() <= 0) {
                    Toast.makeText(getContext(), R.string.desfazer_nada, Toast.LENGTH_LONG).show();
                    return;
                }

                new android.app.AlertDialog.Builder(getActivity())
                        .setMessage(TextoDesfazer(ultima))
                        .setCancelable(false)
                        .setNegativeButton(R.string.cancelar, new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {

                            }
                        })
                        .setPositiveButton(R.string.ok, new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialogInterface, int i) {

                                //List<PartidaJogada> partidaJogadaList = dbs.partidaJogadaDAO().getAll();
                                PartidaJogada partidaJogada = dbs.partidaJogadaDAO().getLast(partidaID);

                                //desfaz o ponto
                                if (partidaJogada != null && partidaJogada.getJogadorID() > 0) {

                                    //verifica se a jogada que está sendo desfeita fechou uma queda
                                    long timeVencedorID = getTimeVencedor(partidaJogada);
                                    int pontosAntes = (timeVencedorID == partida.getTime1ID()) ? partidaJogada.getPontosTime1() : partidaJogada.getPontosTime2();
                                    boolean deduzirQuedas = (pontosAntes + partidaJogada.getPontos() >= 12);

                                    //tudo numa transação: se algo falhar, nada fica pela metade
                                    dbs.runInTransaction(() -> {
                                        //quem estava na mesa nesta mão (mãos antigas não têm: usa a mesa atual)
                                        List<Jogador> mesaDaMao = MesaDaMao(partidaJogada.getPartidaJogadaID());

                                        //apaga a mão, os pedidos de truco e a mesa dela
                                        dbs.pedidoTrucoDAO().deleteByPartidaJogada(partidaJogada.getPartidaJogadaID());
                                        dbs.partidaJogadaJogadorDAO().deleteByPartidaJogada(partidaJogada.getPartidaJogadaID());
                                        dbs.partidaJogadaDAO().delete(partidaJogada);

                                        //o pé é recalculado pelas mãos que sobraram (não subtrai)
                                        partidaJogador = PartidaUtil.recalcularPe(dbs, partida.getPartidaID(), partidaJogada.getJogadorID());

                                        partida.setPontosTime1(partidaJogada.getPontosTime1());
                                        partida.setPontosTime2(partidaJogada.getPontosTime2());
                                        partida.setVitoriaTime1(partidaJogada.getVitoriasTime1());
                                        partida.setVitoriaTime2(partidaJogada.getVitoriasTime2());
                                        dbs.partidaDAO().update(partida);

                                        //a jogada desfeita fechou uma queda: estorna as quedas de quem estava na mesa
                                        if (deduzirQuedas)
                                            atualizarQuedas(timeVencedorID, -1, mesaDaMao);
                                    });

                                    jogadorPe = dbs.jogadorDAO().getJogador(partidaJogada.getJogadorID());
                                    //o pé da mão foi excluído do cadastro: volta para o primeiro da mesa
                                    if (jogadorPe == null)
                                        jogadorPe = dbs.jogadorDAO().getFirstJogador();
                                    CarregarTela();


                                } else {
                                    Toast.makeText(getContext(), R.string.erro_desfazer, Toast.LENGTH_LONG).show();
                                }


                            }
                        }).show();


            } catch (Exception e) {
                Log.e(TAG, e.getMessage());
                Toast.makeText(getContext(), e.getMessage(), Toast.LENGTH_LONG).show();
            }


        }
    };

    private BroadcastReceiver mNovaPartidaReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent.getAction().equals(Constantes.ACTION_NOVA_PARTIDA)) {

                try {

                    partidaID = SharedPreferencesUtil.getAppSharedPreferences(getContext()).getLong(SharedPreferencesUtil.KEY_PARTIDAID_ATIVA, 0);

                    QtdeJogadores = dbs.jogadorDAO().getMaxOrdem();
                    partida = dbs.partidaDAO().getPartida(partidaID);

//                jogadorPe = dbs.jogadorDAO().getJogador(partida.getJogadorID());
//                if (jogadorPe == null)
                    jogadorPe = dbs.jogadorDAO().getFirstJogador();

                    pedidosDaMao.clear();
                    AtualizarCorreu();
                    AplicarCoresTimes();
                    CarregarTela();
                } catch (Exception e) {
                    LogUtil.d(TAG, e.toString());
                }
            }
        }
    };

    public void SelecionaPontos(int time) {

        final AlertDialog.Builder d = new AlertDialog.Builder(getContext());
        LayoutInflater inflater = this.getLayoutInflater();
        View dialogView = inflater.inflate(layout.number_picker_dialog, null);
        d.setTitle(getString(R.string.pontos_do_time, time));
        d.setMessage(R.string.selecione_pontuacao);
        d.setView(dialogView);
        final NumberPicker numberPicker = (NumberPicker) dialogView.findViewById(id.dialog_number_picker);
        numberPicker.setMaxValue(11);
        numberPicker.setMinValue(0);
        numberPicker.setWrapSelectorWheel(false);
        numberPicker.setOnValueChangedListener(new NumberPicker.OnValueChangeListener() {
            @Override
            public void onValueChange(NumberPicker numberPicker, int i, int i1) {
                //Log.d(TAG, "onValueChange: ");
            }
        });
        d.setPositiveButton(R.string.ok, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialogInterface, int i) {
                //Log.d(TAG, "onClick: " + numberPicker.getValue());
                if (time == 1) {
                    partida.setPontosTime1(numberPicker.getValue());
                    textPlacar1.setText(String.valueOf(partida.getPontosTime1()));
                }
                if (time == 2) {
                    partida.setPontosTime2(numberPicker.getValue());
                    textPlacar2.setText(String.valueOf(partida.getPontosTime2()));
                }
            }
        });
        d.setNegativeButton(R.string.cancelar, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialogInterface, int i) {
            }
        });
        AlertDialog alertDialog = d.create();
        alertDialog.show();


    }

    public void SelecionaPartidas(int time) {

        final AlertDialog.Builder d = new AlertDialog.Builder(getContext());
        LayoutInflater inflater = this.getLayoutInflater();
        View dialogView = inflater.inflate(layout.number_picker_dialog, null);
        d.setTitle(getString(R.string.partidas_do_time, time));
        d.setMessage(R.string.selecione_pontuacao);
        d.setView(dialogView);
        final NumberPicker numberPicker = (NumberPicker) dialogView.findViewById(id.dialog_number_picker);
        numberPicker.setMaxValue(20);
        numberPicker.setMinValue(0);
        numberPicker.setWrapSelectorWheel(false);
        numberPicker.setOnValueChangedListener(new NumberPicker.OnValueChangeListener() {
            @Override
            public void onValueChange(NumberPicker numberPicker, int i, int i1) {
                //Log.d(TAG, "onValueChange: ");
            }
        });
        d.setPositiveButton(R.string.ok, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialogInterface, int i) {
                //Log.d(TAG, "onClick: " + numberPicker.getValue());
                if (time == 1) {
                    partida.setVitoriaTime1(numberPicker.getValue());
                    textPartidas1.setText(String.valueOf(partida.getVitoriaTime1()));
                }
                if (time == 2) {
                    partida.setVitoriaTime2(numberPicker.getValue());
                    textPartidas2.setText(String.valueOf(partida.getVitoriaTime2()));
                }
            }
        });
        d.setNegativeButton(R.string.cancelar, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialogInterface, int i) {
            }
        });
        AlertDialog alertDialog = d.create();
        alertDialog.show();
    }

    /** Troca o pé: cards dos jogadores na mesa, com o pé atual marcado. */
    private void SelecionarJogador() {
        EscolherJogador(getString(R.string.selecione_jogador), dbs.jogadorDAO().getJogadoresNaPartida(), jogadorPe, false,
                jogador -> {
                    jogadorPe = jogador;
                    //após trocar o pé, carrega os dados do novo pé selecionado
                    CarregarTela();
                });
    }

    private void FindNextJogador() {

        int _ordem = jogadorPe.getOrdem() + 1;

        if (_ordem > QtdeJogadores)
            _ordem = 1;

        jogadorPe = dbs.jogadorDAO().getJogadorByOrdem(_ordem);

        if (jogadorPe != null) {
            textJogadorPe.setText(jogadorPe.getNome());
            partidaJogador = dbs.partidaJogadorDAO().getByJogadorPartida(jogadorPe.getJogadorID(), partida.getPartidaID());

            Time time = dbs.timeDAO().getTime(jogadorPe.getTimeID());
            if (time != null)
                textTimePe.setText(time.getNome());
            AplicarCorTimePe(time);
        }
    }

    private void CarregarTela() {

        if (jogadorPe != null && partida != null) {

            partidaJogador = dbs.partidaJogadorDAO().getByJogadorPartida(jogadorPe.getJogadorID(), partida.getPartidaID());

            //inclui se não achar
            if (partidaJogador == null) {
                partidaJogador = new PartidaJogador();
                partidaJogador.setJogadorID(jogadorPe.getJogadorID());
                partidaJogador.setPartidaID(partida.getPartidaID());
                partidaJogador.setTimeJogadorID(jogadorPe.getTimeID());
                partidaJogador.setPartidaJogadorID(dbs.partidaJogadorDAO().insert(partidaJogador));
            }

            partida.setJogadorID(jogadorPe.getJogadorID());


            textJogadorPe.setText(jogadorPe.getNome());
            Time time = dbs.timeDAO().getTime(jogadorPe.getTimeID());
            if (time != null)
                textTimePe.setText(time.getNome());
            AplicarCorTimePe(time);

            textPontosPartida.setText(getString(R.string.vale_ponto, PontoPartida));

            textPlacar1.setText(Objects.toString(partida.getPontosTime1(), null));
            textPartidas1.setText(Objects.toString(partida.getVitoriaTime1(), null));
            textPlacar2.setText(Objects.toString(partida.getPontosTime2(), null));
            textPartidas2.setText(Objects.toString(partida.getVitoriaTime2(), null));
            textPlacar1.setText(Objects.toString(partida.getPontosTime1(), null));


            AtualizarQuadros();
            AplicarMaoDeOnze();
        }
    }

    /**
     * Pinta os quadros de pontos e partidas conforme o estilo escolhido nas Configurações
     * (preenchido ou só a borda) e destaca o placar do time que está com 11 pontos.
     */
    private void AtualizarQuadros() {
        if (partida == null || getContext() == null)
            return;

        boolean preenchido = !SharedPreferencesUtil.ESTILO_PLACAR_BORDA.equals(
                SharedPreferencesUtil.getAppSharedPreferences(getContext())
                        .getString(SharedPreferencesUtil.KEY_ESTILO_PLACAR, SharedPreferencesUtil.ESTILO_PLACAR_PREENCHIDO));

        int cor1 = CorTimeUtil.getCor(getContext(), dbs.timeDAO().getTime(partida.getTime1ID()));
        int cor2 = CorTimeUtil.getCor(getContext(), dbs.timeDAO().getTime(partida.getTime2ID()));
        AtualizarQuadrosTime(cor1, partida.getPontosTime1() == 11, preenchido, textPlacar1, textPartidas1);
        AtualizarQuadrosTime(cor2, partida.getPontosTime2() == 11, preenchido, textPlacar2, textPartidas2);
    }

    private void AtualizarQuadrosTime(int cor, boolean maoDeOnze, boolean preenchido, TextView placar, TextView partidas) {
        TypedValue typedValue = new TypedValue();
        getContext().getTheme().resolveAttribute(R.attr.textColor, typedValue, true);
        int corTexto = ContextCompat.getColor(getContext(), typedValue.resourceId);
        getContext().getTheme().resolveAttribute(R.attr.textColorNegativo, typedValue, true);
        int corNegativo = ContextCompat.getColor(getContext(), typedValue.resourceId);
        int corBranco = ContextCompat.getColor(getContext(), R.color.white);

        boolean preencher = preenchido && cor != 0;
        //no 11 o placar fica só com a borda, para o número vermelho continuar legível
        CorTimeUtil.aplicarQuadro(placar, cor, preencher && !maoDeOnze);
        CorTimeUtil.aplicarQuadro(partidas, cor, preencher);

        placar.setTextColor(maoDeOnze ? corNegativo : (preencher ? corBranco : corTexto));
        partidas.setTextColor(preencher ? corBranco : corTexto);
    }

    /**
     * Credita (fator = 1) ou estorna (fator = -1) uma queda para os jogadores que estão
     * na mesa (Ordem > 0), conforme o time atual de cada um.
     */
    private void atualizarQuedas(long timeVencedorID, int fator) {
        atualizarQuedas(timeVencedorID, fator, dbs.jogadorDAO().getJogadoresNaPartida());
    }

    /**
     * Jogadores da mesa gravada na mão (só ID e time); sem mesa gravada (mãos antigas), a mesa atual.
     */
    private List<Jogador> MesaDaMao(long partidaJogadaID) {
        List<PartidaJogadaJogador> linhas = dbs.partidaJogadaJogadorDAO().getByPartidaJogada(partidaJogadaID);
        if (linhas.isEmpty())
            return dbs.jogadorDAO().getJogadoresNaPartida();
        List<Jogador> mesa = new ArrayList<>();
        for (PartidaJogadaJogador linha : linhas) {
            Jogador jogador = new Jogador();
            jogador.setJogadorID(linha.getJogadorID());
            jogador.setTimeID(linha.getTimeID());
            mesa.add(jogador);
        }
        return mesa;
    }

    private void atualizarQuedas(long timeVencedorID, int fator, List<Jogador> jogadoresNaMesa) {

        for (Jogador jogador : jogadoresNaMesa) {

            PartidaJogador objPartidaJogador;

            //o pé já está em memória com a mão atual somada, usa o mesmo objeto para não perder a alteração
            if (partidaJogador != null && partidaJogador.getJogadorID() == jogador.getJogadorID())
                objPartidaJogador = partidaJogador;
            else
                objPartidaJogador = dbs.partidaJogadorDAO().getByJogadorPartida(jogador.getJogadorID(), partida.getPartidaID());

            boolean incluir = (objPartidaJogador == null);
            if (incluir) {
                objPartidaJogador = new PartidaJogador();
                objPartidaJogador.setJogadorID(jogador.getJogadorID());
                objPartidaJogador.setPartidaID(partida.getPartidaID());
            }

            objPartidaJogador.setTimeJogadorID(jogador.getTimeID());

            if (jogador.getTimeID() == timeVencedorID) {
                if (fator > 0)
                    objPartidaJogador.somarQuedasGanhas();
                else if (objPartidaJogador.getQuedasGanhas() > 0)
                    objPartidaJogador.deduzirQuedasGanhas();
            } else {
                if (fator > 0)
                    objPartidaJogador.somarQuedasPerdidas();
                else if (objPartidaJogador.getQuedasPerdidas() > 0)
                    objPartidaJogador.deduzirQuedasPerdidas();
            }

            if (incluir)
                objPartidaJogador.setPartidaJogadorID(dbs.partidaJogadorDAO().insert(objPartidaJogador));
            else
                dbs.partidaJogadorDAO().update(objPartidaJogador);
        }
    }

    /**
     * Retorna o time que ganhou a mão registrada na jogada.
     */
    /**
     * Mensagem do Desfazer: pontos, time que ganhou a mão, pé e se a mão fechou uma queda.
     */
    private String TextoDesfazer(PartidaJogada jogada) {
        long timeVencedorID = getTimeVencedor(jogada);
        String nomeTime = (timeVencedorID == partida.getTime1ID()) ? partida.getNomeTime1() : partida.getNomeTime2();
        if (nomeTime == null || nomeTime.isEmpty()) {
            Time time = dbs.timeDAO().getTime(timeVencedorID);
            nomeTime = (time != null) ? time.getNome() : "";
        }
        Jogador pe = dbs.jogadorDAO().getJogador(jogada.getJogadorID());
        String nomePe = (pe != null) ? pe.getNome() : getString(R.string.jogador_excluido);
        String pontos = getResources().getQuantityString(R.plurals.qtde_pontos, jogada.getPontos(), jogada.getPontos());

        String texto = getString(R.string.desfazer_detalhe, pontos, nomeTime, nomePe);
        //mesma regra do desfazer: a mão fechou a queda se levou o vencedor a 12
        int pontosAntes = (timeVencedorID == partida.getTime1ID()) ? jogada.getPontosTime1() : jogada.getPontosTime2();
        if (pontosAntes + jogada.getPontos() >= 12)
            texto += "\n\n" + getString(R.string.desfazer_queda);
        return texto;
    }

    private long getTimeVencedor(PartidaJogada partidaJogada) {
        long timeIDPe = (partidaJogada.getTimeID() == null) ? 0 : partidaJogada.getTimeID();

        if (timeIDPe == partida.getTime1ID())
            return partidaJogada.isVitoria() ? partida.getTime1ID() : partida.getTime2ID();
        else
            return partidaJogada.isVitoria() ? partida.getTime2ID() : partida.getTime1ID();
    }

    /**
     * Etiqueta do time do pé: fundo na cor do time e texto branco; sem cor, volta ao visual padrão.
     */
    private void AplicarCorTimePe(Time time) {
        CorTimeUtil.aplicarEtiqueta(textTimePe, CorTimeUtil.getCor(getContext(), time), corTextoPadraoTimePe);
    }

    /**
     * Nomes dos times (acima dos placares) e botões de vitória na cor de cada time.
     */
    @Override
    public void onResume() {
        super.onResume();
        PrepararNarrador();
        RecarregarSeTimeTrocado();
        //reaplica as cores e o estilo do placar (podem ter mudado nas Configurações)
        AplicarCoresTimes();
        ConferirTimesAtivos();
        //as configurações do Correu e da mão de 11 podem ter mudado
        AplicarMaoDeOnze();
        AtualizarCorreu();
    }

    @Override
    public void onDestroyView() {
        if (narrador != null) {
            narrador.encerrar();
            narrador = null;
        }
        super.onDestroyView();
    }

    private String OpcaoNarrar() {
        return SharedPreferencesUtil.getAppSharedPreferences(getContext())
                .getString(SharedPreferencesUtil.KEY_NARRAR_PLACAR, SharedPreferencesUtil.NARRAR_DESLIGADO);
    }

    /** Liga o leitor de voz antes da primeira mão (ele demora um pouco para ficar pronto). */
    private void PrepararNarrador() {
        if (narrador == null && !SharedPreferencesUtil.NARRAR_DESLIGADO.equals(OpcaoNarrar()))
            narrador = new NarradorUtil(requireContext());
    }

    private boolean MarcarPedidos() {
        return SharedPreferencesUtil.getAppSharedPreferences(requireContext())
                .getBoolean(SharedPreferencesUtil.KEY_MARCAR_PEDIDOS, true);
    }

    /**
     * Aviso visual da queda: o quadro de quedas do vencedor pisca, uma faixa mostra o placar
     * de quedas e, se ligado nas configurações, o celular vibra.
     */
    private void AvisarQueda(boolean vencedorTime1) {
        if (partida == null || getView() == null)
            return;

        TextView quadro = vencedorTime1 ? textPartidas1 : textPartidas2;
        quadro.animate().cancel();
        quadro.setScaleX(1f);
        quadro.setScaleY(1f);
        PulsarQuadro(quadro, 3);

        String nome = (vencedorTime1 ? textTime1Nome : textTime2Nome).getText().toString();
        int quedas1 = partida.getVitoriaTime1(), quedas2 = partida.getVitoriaTime2();
        long timeID = vencedorTime1 ? partida.getTime1ID() : partida.getTime2ID();
        int seguidas = SequenciasUtil.atualDoTime(
                dbs.partidaJogadaDAO().getQuedasFechadasByPartida(partida.getPartidaID()), timeID);
        String texto = quedas1 == quedas2
                ? getString(R.string.aviso_queda_empate, nome, quedas1, quedas2)
                : NarradorUtil.seteAUm(quedas1, quedas2)
                ? getString(R.string.aviso_queda_sete_a_um, nome)
                : seguidas >= 2
                ? getString(R.string.aviso_queda_seguida, nome, seguidas, quedas1, quedas2)
                : getString(R.string.aviso_queda, nome, quedas1, quedas2);
        Snackbar.make(getView(), texto, Snackbar.LENGTH_LONG).show();

        if (SharedPreferencesUtil.getAppSharedPreferences(requireContext())
                .getBoolean(SharedPreferencesUtil.KEY_VIBRAR_QUEDA, true)) {
            VibratorManager vibradores = requireContext().getSystemService(VibratorManager.class);
            if (vibradores != null)
                vibradores.getDefaultVibrator().vibrate(
                        VibrationEffect.createWaveform(new long[]{0, 150, 120, 150}, -1));
        }
    }

    /** Faixa com a brincadeira do 7 x 1 nos pontos (aparece mesmo com a narração desligada). */
    private void AvisarSeteAUm() {
        if (partida == null || getView() == null
                || !NarradorUtil.seteAUm(partida.getPontosTime1(), partida.getPontosTime2()))
            return;
        String nome = (partida.getPontosTime1() == 7 ? textTime1Nome : textTime2Nome).getText().toString();
        Snackbar.make(getView(), getString(R.string.aviso_sete_a_um, nome), Snackbar.LENGTH_LONG).show();
    }

    /** Cresce e volta o quadro, "vezes" vezes. */
    private void PulsarQuadro(View quadro, int vezes) {
        if (vezes <= 0)
            return;
        quadro.animate().scaleX(1.25f).scaleY(1.25f).setDuration(160)
                .withEndAction(() -> quadro.animate().scaleX(1f).scaleY(1f).setDuration(160)
                        .withEndAction(() -> PulsarQuadro(quadro, vezes - 1)))
                .start();
    }

    /** Narra o placar depois da mão, conforme a opção "Narrar placar". */
    private void NarrarMao(int antes1, int antes2, boolean vencedorTime1) {
        String opcao = OpcaoNarrar();
        if (SharedPreferencesUtil.NARRAR_DESLIGADO.equals(opcao) || partida == null)
            return;
        PrepararNarrador();
        boolean fechouQueda = partida.getPontosTime1() == 0 && partida.getPontosTime2() == 0;
        //a queda que acabou de fechar é a última da partida: o perdedor morreu na praia?
        boolean morreuNaPraia = false;
        if (fechouQueda) {
            List<ViradasUtil.Queda> quedas = ViradasUtil.quedas(dbs.partidaJogadaDAO().getMaosByPartida(partida.getPartidaID()));
            morreuNaPraia = !quedas.isEmpty() && quedas.get(quedas.size() - 1).morreuNaPraia;
        }
        narrador.narrarMao(opcao, textTime1Nome.getText().toString(), textTime2Nome.getText().toString(),
                antes1, antes2, partida.getPontosTime1(), partida.getPontosTime2(),
                fechouQueda, vencedorTime1, partida.getVitoriaTime1(), partida.getVitoriaTime2(), morreuNaPraia);
    }

    /**
     * A tela de Times pode ter trocado um time da partida (correção): relê a partida e o
     * jogador do pé do banco, mantendo o pé atual.
     */
    private void RecarregarSeTimeTrocado() {
        if (partida == null)
            return;
        Partida atual = dbs.partidaDAO().getPartida(partida.getPartidaID());
        Jogador peAtual = jogadorPe == null ? null : dbs.jogadorDAO().getJogador(jogadorPe.getJogadorID());
        boolean mudou = atual != null && (atual.getTime1ID() != partida.getTime1ID() || atual.getTime2ID() != partida.getTime2ID()
                || (peAtual != null && peAtual.getTimeID() != jogadorPe.getTimeID()));
        if (!mudou)
            return;

        atual.setJogadorID(partida.getJogadorID());
        partida = atual;
        if (peAtual != null)
            jogadorPe = peAtual;
        Time time = dbs.timeDAO().getTime(partida.getTime1ID());
        if (time != null)
            textTime1Nome.setText(time.getNome());
        time = dbs.timeDAO().getTime(partida.getTime2ID());
        if (time != null)
            textTime2Nome.setText(time.getNome());
        CarregarTela();
    }

    /**
     * Avisa se os times da partida não são os times ativos (ex.: Montar mesa com outros times
     * e nova partida cancelada), com atalho para a tela de Times; o placar não é bloqueado.
     */
    private void ConferirTimesAtivos() {
        if (partida == null || avisoTimesAberto)
            return;
        Time time1 = dbs.timeDAO().getTime(partida.getTime1ID());
        Time time2 = dbs.timeDAO().getTime(partida.getTime2ID());
        if (time1 != null && time2 != null && Boolean.TRUE.equals(time1.isAtivo()) && Boolean.TRUE.equals(time2.isAtivo()))
            return;

        avisoTimesAberto = true;
        new AlertDialog.Builder(getContext())
                .setMessage(R.string.aviso_times_partida)
                .setNegativeButton(R.string.fechar, null)
                .setPositiveButton(R.string.abrir_times, (dialog, which) ->
                        Navigation.findNavController(requireView()).navigate(R.id.nav_times))
                .setOnDismissListener(dialog -> avisoTimesAberto = false)
                .show();
    }

    /**
     * Sem partida em andamento: aviso no lugar do placar com o atalho para escolher os times.
     * Com partida mas sem mesa: atalho para montar a mesa.
     */
    private void MostrarSemPartida(View root) {
        root.findViewById(R.id.jogo_sem_partida).setVisibility(View.VISIBLE);
        TextView texto = root.findViewById(R.id.jogo_sem_partida_texto);
        MaterialButton botao = root.findViewById(R.id.jogo_sem_partida_botao);
        Bundle argumentos = new Bundle();
        if (partida == null) {
            texto.setText(R.string.sem_partida_em_andamento);
            botao.setText(R.string.escolher_times);
            botao.setIconResource(R.drawable.baseline_compare_arrows_24);
            argumentos.putBoolean(TimesFragment.ARG_ESCOLHER, true);
            botao.setOnClickListener(v -> Navigation.findNavController(root).navigate(R.id.nav_times, argumentos));
        } else {
            texto.setText(R.string.sem_mesa);
            botao.setText(R.string.montar_mesa);
            botao.setIconResource(R.drawable.baseline_groups_24);
            argumentos.putBoolean(JogadoresFragment.ARG_MONTAR_MESA, true);
            botao.setOnClickListener(v -> Navigation.findNavController(root).navigate(R.id.nav_jogadores, argumentos));
        }
    }

    private void AplicarCoresTimes() {
        if (partida == null)
            return;

        AplicarCorTime(dbs.timeDAO().getTime(partida.getTime1ID()), textTime1Nome, buttonVitoriaTime1, corTextoPadraoTime1, corPadraoBotaoTime1);
        AplicarCorTime(dbs.timeDAO().getTime(partida.getTime2ID()), textTime2Nome, buttonVitoriaTime2, corTextoPadraoTime2, corPadraoBotaoTime2);
        AtualizarQuadros();
    }

    private void AplicarCorTime(Time time, TextView textNome, ImageButton botaoVitoria, ColorStateList corTextoPadrao, ColorStateList corBotaoPadrao) {
        int cor = CorTimeUtil.getCor(getContext(), time);
        if (cor != 0) {
            textNome.setTextColor(cor);
            botaoVitoria.setBackgroundTintList(ColorStateList.valueOf(cor));
        } else {
            textNome.setTextColor(corTextoPadrao);
            botaoVitoria.setBackgroundTintList(corBotaoPadrao);
        }
    }

    private void FinalizaRodada() {
        pedidosDaMao.clear();
        PontoPartida = 1;
        buttonTrucar.setText(R.string.truco);
        AtualizarCorreu();

        dbs.partidaJogadorDAO().update(partidaJogador);

        FindNextJogador();
        CarregarTela();

        dbs.partidaDAO().update(partida);

    }

}