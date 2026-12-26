package br.com.aj.truco.ui;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.format.DateFormat;
import android.view.View;
import android.widget.Toast;

import java.util.Date;
import java.util.List;
import java.util.Map;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import androidx.appcompat.app.ActionBar;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.SwitchPreferenceCompat;

import br.com.aj.truco.BaseActivity;
import br.com.aj.truco.R;
import br.com.aj.truco.classe.Partida;
import br.com.aj.truco.classe.PartidaJogada;
import br.com.aj.truco.dao.AppRoomDatabase;
import br.com.aj.truco.util.BackupUtil;
import br.com.aj.truco.util.JogadoresVisiveisUtil;
import br.com.aj.truco.util.RegistroErrosUtil;
import br.com.aj.truco.util.ReparoUtil;
import br.com.aj.truco.util.SharedPreferencesUtil;

public class SettingsActivity extends BaseActivity {

    private static final String KEY_EXPORTAR = "KEY_EXPORTAR";
    private static final String KEY_PASTA_BACKUP_ESCOLHER = "KEY_PASTA_BACKUP_ESCOLHER";
    private static final String KEY_IMPORTAR = "KEY_IMPORTAR";
    private static final String KEY_REPARAR_HISTORICO = "KEY_REPARAR_HISTORICO";
    private static final String KEY_REGISTRO_ERROS = "KEY_REGISTRO_ERROS";
    private static final String KEY_APAGAR_TUDO = "KEY_APAGAR_TUDO";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.settings_activity);
        setDisplayHomeAsUpEnabled(true, true);


        if (savedInstanceState == null) {
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.settings, new SettingsFragment())
                    .commit();
        }
        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.setDisplayHomeAsUpEnabled(true);
        }


    }

    public static class SettingsFragment extends PreferenceFragmentCompat {

        //exportar: o usuário escolhe onde salvar o backup (Drive, Downloads...)
        private final ActivityResultLauncher<Intent> exportarLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(), resultado -> {
                    if (resultado.getResultCode() == Activity.RESULT_OK && resultado.getData() != null && resultado.getData().getData() != null)
                        BackupUtil.concluirExportacao(requireContext(), resultado.getData().getData());
                });

        //importar: o usuário escolhe o arquivo de backup e confirma a substituição dos dados
        private final ActivityResultLauncher<Intent> importarLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(), resultado -> {
                    if (resultado.getResultCode() != Activity.RESULT_OK || resultado.getData() == null || resultado.getData().getData() == null)
                        return;
                    final Uri origem = resultado.getData().getData();
                    new android.app.AlertDialog.Builder(requireContext())
                            .setMessage(R.string.backup_importar_confirmar)
                            .setCancelable(false)
                            .setNegativeButton(R.string.cancelar, null)
                            .setPositiveButton(R.string.ok, (dialogInterface, i) -> BackupUtil.concluirImportacao(requireActivity(), origem))
                            .show();
                });

        //backup automático: o usuário escolhe a pasta uma vez e a permissão fica guardada
        private final ActivityResultLauncher<Uri> pastaLauncher = registerForActivityResult(
                new ActivityResultContracts.OpenDocumentTree(), pasta -> {
                    if (pasta == null)
                        return;
                    int acesso = Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION;
                    Uri anterior = SharedPreferencesUtil.getPastaBackup(requireContext());
                    requireContext().getContentResolver().takePersistableUriPermission(pasta, acesso);
                    if (anterior != null && !anterior.equals(pasta)) {
                        try {
                            requireContext().getContentResolver().releasePersistableUriPermission(anterior, acesso);
                        } catch (SecurityException e) {
                            //a permissão anterior já não existia
                        }
                    }
                    SharedPreferencesUtil.setPastaBackup(requireContext(), pasta);
                    SwitchPreferenceCompat automatico = findPreference(SharedPreferencesUtil.KEY_BACKUP_AUTOMATICO);
                    if (automatico != null)
                        automatico.setChecked(true);
                    atualizarResumoPasta();
                });

        @Override
        public void onResume() {
            super.onResume();
            atualizarResumoPasta();
        }

        /** "Download · último em 12/12/2026" ou o convite para escolher a pasta. */
        private void atualizarResumoPasta() {
            Preference pasta = findPreference(KEY_PASTA_BACKUP_ESCOLHER);
            if (pasta == null)
                return;
            String nome = BackupUtil.nomePasta(requireContext());
            long data = BackupUtil.dataUltimoBackup(requireContext());
            if (nome == null)
                pasta.setSummary(R.string.backup_pasta_escolher);
            else if (data == 0)
                pasta.setSummary(getString(R.string.backup_pasta_nenhum, nome));
            else
                pasta.setSummary(getString(R.string.backup_pasta_resumo, nome,
                        DateFormat.getDateFormat(requireContext()).format(new Date(data))));
        }

        @Override
        public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
            setPreferencesFromResource(R.xml.root_preferences, rootKey);

            ListPreference tema = findPreference(SharedPreferencesUtil.KEY_TEMA);
            if (tema != null) {
                //garante que a lista mostre o tema atual (inclusive o convertido da opção antiga)
                tema.setValue(SharedPreferencesUtil.getTema(requireContext()));
                tema.setOnPreferenceChangeListener((preference, newValue) -> {
                    SharedPreferencesUtil.aplicarTema((String) newValue);
                    return true;
                });
            }

            aoTocar(KEY_EXPORTAR, () -> exportarLauncher.launch(BackupUtil.intentExportar(requireContext())));
            aoTocar(KEY_IMPORTAR, () -> importarLauncher.launch(BackupUtil.intentImportar()));
            aoTocar(KEY_REPARAR_HISTORICO, this::confirmarReparo);
            aoTocar(KEY_APAGAR_TUDO, this::confirmarApagarTudo);
            aoTocar(KEY_REGISTRO_ERROS, this::mostrarRegistroErros);
            aoTocar(KEY_PASTA_BACKUP_ESCOLHER, () -> pastaLauncher.launch(null));

            //ligar o backup automático sem pasta: escolhe a pasta primeiro (cancelar deixa desligado)
            SwitchPreferenceCompat automatico = findPreference(SharedPreferencesUtil.KEY_BACKUP_AUTOMATICO);
            if (automatico != null)
                automatico.setOnPreferenceChangeListener((preference, novo) -> {
                    if ((Boolean) novo && BackupUtil.nomePasta(requireContext()) == null) {
                        pastaLauncher.launch(null);
                        return false;
                    }
                    return true;
                });
        }

        private void aoTocar(String chave, Runnable acao) {
            Preference preferencia = findPreference(chave);
            if (preferencia != null)
                preferencia.setOnPreferenceClickListener(p -> {
                    acao.run();
                    return true;
                });
        }

        /** Últimos erros do app, para compartilhar ou limpar. */
        private void mostrarRegistroErros() {
            String texto = RegistroErrosUtil.montarTexto(requireContext());
            android.app.AlertDialog.Builder dialogo = new android.app.AlertDialog.Builder(requireContext())
                    .setTitle(R.string.registro_erros)
                    .setMessage(texto == null ? getString(R.string.registro_erros_vazio) : texto)
                    .setNegativeButton(R.string.fechar, null);
            if (texto != null)
                dialogo.setPositiveButton(R.string.registro_erros_compartilhar, (dialog, which) -> {
                    Intent envio = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, texto);
                    startActivity(Intent.createChooser(envio, getString(R.string.registro_erros)));
                });
            if (!RegistroErrosUtil.lerErros(requireContext()).isEmpty())
                dialogo.setNeutralButton(R.string.registro_erros_limpar, (dialog, which) -> {
                    RegistroErrosUtil.limpar(requireContext());
                    Toast.makeText(requireContext(), R.string.registro_erros_limpo, Toast.LENGTH_SHORT).show();
                });
            dialogo.show();
        }

        /** Mostra as mãos que podem ser recriadas e só grava se o usuário confirmar. */
        private void confirmarReparo() {
            AppRoomDatabase dbs = AppRoomDatabase.getDatabase(requireContext());
            long ativa = SharedPreferencesUtil.getAppSharedPreferences(requireContext())
                    .getLong(SharedPreferencesUtil.KEY_PARTIDAID_ATIVA, 0);
            ReparoUtil.Resultado resultado = ReparoUtil.analisar(dbs, ativa);
            String semSolucao = resultado.semSolucao == 0 ? ""
                    : "\n\n" + getString(R.string.reparar_historico_sem_solucao, resultado.semSolucao);

            android.app.AlertDialog.Builder dialogo = new android.app.AlertDialog.Builder(requireContext())
                    .setTitle(R.string.reparar_historico);
            if (resultado.maos.isEmpty()) {
                dialogo.setMessage(resultado.semSolucao == 0 ? getString(R.string.reparar_historico_nada) : semSolucao.trim())
                        .setPositiveButton(R.string.ok, null).show();
                return;
            }

            StringBuilder partidas = new StringBuilder();
            for (Map.Entry<Long, List<PartidaJogada>> e : resultado.maos.entrySet()) {
                Partida partida = dbs.partidaDAO().getPartida(e.getKey());
                partidas.append(partidas.length() > 0 ? "\n" : "").append(getString(R.string.reparar_historico_partida, e.getKey(),
                        DateFormat.getDateFormat(requireContext()).format(new Date(partida.getDataPartida())), maos(e.getValue().size())));
            }
            dialogo.setMessage(getString(R.string.reparar_historico_confirmar, partidas) + semSolucao)
                    .setNeutralButton(R.string.apagar_tudo_exportar_antes,
                            (dialog, which) -> exportarLauncher.launch(BackupUtil.intentExportar(requireContext())))
                    .setNegativeButton(R.string.cancelar, null)
                    .setPositiveButton(R.string.reparar, (dialog, which) -> {
                        ReparoUtil.gravar(dbs, resultado);
                        Toast.makeText(requireContext(), getString(R.string.reparar_historico_feito, maos(resultado.total())),
                                Toast.LENGTH_LONG).show();
                    }).show();
        }

        private String maos(int quantidade) {
            return getResources().getQuantityString(R.plurals.qtde_maos, quantidade, quantidade);
        }

        /** Diz o que será apagado e oferece exportar o backup antes. */
        private void confirmarApagarTudo() {
            new android.app.AlertDialog.Builder(requireContext())
                    .setTitle(R.string.apagar_tudo)
                    .setMessage(R.string.apagar_tudo_confirmar)
                    .setNeutralButton(R.string.apagar_tudo_exportar_antes,
                            (dialog, which) -> exportarLauncher.launch(BackupUtil.intentExportar(requireContext())))
                    .setNegativeButton(R.string.cancelar, null)
                    .setPositiveButton(R.string.apagar, (dialog, which) -> {
                        BackupUtil.apagarTudo(requireContext());
                        JogadoresVisiveisUtil.limpar(requireContext());
                        Toast.makeText(requireContext(), R.string.dados_apagados, Toast.LENGTH_LONG).show();
                        //recomeça do zero: o app abre de novo e oferece o exemplo
                        BackupUtil.reiniciarApp(requireActivity());
                    }).show();


        }
    }
}