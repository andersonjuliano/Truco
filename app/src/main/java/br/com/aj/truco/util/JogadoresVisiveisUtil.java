package br.com.aj.truco.util;

import android.content.Context;
import android.content.SharedPreferences;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import br.com.aj.truco.R;
import br.com.aj.truco.classe.Jogador;
import br.com.aj.truco.classe.RankingJogador;
import br.com.aj.truco.dao.AppRoomDatabase;

/**
 * Jogadores mostrados no Ranking, nas Conquistas e na Retrospectiva: todos, os ativos (padrão) ou
 * os escolhidos na lista. A escolha é uma só para as três telas.
 */
public class JogadoresVisiveisUtil {

    public static final String TODOS = "todos";
    public static final String ATIVOS = "ativos";
    public static final String ESCOLHIDOS = "escolhidos";

    private JogadoresVisiveisUtil() {
    }

    /** Ids dos jogadores mostrados; null = todos, sem filtro. */
    public static Set<Long> visiveis(Context context, AppRoomDatabase dbs) {
        return visiveis(modo(context), dbs.jogadorDAO().getAll(), escolhidos(context));
    }

    static Set<Long> visiveis(String modo, List<Jogador> jogadores, Set<Long> escolhidos) {
        if (TODOS.equals(modo))
            return null;
        Set<Long> ids = new HashSet<>();
        for (Jogador j : jogadores)
            if (ESCOLHIDOS.equals(modo) ? escolhidos.contains(j.getJogadorID()) : Boolean.TRUE.equals(j.isAtivo()))
                ids.add(j.getJogadorID());
        return ids;
    }

    public static boolean mostrar(Set<Long> visiveis, long jogadorID) {
        return visiveis == null || visiveis.contains(jogadorID);
    }

    /** Só as linhas dos jogadores mostrados; a dupla precisa dos dois. */
    public static List<RankingJogador> filtrar(List<RankingJogador> lista, Set<Long> visiveis) {
        List<RankingJogador> resultado = new ArrayList<>();
        for (RankingJogador r : lista)
            if (mostrar(visiveis, r.JogadorID) && (r.Jogador2ID == 0 || mostrar(visiveis, r.Jogador2ID)))
                resultado.add(r);
        return resultado;
    }

    /** Liga o botão da tela: mostra a escolha atual e, ao tocar, abre a janela. */
    public static void ligarBotao(TextView botao, AppRoomDatabase dbs, Runnable aoMudar) {
        atualizarBotao(botao, dbs);
        botao.setOnClickListener(v -> escolher(v.getContext(), dbs, () -> {
            atualizarBotao(botao, dbs);
            aoMudar.run();
        }));
    }

    private static void atualizarBotao(TextView botao, AppRoomDatabase dbs) {
        Context context = botao.getContext();
        String modo = modo(context);
        if (TODOS.equals(modo))
            botao.setText(R.string.jogadores_visiveis_todos);
        else if (ESCOLHIDOS.equals(modo))
            botao.setText(context.getString(R.string.jogadores_visiveis_escolhidos,
                    visiveis(context, dbs).size(), dbs.jogadorDAO().CountAll()));
        else
            botao.setText(R.string.jogadores_visiveis_ativos);
    }

