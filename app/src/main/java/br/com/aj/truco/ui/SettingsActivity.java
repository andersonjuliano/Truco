package br.com.aj.truco.ui;

import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.ActionBar;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.ListPreference;

import br.com.aj.truco.BaseActivity;
import br.com.aj.truco.R;
import br.com.aj.truco.util.SharedPreferencesUtil;

public class SettingsActivity extends BaseActivity {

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


        }
    }
}