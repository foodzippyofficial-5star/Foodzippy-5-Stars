package com.cscodetech.eatggy.activity;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.cscodetech.eatggy.databinding.ActivityPlusBenefitsBinding;

public class PlusBenefitsActivity extends AppCompatActivity {

    private ActivityPlusBenefitsBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPlusBenefitsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.imgBack.setOnClickListener(v -> finish());
    }
}
