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
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.DownsampleStrategy;
import com.bumptech.glide.request.FutureTarget;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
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

public class EditAdFragment extends Fragment {

    private static final String ARG_ID = "id";
    private static final String ARG_TITLE = "title";
    private static final String ARG_DESC = "desc";
    private static final String ARG_LOC = "loc";
    private static final String ARG_CONTACT = "contact";
    private static final String ARG_PHOTOS = "photos";
    private static final String ARG_OWNER = "owner";
    private static final String ARG_MODERATION = "moderation";
    private static final String KEY_PHOTOS = "photos_state";
    private static final String KEY_CHANGED = "photos_changed";
    private static final String KEY_CONTACT = "contact_state";

    private static final int MIN_PHOTOS = 1;
    private static final int MAX_PHOTOS = 5;
    private static final int MAX_SIDE = 1600;
    private static final int JPEG_QUALITY = 85;
    private static final String TAG = "LostFound";

    public static EditAdFragment newInstance(Ad ad) {
        return newInstance(ad, false);
    }
    public static EditAdFragment newInstance(Ad ad, boolean moderation) {
        Bundle b = new Bundle();
        b.putInt(ARG_OWNER, ad.getOwnerId());
        b.putBoolean(ARG_MODERATION, moderation);
        b.putInt(ARG_ID, ad.getId());
        b.putString(ARG_TITLE, ad.getTitle());
        b.putString(ARG_DESC, ad.getDescription());
        b.putString(ARG_LOC, ad.getLocation());
        b.putString(ARG_CONTACT, ad.getContact());
        b.putStringArrayList(ARG_PHOTOS, new ArrayList<>(ad.getPhotos()));
        EditAdFragment f = new EditAdFragment();
        f.setArguments(b);
        return f;
    }
    private final List<Uri> photoUris = new ArrayList<>();
	private final List<Uri> originalPhotos = new ArrayList<>();
    private boolean photosChanged = false;
    private boolean busy = false;
    private final Handler main = new Handler(Looper.getMainLooper());

    private int adId;
    private LinearLayout llPhotos;
    private TextView tvPhotoStatus;
    private Button btnAddPhoto, btnSave, btnDelete;
    private EditText etTitle, etDescription, etLocation;
    private TextView tvContact;
    private String currentContact = "";
    private OnBackPressedCallback backCallback;

    private final ActivityResultLauncher<String> pickPhotos = registerForActivityResult(
            new ActivityResultContracts.GetMultipleContents(),
            uris -> {
                if (uris == null || uris.isEmpty()) return;
                for (Uri u : uris) {
                    if (photoUris.size() >= MAX_PHOTOS) {
                        toast("Можно не больше " + MAX_PHOTOS + " фото");
                        break;
                    }
                    if (!photoUris.contains(u)) {
                        photoUris.add(u);
                        photosChanged = true;
                    }
                }
                renderPhotos();
            });

    public EditAdFragment() {
        super(R.layout.fragment_edit_ad);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        Bundle args = requireArguments();
        adId = args.getInt(ARG_ID);

        etTitle = view.findViewById(R.id.etTitle);
        etDescription = view.findViewById(R.id.etDescription);
        etLocation = view.findViewById(R.id.etLocation);
        tvContact = view.findViewById(R.id.tvContact);
        if (args.getBoolean(ARG_MODERATION, false)) {
            // Админ не меняет контакт автора
            view.findViewById(R.id.btnChangeContact).setVisibility(View.GONE);
        }
        view.findViewById(R.id.btnChangeContact).setOnClickListener(v ->
                ContactDialog.show(this, () -> {
                    currentContact = Session.adContact(requireContext());
                    tvContact.setText(currentContact);
                }));
        llPhotos = view.findViewById(R.id.llPhotos);
        tvPhotoStatus = view.findViewById(R.id.tvPhotoStatus);
        btnAddPhoto = view.findViewById(R.id.btnAddPhoto);
        btnSave = view.findViewById(R.id.btnSave);
        btnDelete = view.findViewById(R.id.btnDelete);

        if (savedInstanceState == null) {
            etTitle.setText(args.getString(ARG_TITLE, ""));
            etDescription.setText(args.getString(ARG_DESC, ""));
            etLocation.setText(args.getString(ARG_LOC, ""));
            currentContact = args.getString(ARG_CONTACT, "");
            ArrayList<String> urls = args.getStringArrayList(ARG_PHOTOS);
			if (urls != null) {
				for (String s : urls) {
					Uri uri = Uri.parse(s);
					originalPhotos.add(uri);
					photoUris.add(uri);
				}
			}
        } else {
            photosChanged = savedInstanceState.getBoolean(KEY_CHANGED);
            currentContact = savedInstanceState.getString(KEY_CONTACT, args.getString(ARG_CONTACT, ""));
            ArrayList<String> saved = savedInstanceState.getStringArrayList(KEY_PHOTOS);
            photoUris.clear();
            if (saved != null) for (String s : saved) photoUris.add(Uri.parse(s));
        }

        tvContact.setText(currentContact);
        view.findViewById(R.id.btnBack).setOnClickListener(v -> goBack());
        backCallback = new OnBackPressedCallback(false) {
            @Override
            public void handleOnBackPressed() {
                goBack();
            }
        };
        requireActivity().getOnBackPressedDispatcher().addCallback(getViewLifecycleOwner(), backCallback);

        btnAddPhoto.setOnClickListener(v -> pickPhotos.launch("image/*"));
        btnSave.setOnClickListener(v -> onSave());
        btnDelete.setOnClickListener(v -> confirmDelete());

        renderPhotos();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        ArrayList<String> list = new ArrayList<>();
        for (Uri u : photoUris) list.add(u.toString());
        outState.putStringArrayList(KEY_PHOTOS, list);
        outState.putBoolean(KEY_CHANGED, photosChanged);
        outState.putString(KEY_CONTACT, currentContact);
    }

