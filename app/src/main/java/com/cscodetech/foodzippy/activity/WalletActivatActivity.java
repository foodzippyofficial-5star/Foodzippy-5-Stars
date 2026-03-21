package com.cscodetech.foodzippy.activity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.cscodetech.foodzippy.databinding.ActivityWalletActivatBinding;
import com.cscodetech.foodzippy.utiles.SessionManager;

public class WalletActivatActivity extends BaseActivity {

    private ActivityWalletActivatBinding binding;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityWalletActivatBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        sessionManager = new SessionManager(this);

        // Set wallet name
        binding.txtWalletname.setText(sessionManager.getStringData(SessionManager.walletname));

        // Click listeners
        binding.btnConfirm.setOnClickListener(v ->
                startActivity(new Intent(this, ActivateMunnyActivity.class))
        );

        binding.imgBack.setOnClickListener(v -> finish());
    }
}
