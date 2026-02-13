package com.example.faceapp;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.graphics.drawable.BitmapDrawable;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.face.*;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import java.io.IOException;
import java.util.List;

public class MainActivity extends AppCompatActivity
        implements OnSuccessListener<Text>, OnFailureListener {

    public static int REQUEST_CAMERA = 111;
    public static int REQUEST_GALLERY = 222;
    private static final int PERMISSION_CAMERA_CODE = 100;

    private ImageView mImageView;
    private TextView txtResults;
    private Bitmap mSelectedImage;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top,
                    systemBars.right, systemBars.bottom);
            return insets;
        });

        txtResults = findViewById(R.id.txtresults);
        mImageView = findViewById(R.id.image_view);

        pedirPermisoCamaraSiHaceFalta();
    }

    // ================= PERMISOS =================
    private void pedirPermisoCamaraSiHaceFalta() {
        if (ContextCompat.checkSelfPermission(this,
                Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {

            ActivityCompat.requestPermissions(
                    this,
                    new String[]{Manifest.permission.CAMERA},
                    PERMISSION_CAMERA_CODE);
        }
    }

    // ================= GALERIA =================
    public void abrirGaleria(View view) {
        Intent i = new Intent(Intent.ACTION_PICK,
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        startActivityForResult(i, REQUEST_GALLERY);
    }

    // ================= CAMARA =================
    public void abrirCamara(View view) {
        Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        startActivityForResult(intent, REQUEST_CAMERA);
    }

    // ================= RESULTADO IMAGEN =================
    @Override
    protected void onActivityResult(int requestCode, int resultCode,
                                    @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode == RESULT_OK && data != null) {
            try {
                if (requestCode == REQUEST_CAMERA) {
                    mSelectedImage =
                            (Bitmap) data.getExtras().get("data");
                } else {
                    mSelectedImage =
                            MediaStore.Images.Media.getBitmap(
                                    getContentResolver(),
                                    data.getData());
                }

                mImageView.setImageBitmap(mSelectedImage);
                txtResults.setText("Imagen cargada");

            } catch (IOException e) {
                txtResults.setText("Error cargando imagen");
            }
        }
    }

    // ================= OCR =================
    public void OCRx(View v) {

        InputImage image =
                InputImage.fromBitmap(mSelectedImage, 0);

        com.google.mlkit.vision.text.TextRecognizer recognizer =
                TextRecognition.getClient(
                        TextRecognizerOptions.DEFAULT_OPTIONS);

        recognizer.process(image)
                .addOnSuccessListener(this)
                .addOnFailureListener(this);
    }

    @Override
    public void onSuccess(Text text) {
        txtResults.setText(text.getText());
    }

    @Override
    public void onFailure(@NonNull Exception e) {
        txtResults.setText("Error al procesar imagen");
    }

    // ================= DETECCION DE ROSTROS =================
    public void Rostrosx(View v) {

        if (mSelectedImage == null) return;

        InputImage image =
                InputImage.fromBitmap(mSelectedImage, 0);

        FaceDetectorOptions options =
                new FaceDetectorOptions.Builder()
                        .setPerformanceMode(
                                FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
                        .setContourMode(
                                FaceDetectorOptions.CONTOUR_MODE_ALL)
                        .build();

        FaceDetector detector =
                FaceDetection.getClient(options);

        detector.process(image)
                .addOnSuccessListener(faces -> {

                    if (faces.size() == 0) {
                        txtResults.setText("No hay rostros");
                        return;
                    }

                    txtResults.setText("Hay "
                            + faces.size() + " rostro(s)");

                    pintarRostros(faces);
                })
                .addOnFailureListener(this);
    }

    // ================= DIBUJAR RECTANGULO =================
    private void pintarRostros(List<Face> faces) {

        BitmapDrawable drawable =
                (BitmapDrawable) mImageView.getDrawable();

        Bitmap bitmap =
                drawable.getBitmap()
                        .copy(Bitmap.Config.ARGB_8888, true);

        Canvas canvas = new Canvas(bitmap);

        Paint paint = new Paint();
        paint.setColor(Color.RED);
        paint.setStrokeWidth(5);
        paint.setStyle(Paint.Style.STROKE);

        for (Face rostro : faces) {
            canvas.drawRect(rostro.getBoundingBox(), paint);
        }

        mImageView.setImageBitmap(bitmap);
    }
}
