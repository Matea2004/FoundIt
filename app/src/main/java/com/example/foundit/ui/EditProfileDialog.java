package com.example.foundit.ui;

import android.annotation.SuppressLint;
import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;

import com.example.foundit.R;
import com.example.foundit.data.ItemDbHelper;
import com.example.foundit.data.UserSession;
import com.example.foundit.util.Background;
import com.example.foundit.util.PhoneNumbers;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * Edit the account's name and phone. A DialogFragment, so typed text survives rotation.
 * Tells the profile screen to refresh through a fragment result.
 */
public class EditProfileDialog extends DialogFragment {

    public static final String TAG = "edit_profile";
    public static final String RESULT_SAVED = "profile_saved";

    private EditText nameInput;
    private EditText phoneInput;

    @NonNull
    @Override
    @SuppressLint("InflateParams") // a dialog's content view has no parent until the dialog adds it
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        View form = getLayoutInflater().inflate(R.layout.dialog_edit_profile, null, false);
        nameInput = form.findViewById(R.id.editName);
        phoneInput = form.findViewById(R.id.editPhone);
        if (savedInstanceState == null) {
            UserSession session = new UserSession(requireContext());
            nameInput.setText(session.getName());
            phoneInput.setText(session.getPhone());
        }
        return new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.edit_profile_title)
                .setView(form)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, null)   // set in onStart, so a bad value keeps the dialog open
                .create();
    }

    @Override
    public void onStart() {
        super.onStart();
        AlertDialog dialog = (AlertDialog) getDialog();
        if (dialog != null) {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> save());
        }
    }

    private void save() {
        String name = nameInput.getText().toString().trim();
        String phone = PhoneNumbers.clean(phoneInput.getText().toString());
        if (name.isEmpty()) {
            nameInput.setError(getString(R.string.error_name));
            nameInput.requestFocus();
            return;
        }
        if (!PhoneNumbers.isValidOrEmpty(phone)) {
            phoneInput.setError(getString(R.string.error_phone));
            phoneInput.requestFocus();
            return;
        }
        UserSession session = new UserSession(requireContext());
        session.updateProfile(name, phone);
        // The name on the user's own reports follows the profile. The profile's reload is queued
        // on the same background thread after this update, so it sees the new name.
        final String email = session.getEmail();
        final Context app = requireContext().getApplicationContext();
        Background.run(() -> ItemDbHelper.getInstance(app).updateReporterName(email, name));
        getParentFragmentManager().setFragmentResult(RESULT_SAVED, Bundle.EMPTY);
        dismiss();
    }
}
