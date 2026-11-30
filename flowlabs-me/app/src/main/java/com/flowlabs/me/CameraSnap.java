package com.flowlabs.me;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ImageFormat;
import android.graphics.Matrix;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCaptureSession;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraDevice;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.CaptureRequest;
import android.hardware.camera2.TotalCaptureResult;
import android.hardware.camera2.params.StreamConfigurationMap;
import android.media.Image;
import android.media.ImageReader;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.util.Size;
import android.view.Surface;

import java.nio.ByteBuffer;
import java.util.Arrays;

/** Tira uma foto em silêncio (sem abrir o app de câmera) para o robô "enxergar". */
public class CameraSnap {

    public interface Callback {
        void onPhoto(Bitmap bmp);
    }

    public static void take(final Context ctx, final boolean front, final Callback cb) {
        final Handler main = new Handler(Looper.getMainLooper());
        final HandlerThread thread = new HandlerThread("cam");
        thread.start();
        final Handler bg = new Handler(thread.getLooper());
        final CameraManager cm = (CameraManager) ctx.getSystemService(Context.CAMERA_SERVICE);
        final boolean[] done = {false};
        final boolean[] armed = {false};

        final Runnable fail = new Runnable() {
            @Override
            public void run() {
                if (done[0]) return;
                done[0] = true;
                thread.quitSafely();
                main.post(new Runnable() { @Override public void run() { cb.onPhoto(null); } });
            }
        };
        bg.postDelayed(fail, 9000);

        try {
            String chosen = null;
            int sensor = 0;
            for (String id : cm.getCameraIdList()) {
                CameraCharacteristics ch = cm.getCameraCharacteristics(id);
                Integer facing = ch.get(CameraCharacteristics.LENS_FACING);
                boolean isFront = facing != null && facing == CameraCharacteristics.LENS_FACING_FRONT;
                if (isFront == front) {
                    chosen = id;
                    Integer o = ch.get(CameraCharacteristics.SENSOR_ORIENTATION);
                    sensor = o == null ? 0 : o;
                    break;
                }
            }
            if (chosen == null) { bg.post(fail); return; }
            CameraCharacteristics ch = cm.getCameraCharacteristics(chosen);
            StreamConfigurationMap map = ch.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
            Size best = new Size(1280, 960);
            if (map != null) {
                Size[] sizes = map.getOutputSizes(ImageFormat.JPEG);
                int bestDiff = Integer.MAX_VALUE;
                for (Size s : sizes) {
                    int d = Math.abs(s.getWidth() - 1280);
                    if (d < bestDiff) { bestDiff = d; best = s; }
                }
            }
            final ImageReader reader = ImageReader.newInstance(best.getWidth(), best.getHeight(), ImageFormat.JPEG, 2);
            final int rotation = sensor;
            reader.setOnImageAvailableListener(new ImageReader.OnImageAvailableListener() {
                @Override
                public void onImageAvailable(ImageReader r) {
                    Image img = r.acquireLatestImage();
                    if (img == null) return;
                    if (done[0] || !armed[0]) { img.close(); return; }
                    ByteBuffer buf = img.getPlanes()[0].getBuffer();
                    byte[] bytes = new byte[buf.remaining()];
                    buf.get(bytes);
                    img.close();
                    Bitmap bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                    if (bmp != null && rotation != 0) {
                        Matrix m = new Matrix();
                        m.postRotate(rotation);
                        bmp = Bitmap.createBitmap(bmp, 0, 0, bmp.getWidth(), bmp.getHeight(), m, true);
                    }
                    done[0] = true;
                    final Bitmap out = bmp;
                    main.post(new Runnable() { @Override public void run() { cb.onPhoto(out); } });
                }
            }, bg);

            cm.openCamera(chosen, new CameraDevice.StateCallback() {
                @Override
                public void onOpened(final CameraDevice dev) {
                    try {
                        final Surface surface = reader.getSurface();
                        dev.createCaptureSession(Arrays.asList(surface), new CameraCaptureSession.StateCallback() {
                            @Override
                            public void onConfigured(final CameraCaptureSession session) {
                                try {
                                    // alguns quadros de preview para a exposição se ajustar
                                    final CaptureRequest.Builder warm = dev.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
                                    warm.addTarget(surface);
                                    final CaptureRequest.Builder shot = dev.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE);
                                    shot.addTarget(surface);
                                    shot.set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON);
                                    session.setRepeatingRequest(warm.build(), null, bg);
                                    bg.postDelayed(new Runnable() {
                                        @Override
                                        public void run() {
                                            try {
                                                session.stopRepeating();
                                                armed[0] = true;
                                                session.capture(shot.build(), new CameraCaptureSession.CaptureCallback() {
                                                    @Override
                                                    public void onCaptureCompleted(CameraCaptureSession s, CaptureRequest rq, TotalCaptureResult res) {
                                                        bg.postDelayed(new Runnable() {
                                                            @Override
                                                            public void run() {
                                                                dev.close();
                                                                reader.close();
                                                                thread.quitSafely();
                                                            }
                                                        }, 600);
                                                    }
                                                }, bg);
                                            } catch (Exception e) {
                                                dev.close();
                                                bg.post(fail);
                                            }
                                        }
                                    }, 700);
                                } catch (CameraAccessException e) {
                                    dev.close();
                                    bg.post(fail);
                                }
                            }

                            @Override
                            public void onConfigureFailed(CameraCaptureSession session) {
                                dev.close();
                                bg.post(fail);
                            }
                        }, bg);
                    } catch (Exception e) {
                        dev.close();
                        bg.post(fail);
                    }
                }

                @Override
                public void onDisconnected(CameraDevice dev) {
                    dev.close();
                    bg.post(fail);
                }

                @Override
                public void onError(CameraDevice dev, int error) {
                    dev.close();
                    bg.post(fail);
                }
            }, bg);
        } catch (SecurityException e) {
            bg.post(fail);
        } catch (Exception e) {
            bg.post(fail);
        }
    }
}
