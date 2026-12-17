package tw.edu.niu.hardwarehelper;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.CancellationSignal;
import android.util.AttributeSet;
import android.widget.Toast;

import androidx.core.content.ContextCompat;
import androidx.credentials.ClearCredentialStateRequest;
import androidx.credentials.exceptions.ClearCredentialException;
import androidx.credentials.Credential;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.GetCredentialCancellationException;
import androidx.credentials.exceptions.GetCredentialException;
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException;
import androidx.credentials.exceptions.NoCredentialException;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.transition.Transition;
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption;
import com.google.android.libraries.identity.googleid.GetGoogleIdOption;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;

public final class GoogleLoginButton extends MaterialButton {
    private CancellationSignal pending;
    private FirebaseAuth auth;
    private CustomTarget<Drawable> avatar;
    private final int loginPadding;
    private final FirebaseAuth.AuthStateListener listener = ignored -> renderStatus();

    public GoogleLoginButton(Context context, AttributeSet attrs) {
        super(context, attrs);
        loginPadding = getPaddingStart();
        setOnClickListener(view -> {
            FirebaseUser user = auth == null ? null : auth.getCurrentUser();
            if (user == null) {
                signIn();
                return;
            }
            String name = user.getDisplayName();
            String email = user.getEmail();
            String details = name == null ? "" : name;
            if (email != null && !email.equals(name)) {
                details = details.isEmpty() ? email : details + "\n" + email;
            }
            new MaterialAlertDialogBuilder(getContext())
                    .setTitle(R.string.account_title)
                    .setMessage(details)
                    .setNegativeButton(R.string.logout_cancel, null)
                    .setNeutralButton(R.string.switch_google_account, (dialog, which) -> signIn())
                    .setPositiveButton(R.string.logout, (dialog, which) -> signOut(user))
                    .show();
        });
    }

    private void signOut(FirebaseUser user) {
        FirebaseUser current = auth == null ? null : auth.getCurrentUser();
        if (current == null || !user.getUid().equals(current.getUid())) return;
        auth.signOut();
        renderStatus();
        Toast.makeText(getContext(), R.string.logout_done, Toast.LENGTH_SHORT).show();
        clearLoginPreferences(getContext().getApplicationContext());
    }

    // Credential provider cleanup must never block or change Firebase's session UI.
    private static void clearLoginPreferences(Context app) {
        CredentialManager.create(app).clearCredentialStateAsync(
                new ClearCredentialStateRequest(), null, ContextCompat.getMainExecutor(app),
                new CredentialManagerCallback<Void, ClearCredentialException>() {
                    @Override
                    public void onResult(Void result) {
                    }

                    @Override
                    public void onError(ClearCredentialException error) {
                        android.util.Log.w("GoogleLogin", "Could not clear credential preferences");
                    }
                });
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (!isInEditMode() && !FirebaseApp.getApps(getContext()).isEmpty()) {
            auth = FirebaseAuth.getInstance();
            auth.addAuthStateListener(listener);
        }
        renderStatus();
    }

    private void renderStatus() {
        clearAvatar();
        FirebaseUser user = auth == null ? null : auth.getCurrentUser();
        setEnabled(pending == null);
        if (pending != null || user == null) {
            setContentDescription(null);
            setPaddingRelative(loginPadding, 0, loginPadding, 0);
            setText(pending != null ? R.string.google_login_busy : R.string.google_login);
            return;
        }
        setContentDescription(getResources().getString(R.string.google_signed_in));
        setText(null);
        int inset = Math.round(4 * getResources().getDisplayMetrics().density);
        setPaddingRelative(inset, 0, inset, 0);
        setIconResource(R.drawable.ic_signed_in);
        Uri photo = user.getPhotoUrl();
        if (photo == null || !"https".equalsIgnoreCase(photo.getScheme())) return;
        int size = getIconSize();
        avatar = new CustomTarget<Drawable>(size, size) {
            @Override
            public void onResourceReady(Drawable image, Transition<? super Drawable> transition) {
                if (avatar == this) setIcon(image);
            }

            @Override
            public void onLoadCleared(Drawable placeholder) {
                if (avatar == this) setIconResource(R.drawable.ic_signed_in);
            }
        };
        Glide.with(getContext().getApplicationContext()).load(photo).circleCrop().into(avatar);
    }

