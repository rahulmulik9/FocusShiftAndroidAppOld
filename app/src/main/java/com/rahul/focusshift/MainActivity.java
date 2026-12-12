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

//preview suface
import android.graphics.SurfaceTexture;
import android.view.TextureView;

public class MainActivity extends AppCompatActivity {
    private TextView infoText;
    private static final int PERMISSION_REQUEST_ID = 100;  //can be any number
    private TextureView previewView;
    private String cameraId;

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

        previewView = findViewById(R.id.previewView);
        setupPreviewListener();
        cameraId = findBackCameraId();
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

    // Shows the ID and capabilities of every back-facing camera on screen.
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
                if (facing == null || facing != CameraCharacteristics.LENS_FACING_BACK) {
                    continue;
                }

                // Closest focus in diopters; 0 means the lens cannot move
                Float minFocus = c.get(CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE);
                Integer level = c.get(CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL);
                boolean manualSensor = contains(
                        c.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES),
                        CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR);
                // We must be allowed to switch autofocus off to set the focus ourselves
                boolean afOff = contains(
                        c.get(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES),
                        CameraCharacteristics.CONTROL_AF_MODE_OFF);

                sb.append("Back camera ID: ").append(id).append("\n");
                sb.append("Min focus distance (diopters): ").append(minFocus).append("\n");
                sb.append("Hardware level: ").append(levelName(level)).append("\n");
                sb.append("MANUAL_SENSOR: ").append(manualSensor).append("\n");
                sb.append("AF mode OFF available: ").append(afOff).append("\n\n");
            }
        } catch (CameraAccessException e) {
            // Camera calls can fail, so we show the error instead of crashing
            sb.append("Error: ").append(e.getMessage());
        }
        infoText.setText(sb.length() == 0 ? "No back camera found." : sb.toString());
    }

    // Returns the ID of the first back-facing camera, or null if there is none.
    private String findBackCameraId() {
        CameraManager manager = (CameraManager) getSystemService(Context.CAMERA_SERVICE);
        try {
            for (String id : manager.getCameraIdList()) {
                CameraCharacteristics c = manager.getCameraCharacteristics(id);
                Integer facing = c.get(CameraCharacteristics.LENS_FACING);
                // The first back camera is treated as the main camera
                if (facing != null && facing == CameraCharacteristics.LENS_FACING_BACK) {
                    return id;
                }
            }
        } catch (CameraAccessException e) {
            // If the camera service fails, we fall through and return null below
        }
        return null;
    }

    // Returns true if the number array contains the given value.
    private boolean contains(int[] array, int value) {
        // Some cameras return null when a list is not available
        if (array == null) return false;
        for (int item : array) {
            if (item == value) return true;
        }
        return false;
    }

    // Converts the hardware level number into a readable name.
    private String levelName(Integer level) {
        if (level == null) return "unknown";
        switch (level) {
            case CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_LEGACY: return "LEGACY";
            case CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_LIMITED: return "LIMITED";
            case CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_FULL: return "FULL";
            case CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_3: return "LEVEL_3";
            default: return "other (" + level + ")";
        }
    }

    // Registers a listener that Android calls when the preview surface changes state.
    private void setupPreviewListener() {
        // Create the listener object first, with the four methods Android may call
        TextureView.SurfaceTextureListener myListener = new TextureView.SurfaceTextureListener() {

            // Called when the surface is ready; from now on the camera can send pictures here.
            @Override
            public void onSurfaceTextureAvailable(@NonNull SurfaceTexture surface,
                                                  int width, int height) {
                infoText.setText("Preview surface ready: " + width + " x " + height + "\nCamera ID: " + cameraId);
            }

            // Called when the preview area changes size (for example, on rotation).
            @Override
            public void onSurfaceTextureSizeChanged(@NonNull SurfaceTexture surface,
                                                    int width, int height) {
            }

            // Called when the surface is about to be destroyed; true lets Android release it.
            @Override
            public boolean onSurfaceTextureDestroyed(@NonNull SurfaceTexture surface) {
                return true;
            }

            // Called every time a new picture frame arrives; we don't need it.
            @Override
            public void onSurfaceTextureUpdated(@NonNull SurfaceTexture surface) {
            }
        };

        // Then hand the finished object to the preview view
        previewView.setSurfaceTextureListener(myListener);
    }
}