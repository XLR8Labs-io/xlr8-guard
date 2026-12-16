package io.xlr8labs.guard.ui.dialog;

import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.RadioGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import io.xlr8labs.guard.Common;
import io.xlr8labs.guard.R;
import io.xlr8labs.guard.ui.UIUtils;
import io.xlr8labs.guard.dns.DnsProvider;

/**
 * Chooses the DNS over HTTPS provider cleaned apps look up addresses with.
 */
public class DnsDialogFragment extends DialogFragment
{
    public static final String RESULT_SAVED = "dns_saved";

    private TextInputLayout detailLayout;
    private TextInputEditText detail;

    public static DnsDialogFragment newInstance()
    {
        return new DnsDialogFragment();
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState)
    {
        final SharedPreferences modPref = UIUtils.modPref(requireContext());
        final String stored = modPref.getString(Common.KEY_DNS_URL, "");
        final DnsProvider storedProvider = DnsProvider.of(stored);

        View view = getLayoutInflater().inflate(R.layout.dialog_dns, null);
        final RadioGroup providers = view.findViewById(R.id.dns_provider);
        detailLayout = view.findViewById(R.id.dns_detail_layout);
        detail = view.findViewById(R.id.dns_detail);

        // Also called when the selection is restored after rotation, before the dialog is resumed
        providers.setOnCheckedChangeListener((group, checkedId) ->
        {
            DnsProvider provider = provider(checkedId);
            showDetailFor(provider);
            if (isResumed())
                detail.setText(provider == storedProvider ? DnsProvider.detail(stored) : "");
        });

        if (savedInstanceState == null)
        {
            providers.check(button(storedProvider));
            detail.setText(DnsProvider.detail(stored));
        }

        final AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.settings_dns)
                .setView(view)
                .setNegativeButton(R.string.btn_cancel, null)
                .setPositiveButton(R.string.btn_save, null)
                .create();

        // Replaces the button's default handler, which would close the dialog even when the input is unusable
        dialog.setOnShowListener(shown -> dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener(v ->
        {
            DnsProvider provider = provider(providers.getCheckedRadioButtonId());
            String url = provider.url(detail.getText() == null ? "" : detail.getText().toString());

            if (url == null)
            {
                detailLayout.setError(getString(provider == DnsProvider.NEXTDNS ? R.string.dns_nextdns_invalid : R.string.dns_custom_invalid));
                return;
            }

            modPref.edit().putString(Common.KEY_DNS_URL, url).apply();
            getParentFragmentManager().setFragmentResult(RESULT_SAVED, Bundle.EMPTY);
            dialog.dismiss();
        }));

        return dialog;
    }

    /**
     * One line describing the stored choice, for the settings list.
     */
    static String summary(Context context, SharedPreferences modPref)
    {
        String url = modPref.getString(Common.KEY_DNS_URL, "");

        switch (DnsProvider.of(url))
        {
            case ADGUARD:
                return context.getString(R.string.dns_adguard);
            case NEXTDNS:
                return context.getString(R.string.dns_nextdns_summary, DnsProvider.detail(url));
            case CUSTOM:
                return Uri.parse(url).getHost();
            default:
                return context.getString(R.string.dns_off);
        }
    }

    private void showDetailFor(DnsProvider provider)
    {
        boolean needsDetail = provider == DnsProvider.NEXTDNS || provider == DnsProvider.CUSTOM;

        detailLayout.setVisibility(needsDetail ? View.VISIBLE : View.GONE);
        detailLayout.setHint(provider == DnsProvider.NEXTDNS ? R.string.dns_nextdns_hint : R.string.dns_custom_hint);
        detailLayout.setError(null);
    }

    private static int button(DnsProvider provider)
    {
        switch (provider)
        {
            case ADGUARD:
                return R.id.dns_adguard;
            case NEXTDNS:
                return R.id.dns_nextdns;
            case CUSTOM:
                return R.id.dns_custom;
            default:
                return R.id.dns_off;
        }
    }

    private static DnsProvider provider(int buttonId)
    {
        if (buttonId == R.id.dns_adguard)
            return DnsProvider.ADGUARD;
        if (buttonId == R.id.dns_nextdns)
            return DnsProvider.NEXTDNS;
        if (buttonId == R.id.dns_custom)
            return DnsProvider.CUSTOM;
        return DnsProvider.OFF;
    }
}
