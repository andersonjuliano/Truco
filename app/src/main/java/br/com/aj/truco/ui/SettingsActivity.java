package br.com.aj.truco.ui;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import androidx.appcompat.app.ActionBar;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.ListPreference;
import androidx.preference.Preference;

import br.com.aj.truco.BaseActivity;
import br.com.aj.truco.R;
import br.com.aj.truco.util.BackupUtil;
import br.com.aj.truco.util.SharedPreferencesUtil;

public class SettingsActivity extends BaseActivity {

    private static final String KEY_EXPORTAR = "KEY_EXPORTAR";
    private static final String KEY_IMPORTAR = "KEY_IMPORTAR";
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
            aoTocar(KEY_APAGAR_TUDO, this::confirmarApagarTudo);
        }

        private void aoTocar(String chave, Runnable acao) {
            Preference preferencia = findPreference(chave);
            if (preferencia != null)
                preferencia.setOnPreferenceClickListener(p -> {
                    acao.run();
                    return true;
                });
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
                        Toast.makeText(requireContext(), R.string.dados_apagados, Toast.LENGTH_LONG).show();
                        //recomeça do zero: o app abre de novo e oferece o exemplo
                        BackupUtil.reiniciarApp(requireActivity());
                    }).show();


        }
    }
}