    /** Janela com Todos, Ativos e Escolher (a lista só aparece em Escolher). */
    private static void escolher(Context context, AppRoomDatabase dbs, Runnable aoMudar) {
        View conteudo = LayoutInflater.from(context).inflate(R.layout.dialog_jogadores_visiveis, null);
        RadioGroup opcoes = conteudo.findViewById(R.id.jogadores_visiveis_opcoes);
        LinearLayout lista = conteudo.findViewById(R.id.jogadores_visiveis_lista);

        List<Jogador> jogadores = dbs.jogadorDAO().getAllOrdem();
        //na primeira vez a lista já vem com os ativos marcados
        Set<Long> salvos = escolhidos(context);
        Set<Long> marcados = visiveis(salvos.isEmpty() ? ATIVOS : ESCOLHIDOS, jogadores, salvos);

        AlertDialog dialogo = new AlertDialog.Builder(context)
                .setTitle(R.string.jogadores_visiveis_titulo)
                .setView(conteudo)
                .setNegativeButton(R.string.cancelar, null)
                .setPositiveButton(R.string.ok, (dialog, which) -> {
                    int opcao = opcoes.getCheckedRadioButtonId();
                    salvar(context, opcao == R.id.jogadores_visiveis_opcao_todos ? TODOS
                            : opcao == R.id.jogadores_visiveis_opcao_escolher ? ESCOLHIDOS : ATIVOS, marcados);
                    aoMudar.run();
                })
                .create();

        //em Escolher é preciso marcar pelo menos um
        Runnable atualizar = () -> {
            boolean escolher = opcoes.getCheckedRadioButtonId() == R.id.jogadores_visiveis_opcao_escolher;
            lista.setVisibility(escolher ? View.VISIBLE : View.GONE);
            Button ok = dialogo.getButton(AlertDialog.BUTTON_POSITIVE);
            if (ok != null)
                ok.setEnabled(!escolher || !marcados.isEmpty());
        };
        for (Jogador j : jogadores) {
            CheckBox caixa = new CheckBox(context);
            caixa.setText(j.getNome());
            caixa.setTextSize(18);
            caixa.setChecked(marcados.contains(j.getJogadorID()));
            caixa.setOnCheckedChangeListener((v, marcado) -> {
                if (marcado)
                    marcados.add(j.getJogadorID());
                else
                    marcados.remove(j.getJogadorID());
                atualizar.run();
            });
            lista.addView(caixa);
        }
        String modo = modo(context);
        opcoes.check(TODOS.equals(modo) ? R.id.jogadores_visiveis_opcao_todos
                : ESCOLHIDOS.equals(modo) ? R.id.jogadores_visiveis_opcao_escolher : R.id.jogadores_visiveis_opcao_ativos);
        opcoes.setOnCheckedChangeListener((group, id) -> atualizar.run());
        dialogo.setOnShowListener(d -> atualizar.run());
        dialogo.show();
    }

    private static String modo(Context context) {
        return SharedPreferencesUtil.getAppSharedPreferences(context)
                .getString(SharedPreferencesUtil.KEY_JOGADORES_MODO, ATIVOS);
    }

    private static Set<Long> escolhidos(Context context) {
        Set<Long> ids = new HashSet<>();
        for (String id : SharedPreferencesUtil.getAppSharedPreferences(context)
                .getStringSet(SharedPreferencesUtil.KEY_JOGADORES_VISIVEIS, new HashSet<>()))
            ids.add(Long.parseLong(id));
        return ids;
    }

    /** A lista só é gravada em Escolher: ao trocar de opção, os marcados continuam salvos. */
    private static void salvar(Context context, String modo, Set<Long> marcados) {
        SharedPreferences.Editor editor = SharedPreferencesUtil.getAppSharedPreferences(context).edit()
                .putString(SharedPreferencesUtil.KEY_JOGADORES_MODO, modo);
        if (ESCOLHIDOS.equals(modo)) {
            Set<String> ids = new HashSet<>();
            for (long id : marcados)
                ids.add(String.valueOf(id));
            editor.putStringSet(SharedPreferencesUtil.KEY_JOGADORES_VISIVEIS, ids);
        }
        editor.apply();
    }

    /** Volta ao padrão (Apagar tudo); grava na hora porque o app reinicia em seguida. */
    public static void limpar(Context context) {
        SharedPreferencesUtil.getAppSharedPreferences(context).edit()
                .remove(SharedPreferencesUtil.KEY_JOGADORES_MODO)
                .remove(SharedPreferencesUtil.KEY_JOGADORES_VISIVEIS)
                .commit();
    }
}
