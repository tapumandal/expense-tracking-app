package com.expensetracking.messagereader;

import android.app.Activity;
import android.content.Intent;
import android.util.Log;

import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.Scope;
import com.google.android.gms.tasks.Task;
import com.google.api.services.sheets.v4.SheetsScopes;

public class GoogleAuthHelper {
    private static final String TAG = "GoogleAuthHelper";
    public static final int REQUEST_CODE_SIGN_IN = 1000;
    
    private GoogleSignInClient signInClient;
    private Activity activity;
    
    public interface AuthCallback {
        void onSignInSuccess(GoogleSignInAccount account);
        void onSignInFailed(String error);
    }
    
    public GoogleAuthHelper(Activity activity) {
        this.activity = activity;
        initializeSignInClient();
    }
    
    private void initializeSignInClient() {
        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestEmail()
                .requestScopes(new Scope(SheetsScopes.SPREADSHEETS))
                .build();
        
        signInClient = GoogleSignIn.getClient(activity, gso);
    }
    
    public void signIn(AuthCallback callback) {
        // Check if already signed in
        GoogleSignInAccount account = GoogleSignIn.getLastSignedInAccount(activity);
        if (account != null && account.getGrantedScopes().contains(new Scope(SheetsScopes.SPREADSHEETS))) {
            Log.d(TAG, "Already signed in with Drive access");
            callback.onSignInSuccess(account);
            return;
        }
        
        // Start sign-in process
        Intent signInIntent = signInClient.getSignInIntent();
        activity.startActivityForResult(signInIntent, REQUEST_CODE_SIGN_IN);
    }
    
    public void handleSignInResult(Intent data, AuthCallback callback) {
        Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(data);
        try {
            GoogleSignInAccount account = task.getResult();
            Log.d(TAG, "Sign-in successful: " + account.getEmail());
            callback.onSignInSuccess(account);
        } catch (Exception e) {
            Log.e(TAG, "Sign-in failed", e);
            callback.onSignInFailed("Sign-in failed: " + e.getMessage());
        }
    }
    
    public void signOut(Runnable callback) {
        signInClient.signOut().addOnCompleteListener(activity, task -> {
            Log.d(TAG, "Signed out successfully");
            if (callback != null) {
                callback.run();
            }
        });
    }
    
    public boolean isSignedIn() {
        GoogleSignInAccount account = GoogleSignIn.getLastSignedInAccount(activity);
        return account != null && account.getGrantedScopes().contains(new Scope(SheetsScopes.SPREADSHEETS));
    }
    
    public GoogleSignInAccount getCurrentAccount() {
        return GoogleSignIn.getLastSignedInAccount(activity);
    }
}
