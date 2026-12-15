package com.example.foundit.util;

import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.view.View;

import androidx.annotation.StringRes;

import com.google.android.material.snackbar.Snackbar;

/**
 * Contact between the person who lost an item and the person who found it.
 * There is no server, so contact goes through the phone's own apps: dialer, messages and email.
 * None of these need a permission: the user confirms the call or message in that app.
 */
public final class ContactActions {

    private ContactActions() {
    }

    /** Opens the dialer with the number filled in (ACTION_DIAL, so no CALL_PHONE permission). */
    public static Intent dial(String phone) {
        return new Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", phone, null));
    }

    /** Opens a new text message to the number with the text filled in. */
    public static Intent sms(String phone, String body) {
        Intent intent = new Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", phone, null));
        intent.putExtra("sms_body", body);
        return intent;
    }

    /** Opens a new email with the subject and text filled in. */
    public static Intent email(String address, String subject, String body) {
        Intent intent = new Intent(Intent.ACTION_SENDTO, Uri.fromParts("mailto", address, null));
        intent.putExtra(Intent.EXTRA_EMAIL, new String[]{address});
        intent.putExtra(Intent.EXTRA_SUBJECT, subject);
        intent.putExtra(Intent.EXTRA_TEXT, body);
        return intent;
    }

    /**
     * Starts the intent. When no app on the device can handle it, copies {@code value}
     * (the number or address) to the clipboard and says so in a Snackbar.
     */
    public static void launch(View anchor, Intent intent, String value, @StringRes int copiedMessage) {
        Context context = anchor.getContext();
        try {
            context.startActivity(intent);
        } catch (ActivityNotFoundException e) {
            ClipboardManager clipboard = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
            if (clipboard != null) {
                clipboard.setPrimaryClip(ClipData.newPlainText(value, value));
            }
            Snackbar.make(anchor, context.getString(copiedMessage, value), Snackbar.LENGTH_LONG).show();
        }
    }
}
