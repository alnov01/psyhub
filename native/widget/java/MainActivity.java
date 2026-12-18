package id.noviasari.hub;

import android.content.SharedPreferences;
import android.os.Bundle;

import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
    private SharedPreferences.OnSharedPreferenceChangeListener widgetListener;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SharedPreferences p = getSharedPreferences("CapacitorStorage", MODE_PRIVATE);
        widgetListener = (sp, key) -> {
            if ("widget".equals(key)) {
                NoviaWidget.refresh(getApplicationContext());
                NoviaCalWidget.refresh(getApplicationContext());
            }
        };
        p.registerOnSharedPreferenceChangeListener(widgetListener);
    }
}
