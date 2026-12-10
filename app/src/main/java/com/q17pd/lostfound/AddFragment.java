package com.q17pd.lostfound;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.DownsampleStrategy;
import com.bumptech.glide.request.FutureTarget;
import com.q17pd.lostfound.api.ApiClient;
import com.q17pd.lostfound.api.ApiErrors;
import com.q17pd.lostfound.api.StatusResponse;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
public class AddFragment extends Fragment {

    private static final int MIN_PHOTOS = 1;
    private static final int MAX_PHOTOS = 5;
    private static final int MAX_SIDE = 1600;
    private static final int JPEG_QUALITY = 85;
    private static final String TAG = "LostFound";
    private static final String KEY_PHOTOS = "photos";

    private final List<Uri> photoUris = new ArrayList<>();
    private final Handler main = new Handler(Looper.getMainLooper());

    private LinearLayout llPhotos;
    private TextView tvPhotoStatus;
    private Button btnAddPhoto, btnSubmit;
    private EditText etTitle, etDescription, etLocation, etContact;
    private boolean sending = false;
    private String autoContact = "";

    // Можно выбрать сразу несколько фото
    private final ActivityResultLauncher<String> pickPhotos = registerForActivityResult(
            new ActivityResultContracts.GetMultipleContents(),
            uris -> {
                if (uris == null || uris.isEmpty()) return;
                for (Uri u : uris) {
                    if (photoUris.size() >= MAX_PHOTOS) {
                        toast("Можно добавить не больше " + MAX_PHOTOS + " фото");
                        break;
                    }
                    if (!photoUris.contains(u)) photoUris.add(u);
                }
                renderPhotos();
            }
    );

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_add, container, false);

        etTitle = view.findViewById(R.id.etTitle);
        etDescription = view.findViewById(R.id.etDescription);
        etLocation = view.findViewById(R.id.etLocation);
        etContact = view.findViewById(R.id.etContact);
        llPhotos = view.findViewById(R.id.llPhotos);
        tvPhotoStatus = view.findViewById(R.id.tvPhotoStatus);
        btnAddPhoto = view.findViewById(R.id.btnAddPhoto);
        btnSubmit = view.findViewById(R.id.btnSubmit);

        btnAddPhoto.setOnClickListener(v -> pickPhotos.launch("image/*"));
        btnSubmit.setOnClickListener(v -> onSubmit());

        // Восстанавливаем выбранные фото после поворота экрана
        if (savedInstanceState != null) {
            ArrayList<String> saved = savedInstanceState.getStringArrayList(KEY_PHOTOS);
            if (saved != null) {
                for (String s : saved) photoUris.add(Uri.parse(s));
            }
        }
        renderPhotos();
        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (Session.isLoggedIn(requireContext())) {
            String current = etContact.getText().toString().trim();
            if (current.isEmpty() || current.equals(autoContact)) {
                autoContact = Session.adContact(requireContext());
                etContact.setText(autoContact);
            }
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        ArrayList<String> list = new ArrayList<>();
        for (Uri u : photoUris) list.add(u.toString());
        outState.putStringArrayList(KEY_PHOTOS, list);
    }

    // ---------- Отрисовка ----------

    private void renderPhotos() {
        llPhotos.removeAllViews();
        for (int i = 0; i < photoUris.size(); i++) {
            View thumb = LayoutInflater.from(requireContext()).inflate(R.layout.item_photo_thumb, llPhotos, false);
            ImageView iv = thumb.findViewById(R.id.ivThumb);
            Glide.with(iv).load(photoUris.get(i)).centerCrop().into(iv);

            final int index = i;
            thumb.findViewById(R.id.btnThumbRemove).setOnClickListener(v -> {
                if (sending) return;
                photoUris.remove(index);
                renderPhotos();
            });
            llPhotos.addView(thumb);
        }
        llPhotos.setVisibility(photoUris.isEmpty() ? View.GONE : View.VISIBLE);

        int n = photoUris.size();
        String status = n >= MIN_PHOTOS
                ? "Фото: " + n + " из " + MAX_PHOTOS + ". Минимум набран"
                : "Фото: " + n + " из " + MAX_PHOTOS + ". Нужно ещё минимум " + (MIN_PHOTOS - n);
        tvPhotoStatus.setText(status);
        btnAddPhoto.setEnabled(!sending && n < MAX_PHOTOS);
    }

    private void setSending(boolean value) {
        sending = value;
        btnSubmit.setEnabled(!value);
        btnSubmit.setText(value ? "Отправляем…" : "Опубликовать");
        btnAddPhoto.setEnabled(!value && photoUris.size() < MAX_PHOTOS);
    }

    // ---------- Публикация ----------

    private void onSubmit() {
        if (sending) return;

        if (!Session.isLoggedIn(requireContext())) {
            toast("Войдите в аккаунт во вкладке «Профиль»");
            return;
        }

        String title = etTitle.getText().toString().trim();
        String desc = etDescription.getText().toString().trim();
        String loc = etLocation.getText().toString().trim();
        String contact = etContact.getText().toString().trim();

        if (title.isEmpty() || desc.isEmpty() || loc.isEmpty()) {
            toast("Заполните название, описание и место!");
            return;
        }
        if (contact.isEmpty()) {
            toast("Укажите, как с вами связаться");
            return;
        }
        if (photoUris.size() < MIN_PHOTOS) {
            toast("Добавьте минимум " + MIN_PHOTOS + " фото");
            return;
        }

        publish(title, desc, loc, contact);
    }
    private void publish(String title, String description, String location, String contact) {
        setSending(true);

        Context app = requireContext().getApplicationContext();
        int ownerId = Session.getUserId(app);
        List<Uri> uris = new ArrayList<>(photoUris);

        new Thread(() -> {
            List<MultipartBody.Part> parts = new ArrayList<>();
            parts.add(MultipartBody.Part.createFormData("owner", String.valueOf(ownerId)));
            parts.add(MultipartBody.Part.createFormData("title", title));
            parts.add(MultipartBody.Part.createFormData("description", Ad.buildDescription(description, location)));
            parts.add(MultipartBody.Part.createFormData("contact", contact));

            for (int i = 0; i < uris.size(); i++) {
                try {
                    // Сжатие фотографий
                    byte[] bytes = compress(app, uris.get(i));
                    Log.d(TAG, "photo " + (i + 1) + ": " + bytes.length / 1024 + " KB");
                    RequestBody body = RequestBody.create(MediaType.parse("image/jpeg"), bytes);
                    parts.add(MultipartBody.Part.createFormData("images", "photo" + (i + 1) + ".jpg", body));
                } catch (Exception e) {
                    Log.e(TAG, "photo " + (i + 1) + " failed", e);
                    fail("Не удалось обработать фото " + (i + 1));
                    return;
                }
            }

            main.post(() -> send(parts));
        }).start();
    }

    private void send(List<MultipartBody.Part> parts) {
        if (!isAdded()) return;

        ApiClient.get().createAd(parts).enqueue(new Callback<StatusResponse>() {
            @Override
            public void onResponse(@NonNull Call<StatusResponse> call, @NonNull Response<StatusResponse> response) {
                if (!isAdded()) return;
                setSending(false);

                StatusResponse body = response.body();
                if (response.isSuccessful() && body != null && body.isSuccess()) {
                    clearForm();
                    toast("Объявление опубликовано");
                    // Переходим в ленту, чтобы сразу его увидеть
                    if (requireActivity() instanceof MainActivity) {
                        ((MainActivity) requireActivity()).openFeed();
                    }
                } else {
                    logFailure(response);
                    toast(errorText(response));
                }
            }

            @Override
            public void onFailure(@NonNull Call<StatusResponse> call, @NonNull Throwable t) {
                if (!isAdded()) return;
                setSending(false);
                Log.e(TAG, "createAd: network failure", t);
                toast("Нет соединения с сервером");
            }
        });
    }

    private void clearForm() {
        etTitle.setText("");
        etDescription.setText("");
        etLocation.setText("");
        photoUris.clear();
        renderPhotos();
    }
    private void fail(String message) {
        main.post(() -> {
            if (!isAdded()) return;
            setSending(false);
            toast(message);
        });
    }
    private static byte[] compress(Context app, Uri uri) throws Exception {
        FutureTarget<Bitmap> target = Glide.with(app).asBitmap().load(uri)
                .override(MAX_SIDE, MAX_SIDE)
                .downsample(DownsampleStrategy.AT_MOST)
                .submit();
        try {
            Bitmap bmp = target.get();
            if (bmp.hasAlpha()) {
                Bitmap flat = Bitmap.createBitmap(bmp.getWidth(), bmp.getHeight(), Bitmap.Config.ARGB_8888);
                Canvas canvas = new Canvas(flat);
                canvas.drawColor(Color.WHITE);
                canvas.drawBitmap(bmp, 0, 0, null);
                bmp = flat;
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            bmp.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out);
            return out.toByteArray();
        } finally {
            Glide.with(app).clear(target);
        }
    }
    private String errorText(Response<StatusResponse> response) {
        StatusResponse body = response.body();
        if (response.isSuccessful() && body != null) {
            return "Сервер: " + body.getMessage();
        }
        return ApiErrors.forCode(response.code(), "Не удалось опубликовать (ошибка " + response.code() + ")");
    }
    private void logFailure(Response<StatusResponse> response) {
        String errorBody = "";
        try {
            if (response.errorBody() != null) errorBody = response.errorBody().string();
        } catch (Exception ignored) { }
        StatusResponse body = response.body();
        Log.e(TAG, "createAd: HTTP " + response.code()
                + ", status=" + (body == null ? "null" : body.getStatus())
                + ", message=" + (body == null ? "null" : body.getMessage())
                + ", errorBody=" + errorBody);
    }

    private void toast(String text) {
        Toast.makeText(requireContext(), text, Toast.LENGTH_SHORT).show();
    }
}