    private void clearAvatar() {
        setIcon(null);
        if (avatar != null) {
            CustomTarget<Drawable> previous = avatar;
            avatar = null;
            Glide.with(getContext().getApplicationContext()).clear(previous);
        }
    }

    private void signIn() {
        if (pending != null) return;
        Context host = getContext();
        while (host instanceof ContextWrapper && !(host instanceof Activity)) {
            host = ((ContextWrapper) host).getBaseContext();
        }
        if (!(host instanceof Activity) || FirebaseApp.getApps(host).isEmpty()) {
            Toast.makeText(getContext(), R.string.google_login_setup, Toast.LENGTH_LONG).show();
            return;
        }

        CancellationSignal signal = new CancellationSignal();
        pending = signal;
        renderStatus();
        requestAccount((Activity) host, signal, false);
    }

    private void requestAccount(Activity host, CancellationSignal signal, boolean fallback) {
        String clientId = getResources().getString(R.string.google_login_client_id);
        GetCredentialRequest.Builder builder = new GetCredentialRequest.Builder();
        if (fallback) {
            builder.addCredentialOption(new GetGoogleIdOption.Builder()
                    .setServerClientId(clientId)
                    .setFilterByAuthorizedAccounts(false)
                    .setAutoSelectEnabled(false)
                    .build());
        } else {
            // The explicit Google button also supports adding an account to the device.
            builder.addCredentialOption(new GetSignInWithGoogleOption.Builder(clientId).build());
        }
        GetCredentialRequest request = builder.build();

        CredentialManager.create(host).getCredentialAsync(host, request, signal,
                ContextCompat.getMainExecutor(host),
                new CredentialManagerCallback<GetCredentialResponse, GetCredentialException>() {
                    @Override
                    public void onResult(GetCredentialResponse result) {
                        if (signal != pending) return;
                        authenticate(result.getCredential(), signal);
                    }

                    @Override
                    public void onError(GetCredentialException error) {
                        if (signal != pending) return;
                        if (!fallback && error instanceof NoCredentialException) {
                            requestAccount(host, signal, true);
                            return;
                        }
                        int message = R.string.google_login_failed;
                        if (error instanceof GetCredentialCancellationException) {
                            message = R.string.google_login_cancel;
                        } else if (error instanceof NoCredentialException) {
                            message = R.string.google_login_account;
                        } else if (error instanceof GetCredentialProviderConfigurationException) {
                            message = R.string.google_login_provider;
                        }
                        finishLogin(signal, message);
                    }
                });
    }

    private void authenticate(Credential credential, CancellationSignal signal) {
        if (!GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL.equals(credential.getType())) {
            finishLogin(signal, R.string.google_login_failed);
            return;
        }
        String token;
        try {
            // The Kotlin parser does not declare its checked exception to Java.
            token = GoogleIdTokenCredential.createFrom(credential.getData()).getIdToken();
        } catch (Exception error) {
            finishLogin(signal, R.string.google_login_failed);
            return;
        }
        FirebaseAuth.getInstance()
                .signInWithCredential(GoogleAuthProvider.getCredential(token, null))
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        finishLogin(signal, R.string.google_login_ok);
                        return;
                    }
                    Exception error = task.getException();
                    if (error instanceof FirebaseAuthException) {
                        android.util.Log.w("GoogleLogin", ((FirebaseAuthException) error).getErrorCode());
                    }
                    finishLogin(signal, error instanceof FirebaseNetworkException
                            ? R.string.google_login_network : R.string.google_login_failed);
                });
    }

    private void finishLogin(CancellationSignal signal, int message) {
        if (signal != pending) return;
        pending = null;
        renderStatus();
        Toast.makeText(getContext(), message, Toast.LENGTH_LONG).show();
    }

    @Override
    protected void onDetachedFromWindow() {
        clearAvatar();
        if (auth != null) auth.removeAuthStateListener(listener);
        auth = null;
        CancellationSignal signal = pending;
        pending = null;
        if (signal != null) signal.cancel();
        super.onDetachedFromWindow();
    }
}
