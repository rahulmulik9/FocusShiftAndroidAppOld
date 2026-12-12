package com.rahul.focusshift;

import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
//camera permission
import android.Manifest;
import android.content.pm.PackageManager;
import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
//storage permission
import android.os.Build;
import java.util.ArrayList;
import java.util.List;

import android.content.Context;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;

public class MainActivity extends AppCompatActivity {
    private TextView infoText;
    private static final int PERMISSION_REQUEST_ID = 100;  //can be any number

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        infoText = findViewById(R.id.infoText);
        Button checkButton = findViewById(R.id.checkButton);

        checkButton.setOnClickListener(v -> checkPermission());
    }

    // Returns the permissions this phone needs: camera always, storage only on Android 9 and below.
    private String[] getNeededPermissions() {
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
            return new String[]{
                    Manifest.permission.CAMERA,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE};
        } else {
            return new String[]{Manifest.permission.CAMERA};
        }
    }

    // Collects the permissions we don't have yet and asks Android for them in one request.
    private void checkPermission() {
        List<String> missing = new ArrayList<>();
        for (String p : getNeededPermissions()) {
            if (ContextCompat.checkSelfPermission(this, p)
                    != PackageManager.PERMISSION_GRANTED) {
                missing.add(p);
            }
        }
        if (missing.isEmpty()) {
            showCameraInfo();
        } else {
            ActivityCompat.requestPermissions(
                    this, missing.toArray(new String[0]), PERMISSION_REQUEST_ID);
        }
    }

    // Android calls this after the user answers the permission popup; shows granted or denied for each.
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_ID) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < permissions.length; i++) {
                sb.append(permissions[i])
                        .append(": ")
                        .append(grantResults[i] == PackageManager.PERMISSION_GRANTED
                                ? "granted" : "denied")
                        .append("\n");
            }
            infoText.setText(sb.toString());
        }
    }

    // Lists the IDs of all back-facing cameras and shows them on screen.
    private void showCameraInfo() {
        // CameraManager is the system service that knows about every camera on the phone
        CameraManager manager = (CameraManager) getSystemService(Context.CAMERA_SERVICE);
        StringBuilder sb = new StringBuilder();
        try {
            for (String id : manager.getCameraIdList()) {
                // Reads the fixed description of this camera without opening it
                CameraCharacteristics c = manager.getCameraCharacteristics(id);
                Integer facing = c.get(CameraCharacteristics.LENS_FACING);
                // Skip front cameras, we only want back ones
                if (facing != null && facing == CameraCharacteristics.LENS_FACING_BACK) {
                    sb.append("Back camera ID: ").append(id).append("\n");
                }
            }
        } catch (CameraAccessException e) {
            // Camera calls can fail, so we show the error instead of crashing
            sb.append("Error: ").append(e.getMessage());
        }
        infoText.setText(sb.length() == 0 ? "No back camera found." : sb.toString());
    }
}