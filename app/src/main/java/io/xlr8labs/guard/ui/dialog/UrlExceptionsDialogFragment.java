package io.xlr8labs.guard.ui.dialog;

import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.DialogFragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import io.xlr8labs.guard.Common;
import io.xlr8labs.guard.R;
import io.xlr8labs.guard.blocker.AdUrlMatcher;

/**
 * Edits the sites URL filtering never blocks. Saved as normalized hosts in the module settings, where the hooks
 * read them.
 */
public class UrlExceptionsDialogFragment extends DialogFragment
{
    public static final String RESULT_SAVED = "url_exceptions_saved";

    public static UrlExceptionsDialogFragment newInstance()
    {
        return new UrlExceptionsDialogFragment();
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState)
    {
        final SharedPreferences modPref = modPref(requireContext());
        View view = getLayoutInflater().inflate(R.layout.dialog_url_exceptions, null);
        final TextInputEditText input = view.findViewById(R.id.url_exceptions);

        if (savedInstanceState == null)
        {
            List<String> current = new ArrayList<>(read(modPref));
            Collections.sort(current);
            input.setText(TextUtils.join("\n", current));
        }

        return new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.settings_url_exceptions)
                .setView(view)
                .setNegativeButton(R.string.btn_cancel, null)
                .setPositiveButton(R.string.btn_save, (dialog, which) ->
                {
                    modPref.edit().putStringSet(Common.KEY_URL_EXCEPTIONS, parse(input.getText())).apply();
                    getParentFragmentManager().setFragmentResult(RESULT_SAVED, Bundle.EMPTY);
                })
                .create();
    }

    static Set<String> read(SharedPreferences modPref)
    {
        return modPref.getStringSet(Common.KEY_URL_EXCEPTIONS, Collections.<String>emptySet());
    }

    static SharedPreferences modPref(Context context)
    {
        Context deviceContext = ContextCompat.createDeviceProtectedStorageContext(context);
        if (deviceContext == null) deviceContext = context;

        return deviceContext.getSharedPreferences(Common.MOD_PREFS, Common.getPrefMode());
    }

    private static Set<String> parse(@Nullable Editable text)
    {
        Set<String> hosts = new TreeSet<>();
        if (text == null)
            return hosts;

        for (String line : text.toString().split("[\\s,]+"))
        {
            String host = AdUrlMatcher.normalizeHost(line);
            if (!host.isEmpty())
                hosts.add(host);
        }

        return hosts;
    }
}
