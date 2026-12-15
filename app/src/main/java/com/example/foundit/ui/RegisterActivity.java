package com.example.foundit.ui;

import android.animation.ObjectAnimator;
import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.EditText;

import com.example.foundit.R;
import com.example.foundit.data.UserSession;
import com.example.foundit.ui.widget.AuthBackdrop;
import com.example.foundit.util.InsetsHelper;
import com.example.foundit.util.PhoneNumbers;

/** Create the demo account: name, email, optional phone and a password. */
public class RegisterActivity extends BaseActivity {

    private static final int MIN_PASSWORD = 6;

    private ObjectAnimator drift;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);
        AuthBackdrop.useLightBars(this);
        InsetsHelper.padForSystemBars(findViewById(R.id.scroll), true, true);
        drift = AuthBackdrop.startDrift(findViewById(R.id.authPhoto));
        AuthBackdrop.animateEntrance(findViewById(R.id.content), 80);

        EditText name = findViewById(R.id.fullName);
        EditText email = findViewById(R.id.email);
        EditText phone = findViewById(R.id.phone);
        EditText password = findViewById(R.id.password);
        EditText confirm = findViewById(R.id.confirmPassword);

        findViewById(R.id.registerButton).setOnClickListener(v -> {
            String n = name.getText().toString().trim();
            String e = email.getText().toString().trim();
            String ph = PhoneNumbers.clean(phone.getText().toString());
            String p = password.getText().toString();

            // Show every problem at once, and put the cursor in the first field to fix.
            EditText firstBad = null;
            if (n.isEmpty()) {
                name.setError(getString(R.string.error_name));
                firstBad = name;
            }
            if (!Patterns.EMAIL_ADDRESS.matcher(e).matches()) {
                email.setError(getString(e.isEmpty() ? R.string.error_email_empty : R.string.error_email));
                if (firstBad == null) firstBad = email;
            }
            if (!PhoneNumbers.isValidOrEmpty(ph)) {
                phone.setError(getString(R.string.error_phone));
                if (firstBad == null) firstBad = phone;
            }
            if (p.length() < MIN_PASSWORD) {
                password.setError(getResources().getQuantityString(R.plurals.error_password_short, MIN_PASSWORD, MIN_PASSWORD));
                if (firstBad == null) firstBad = password;
            } else if (!p.equals(confirm.getText().toString())) {
                confirm.setError(getString(R.string.error_password_match));
                if (firstBad == null) firstBad = confirm;
            }
            if (firstBad != null) {
                firstBad.requestFocus();
                return;
            }

            new UserSession(this).register(n, e, p, ph);
            startActivity(new Intent(this, MainActivity.class));
            finishAffinity();
        });

        findViewById(R.id.loginLink).setOnClickListener(v -> finish());
    }

    @Override
    protected void onDestroy() {
        if (drift != null) drift.cancel();
        super.onDestroy();
    }
}
