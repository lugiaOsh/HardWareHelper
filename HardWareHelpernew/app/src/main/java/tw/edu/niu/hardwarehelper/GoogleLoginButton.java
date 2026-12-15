package tw.edu.niu.hardwarehelper;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.os.CancellationSignal;
import android.util.AttributeSet;
import android.widget.Toast;

import androidx.core.content.ContextCompat;
import androidx.credentials.Credential;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.GetCredentialCancellationException;
import androidx.credentials.exceptions.GetCredentialException;
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException;
import androidx.credentials.exceptions.NoCredentialException;

import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.GoogleAuthProvider;

public final class GoogleLoginButton extends MaterialButton {
    private CancellationSignal pending;

    public GoogleLoginButton(Context context, AttributeSet attrs) {
        super(context, attrs);
        setOnClickListener(view -> signIn());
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

        GetSignInWithGoogleOption option = new GetSignInWithGoogleOption.Builder(
                getResources().getString(R.string.google_login_client_id)).build();
        GetCredentialRequest request = new GetCredentialRequest.Builder()
                .addCredentialOption(option).build();
        CancellationSignal signal = new CancellationSignal();
        pending = signal;
        setEnabled(false);
        setText(R.string.google_login_busy);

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
                .addOnCompleteListener(task -> finishLogin(signal, task.isSuccessful()
                        ? R.string.google_login_ok : R.string.google_login_failed));
    }

    private void finishLogin(CancellationSignal signal, int message) {
        if (signal != pending) return;
        pending = null;
        setEnabled(true);
        setText(R.string.google_login);
        Toast.makeText(getContext(), message, Toast.LENGTH_LONG).show();
    }

    @Override
    protected void onDetachedFromWindow() {
        CancellationSignal signal = pending;
        pending = null;
        if (signal != null) {
            signal.cancel();
            setEnabled(true);
            setText(R.string.google_login);
        }
        super.onDetachedFromWindow();
    }
}