    @Override
    public void onResume() {
        super.onResume();
        backCallback.setEnabled(true);
    }

    @Override
    public void onPause() {
        super.onPause();
        backCallback.setEnabled(false);
    }

    private int requestOwnerId(Context app) {
        Bundle a = requireArguments();
        return a.getBoolean(ARG_MODERATION, false) ? a.getInt(ARG_OWNER) : Session.getUserId(app);
    }
    private void finishAndNotify() {
        getParentFragmentManager().setFragmentResult("ads_changed", new Bundle());
        getParentFragmentManager().popBackStack();
    }
    private void goBack() {
        if (busy) return;
        getParentFragmentManager().popBackStack();
    }

    // ---------- Фото ----------

    private void renderPhotos() {
        llPhotos.removeAllViews();
        for (int i = 0; i < photoUris.size(); i++) {
            View thumb = LayoutInflater.from(requireContext()).inflate(R.layout.item_photo_thumb, llPhotos, false);
            ImageView iv = thumb.findViewById(R.id.ivThumb);
            Glide.with(iv).load(photoUris.get(i)).centerCrop().into(iv);

            final int index = i;
            thumb.findViewById(R.id.btnThumbRemove).setOnClickListener(v -> {
                if (busy) return;
                photoUris.remove(index);
                photosChanged = true;
                renderPhotos();
            });
            llPhotos.addView(thumb);
        }
        llPhotos.setVisibility(photoUris.isEmpty() ? View.GONE : View.VISIBLE);

        int n = photoUris.size();
        String status = "Фото: " + n + " из " + MAX_PHOTOS;
        if (photosChanged && n < MIN_PHOTOS) status += ". Нужно ещё минимум " + (MIN_PHOTOS - n);
        tvPhotoStatus.setText(status);
        btnAddPhoto.setEnabled(!busy && n < MAX_PHOTOS);
    }

    private void setBusy(boolean value) {
        busy = value;
        btnSave.setEnabled(!value);
        btnDelete.setEnabled(!value);
        btnSave.setText(value ? "Сохраняем…" : "Изменить объявление");
        btnAddPhoto.setEnabled(!value && photoUris.size() < MAX_PHOTOS);
    }

