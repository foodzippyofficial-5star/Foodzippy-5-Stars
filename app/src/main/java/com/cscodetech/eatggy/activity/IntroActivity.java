package com.cscodetech.eatggy.activity;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentPagerAdapter;

import com.cscodetech.eatggy.R;
import com.cscodetech.eatggy.databinding.ActivityIntroBinding;
import com.cscodetech.eatggy.fragment.Info1Fragment;
import com.cscodetech.eatggy.fragment.Info2Fragment;
import com.cscodetech.eatggy.fragment.Info3Fragment;
import com.cscodetech.eatggy.model.User;
import com.cscodetech.eatggy.utiles.AutoScrollViewPager;
import com.cscodetech.eatggy.utiles.SessionManager;
import com.cscodetech.eatggy.utiles.Utility;
import com.tbuonomo.viewpagerdotsindicator.DotsIndicator;

public class IntroActivity extends AppCompatActivity {

    private ActivityIntroBinding binding;
    private SessionManager sessionManager;

    @RequiresApi(api = Build.VERSION_CODES.M)
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityIntroBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        sessionManager = new SessionManager(IntroActivity.this);

        if (sessionManager.getBooleanData(SessionManager.login) || sessionManager.getBooleanData(SessionManager.intro)) {
            startActivity(new Intent(IntroActivity.this, HomeActivity.class));
            finish();
        } else {
            requestPermissions(new String[]{Manifest.permission.CALL_PHONE, Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION}, 101);
            final LocationManager manager = (LocationManager) this.getSystemService(Context.LOCATION_SERVICE);
            if (!manager.isProviderEnabled(LocationManager.GPS_PROVIDER) && Utility.hasGPSDevice(IntroActivity.this)) {
                Toast.makeText(IntroActivity.this, "Gps not enabled", Toast.LENGTH_SHORT).show();
                Utility.enableLoc(IntroActivity.this);
            }
        }

        // Next button click - navigate to location/login
        binding.btnLocation.setOnClickListener(v -> handleLocationClick());
    }

    @RequiresApi(api = Build.VERSION_CODES.M)
    private void handleLocationClick() {
        requestPermissions(new String[]{Manifest.permission.CALL_PHONE, Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION}, 101);
        final LocationManager manager = (LocationManager) this.getSystemService(Context.LOCATION_SERVICE);
        if (!manager.isProviderEnabled(LocationManager.GPS_PROVIDER) && Utility.hasGPSDevice(this)) {
            Utility.enableLoc(IntroActivity.this);
        } else {
            User user = new User();
            user.setId("0");
            sessionManager.setUserDetails("", user);
            startActivity(new Intent(IntroActivity.this, MapActivity.class));
            finish();
        }
    }
}
