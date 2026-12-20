package app.urielos;

import android.content.Context;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Lampe torche (aucune permission nécessaire). */
final class Torch {
    static boolean on;
    static final List<Runnable> listeners = new CopyOnWriteArrayList<>();
    private static CameraManager cm;
    private static String id;

    private Torch() {}

    static void init(Context c) {
        if (cm != null) return;
        try {
            cm = (CameraManager) c.getApplicationContext().getSystemService(Context.CAMERA_SERVICE);
            for (String i : cm.getCameraIdList()) {
                CameraCharacteristics ch = cm.getCameraCharacteristics(i);
                Boolean flash = ch.get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
                Integer facing = ch.get(CameraCharacteristics.LENS_FACING);
                if (flash != null && flash && facing != null
                        && facing == CameraCharacteristics.LENS_FACING_BACK) {
                    id = i;
                    break;
                }
            }
            cm.registerTorchCallback(new CameraManager.TorchCallback() {
                @Override public void onTorchModeChanged(String cameraId, boolean enabled) {
                    if (cameraId.equals(id)) {
                        on = enabled;
                        for (Runnable r : listeners) r.run();
                    }
                }
            }, null);
        } catch (Exception ignored) {
        }
    }

    static void toggle(Context c) {
        init(c);
        if (id == null) { Ui.toast(c, "Pas de flash sur ce téléphone"); return; }
        try { cm.setTorchMode(id, !on); } catch (Exception ignored) { }
    }
}