    private void onSave() {
		if (busy) return;

		String title = etTitle.getText().toString().trim();
		String desc = etDescription.getText().toString().trim();
		String loc = etLocation.getText().toString().trim();
		String contact = currentContact.trim();
		if (title.isEmpty() || desc.isEmpty() || loc.isEmpty()) { toast("Заполните название, описание и место!"); return; }
		if (contact.isEmpty()) { toast("Укажите, как с вами связаться"); return; }
		if (photosChanged && photoUris.size() < MIN_PHOTOS) { toast("Фото должно быть минимум " + MIN_PHOTOS); return; }
		List<Uri> newPhotos = new ArrayList<>();
		List<String> currentPhotos = new ArrayList<>();
		for (Uri uri : photoUris) {
			String value = uri.toString();
			currentPhotos.add(value);
			if (!originalPhotos.contains(uri)) newPhotos.add(uri);
		}
		List<String> removedPhotos = new ArrayList<>();
		for (Uri uri : originalPhotos) { if (!currentPhotos.contains(uri.toString())) removedPhotos.add(uri.toString()); }
		setBusy(true);
		Context app = requireContext().getApplicationContext();
		int ownerId = requestOwnerId(app);
		new Thread(() -> {
			List<MultipartBody.Part> parts = new ArrayList<>();
			parts.add(MultipartBody.Part.createFormData("owner", String.valueOf(ownerId)));
			parts.add(MultipartBody.Part.createFormData("title", title));
			parts.add(MultipartBody.Part.createFormData("description", Ad.buildDescription(desc, loc)));
			parts.add(MultipartBody.Part.createFormData("contact", contact));
			if (!newPhotos.isEmpty()) {
				parts.add(MultipartBody.Part.createFormData("images_mode", "append"));
				for (int i = 0; i < newPhotos.size(); i++) {
					try {
						byte[] bytes = compress(app, newPhotos.get(i));
						RequestBody body = RequestBody.create(MediaType.parse("image/jpeg"), bytes);
						parts.add(MultipartBody.Part.createFormData("images", "photo" + (i + 1) + ".jpg", body));
					} catch (Exception e) {
						Log.e(TAG, "edit photo " + (i + 1) + " failed", e);
						main.post(() -> {
							if (!isAdded()) return;
							setBusy(false);
							toast("Не удалось обработать фото");
						});
						return;
					}
				}
			}
			for (String photo : removedPhotos) { parts.add(MultipartBody.Part.createFormData("remove_images", photo)); }
			main.post(() -> sendEdit(parts));
		}).start();
	}

    private void sendEdit(List<MultipartBody.Part> parts) {
        if (!isAdded()) return;
        ApiClient.get().editAd(adId, parts).enqueue(new Callback<StatusResponse>() {
            @Override
            public void onResponse(@NonNull Call<StatusResponse> call, @NonNull Response<StatusResponse> response) {
                if (!isAdded()) return;
                setBusy(false);
                StatusResponse body = response.body();
                if (response.isSuccessful() && body != null && body.isSuccess()) {
                    toast("Объявление изменено");
                    finishAndNotify();
                } else {
                    Log.e(TAG, "editAd: HTTP " + response.code()
                            + ", status=" + (body == null ? "null" : body.getStatus())
                            + ", message=" + (body == null ? "null" : body.getMessage()));
                    toast(errorText(response, "Не удалось изменить объявление"));
                }
            }

            @Override
            public void onFailure(@NonNull Call<StatusResponse> call, @NonNull Throwable t) {
                if (!isAdded()) return;
                setBusy(false);
                Log.e(TAG, "editAd: network failure", t);
                toast("Нет соединения с сервером");
            }
        });
    }

    private void confirmDelete() {
        if (busy) return;
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Удалить объявление?")
                .setMessage("Объявление и его фото будут удалены без возможности восстановления.")
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Удалить", (d, w) -> deleteAd())
                .show();
    }

    private void deleteAd() {
    if (busy) return;

    setBusy(true);
    Context app = requireContext().getApplicationContext();
    int ownerId = requestOwnerId(app);

    ApiClient.get().deleteAd(adId, ownerId).enqueue(new Callback<StatusResponse>() {
        @Override
        public void onResponse(@NonNull Call<StatusResponse> call, @NonNull Response<StatusResponse> response) {
            if (!isAdded()) return;
            setBusy(false);
            StatusResponse body = response.body();

            if (response.isSuccessful() && body != null && body.isSuccess()) {
                toast("Объявление удалено");
                finishAndNotify();
            } else {
                Log.e(TAG, "deleteAd: HTTP " + response.code()
                        + ", status=" + (body == null ? "null" : body.getStatus())
                        + ", message=" + (body == null ? "null" : body.getMessage()));
                toast(errorText(response, "Не удалось удалить объявление"));
            }
        }
        @Override
        public void onFailure(@NonNull Call<StatusResponse> call, @NonNull Throwable t) {
            if (!isAdded()) return;
            setBusy(false);
            Log.e(TAG, "deleteAd: network failure", t);
            toast("Нет соединения с сервером");
        }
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

    private String errorText(Response<StatusResponse> response, String fallback) {
        StatusResponse body = response.body();
        if (response.isSuccessful() && body != null) return "Сервер: " + body.getMessage();
        return ApiErrors.forCode(response.code(), fallback + " (ошибка " + response.code() + ")");
    }

    private void toast(String text) {
        Msg.show(getActivity(), text);
    }
}