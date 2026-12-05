package com.example.quizmate;

import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

/**
 * Shared edge-to-edge window inset and status bar icon contrast helpers.
 */
final class UiHelper {

    private UiHelper() {
    }

    static void setupEdgeToEdge(AppCompatActivity activity, int rootViewId, boolean padTop, boolean darkHeader) {
        EdgeToEdge.enable(activity);
        View root = activity.findViewById(rootViewId);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, padTop ? systemBars.top : 0, systemBars.right, systemBars.bottom);
            return insets;
        });

        applyStatusBarContrast(activity, darkHeader);
    }

    static void setupEdgeToEdgeWithHeader(AppCompatActivity activity, int rootViewId, int headerViewId) {
        EdgeToEdge.enable(activity);
        View root = activity.findViewById(rootViewId);
        View header = activity.findViewById(headerViewId);
        final int initialHeaderTop = header.getPaddingTop();

        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, 0, systemBars.right, systemBars.bottom);
            header.setPadding(
                    header.getPaddingLeft(),
                    initialHeaderTop + systemBars.top,
                    header.getPaddingRight(),
                    header.getPaddingBottom()
            );
            return insets;
        });

        applyStatusBarContrast(activity, true);
    }

    private static void applyStatusBarContrast(AppCompatActivity activity, boolean darkHeader) {
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(activity.getWindow(), activity.getWindow().getDecorView());
        if (controller != null) {
            controller.setAppearanceLightStatusBars(!darkHeader);
        }
    }
}
