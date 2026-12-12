package com.q17pd.lostfound;

import android.content.ContentResolver;
import android.content.Context;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.View;
import android.webkit.MimeTypeMap;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.bumptech.glide.signature.ObjectKey;
import com.google.android.material.checkbox.MaterialCheckBox;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.imageview.ShapeableImageView;
import com.q17pd.lostfound.api.ApiClient;
import com.q17pd.lostfound.api.ApiErrors;
import com.q17pd.lostfound.api.Requests;
import com.q17pd.lostfound.api.StatusResponse;
import com.q17pd.lostfound.api.UserResponse;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class SettingsFragment extends Fragment {

    private static final int MAX_AVATAR_BYTES = 5 * 1024 * 1024;
    private TextView tvName, tvPhone;
    private ShapeableImageView ivAvatar;
    private MaterialCheckBox cbUseExtra;
    private View layoutExtra;
    private EditText etExtra;
    private User user;
    private long avatarVersion = 0;
    private boolean binding = false;   // true, пока галочку ставит код, а не пользователь
    private OnBackPressedCallback backCallback;

    private final ActivityResultLauncher<String> pickAvatar = registerForActivityResult(
            new ActivityResultContracts.GetContent(),
            uri -> {
                if (uri != null && user != null) uploadAvatar(uri);
            });

    public SettingsFragment() {
        super(R.layout.fragment_settings);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        View btnAdmin = view.findViewById(R.id.btnAdminPanel);
        if (Admins.isAdmin(requireContext())) {
            btnAdmin.setVisibility(View.VISIBLE);
            btnAdmin.setOnClickListener(v -> getParentFragmentManager().beginTransaction()
                    .setReorderingAllowed(true)
                    .replace(R.id.profile_container, new AdminPanelFragment())
                    .addToBackStack(null)
                    .commit());
        }
        tvName = view.findViewById(R.id.tvUserName);
        tvPhone = view.findViewById(R.id.tvUserPhone);
        ivAvatar = view.findViewById(R.id.ivUserAvatar);
        cbUseExtra = view.findViewById(R.id.cbUseExtra);
        layoutExtra = view.findViewById(R.id.layoutExtra);
        etExtra = view.findViewById(R.id.etExtraContact);

        tvPhone.setText("+" + Session.getPhone(requireContext()));
        TextView tvVersion = view.findViewById(R.id.tvVersion);
        tvVersion.setText("Version: " + BuildConfig.VERSION_NAME);

        view.findViewById(R.id.btnBack).setOnClickListener(v -> goBack());
        // Обработчик «назад» работает только пока эта страница на экране (важно при свайпе между вкладками)
        backCallback = new OnBackPressedCallback(false) {
            @Override
            public void handleOnBackPressed() {
                goBack();
            }
        };
        requireActivity().getOnBackPressedDispatcher().addCallback(getViewLifecycleOwner(), backCallback);

        ivAvatar.setOnClickListener(v -> {
            if (ensureLoaded()) pickAvatar.launch("image/*");
        });
        view.findViewById(R.id.btnEditName).setOnClickListener(v -> {
            if (ensureLoaded()) showEditNameDialog();
        });
        view.findViewById(R.id.btnChangePassword).setOnClickListener(v -> {
            if (ensureLoaded()) showChangePasswordDialog();
        });
        view.findViewById(R.id.btnDeleteAccount).setOnClickListener(v -> {
            if (ensureLoaded()) showDeleteAccountDialog();
        });

        // Галочка «использовать дополнительный контакт в объявлениях».
        // Реагируем только на нажатие пользователя (click), а не на восстановление экрана:
        // иначе при возврате со страницы «Админ панель» или после поворота появлялось сообщение.
        cbUseExtra.setOnClickListener(v -> {
            boolean checked = cbUseExtra.isChecked();
            layoutExtra.setVisibility(checked ? View.VISIBLE : View.GONE);
            Context c = requireContext();
            if (!checked) {
                Session.setUseExtraContact(c, false);
                toast("В объявлениях будет указан ваш телефон");
            } else if (!Session.getExtraContact(c).isEmpty()) {
                Session.setUseExtraContact(c, true);
                toast("В объявлениях будет указан дополнительный контакт");
            }
            // Если контакт ещё не указан, включится после нажатия «Сохранить контакт»
        });
        view.findViewById(R.id.btnSaveContact).setOnClickListener(v -> {
            if (ensureLoaded()) saveExtraContact();
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        backCallback.setEnabled(true);
        if (Session.isLoggedIn(requireContext())) loadProfile();
    }

    @Override
    public void onPause() {
        super.onPause();
        backCallback.setEnabled(false);
    }

    private void goBack() {
        getParentFragmentManager().popBackStack();
    }

    // ---------- Загрузка профиля ----------

    private void loadProfile() {
        int myId = Session.getUserId(requireContext());
        ApiClient.get().getUser(myId).enqueue(new Callback<UserResponse>() {
            @Override
            public void onResponse(@NonNull Call<UserResponse> call, @NonNull Response<UserResponse> response) {
                if (!isAdded()) return;
                UserResponse body = response.body();
                if (response.isSuccessful() && body != null && body.isSuccess() && body.getUser() != null) {
                    user = body.getUser();
                    Session.setExtraContact(requireContext(), user.getAdditionalContact());
                    bind();
                } else {
                    toast(ApiErrors.forCode(response.code(), "Не удалось загрузить профиль"));
                }
            }

            @Override
            public void onFailure(@NonNull Call<UserResponse> call, @NonNull Throwable t) {
                if (isAdded()) toast("Нет соединения с сервером");
            }
        });
    }

    private void bind() {
        tvName.setText(user.getFullName());

        binding = true;
        boolean useExtra = Session.useExtraContact(requireContext()) && !user.getAdditionalContact().isEmpty();
        cbUseExtra.setChecked(useExtra);
        layoutExtra.setVisibility(useExtra ? View.VISIBLE : View.GONE);
        if (!etExtra.hasFocus()) etExtra.setText(user.getAdditionalContact());
        binding = false;

        String avatarUrl = user.getAvatarUrl();
        if (avatarUrl != null) {
            Glide.with(this)
                    .load(avatarUrl)
                    .signature(new ObjectKey(avatarVersion))
                    .placeholder(R.drawable.ic_person_outline)
                    .error(R.drawable.ic_person_error)
                    .into(ivAvatar);
        } else {
            ivAvatar.setImageResource(R.drawable.ic_person_outline);
        }
    }

    private boolean ensureLoaded() {
        if (user == null) {
            toast("Профиль ещё не загружен");
            return false;
        }
        return true;
    }

    // ---------- Контакт для объявлений ----------

    private void saveExtraContact() {
        String contact = etExtra.getText().toString().trim();
        if (contact.isEmpty()) {
            toast("Укажите контакт или снимите галочку");
            return;
        }
        Context app = requireContext().getApplicationContext();
        send(ApiClient.get().editContact(user.getId(), new Requests.EditContact(contact)),
                "Контакт сохранён", "Не удалось сохранить контакт",
                () -> {
                    user.setAdditionalContact(contact);
                    Session.setExtraContact(app, contact);
                    Session.setUseExtraContact(app, true);
                    if (isAdded()) bind();
                });
    }

    // ---------- Имя, пароль, удаление ----------

    private void showEditNameDialog() {
        LinearLayout box = dialogBox();
        EditText etName = addField(box, "Имя", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS, user.getName());
        EditText etSurname = addField(box, "Фамилия", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS, user.getSurname());
        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Изменить имя")
                .setView(box)
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Сохранить", null)
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(b -> {
            String name = etName.getText().toString().trim();
            String surname = etSurname.getText().toString().trim();
            if (name.isEmpty()) { etName.setError("Введите имя"); return; }
            if (surname.isEmpty()) { etSurname.setError("Введите фамилию"); return; }
            dialog.dismiss();
            send(ApiClient.get().editName(user.getId(), new Requests.EditName(name, surname)),
                    "Имя сохранено", "Не удалось сохранить имя",
                    () -> {
                        user.setFullName(name, surname);
                        if (isAdded()) bind();
                    });
        }));
        dialog.show();
    }

    private void showChangePasswordDialog() {
        LinearLayout box = dialogBox();
        int pass = InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD;
        EditText etCurrent = addField(box, "Текущий пароль", pass, "");
        EditText etNew = addField(box, "Новый пароль (от 6 символов)", pass, "");
        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Смена пароля")
                .setView(box)
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Сменить", null)
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(b -> {
            String current = etCurrent.getText().toString();
            String next = etNew.getText().toString();
            if (current.isEmpty()) { etCurrent.setError("Введите текущий пароль"); return; }
            if (next.length() < 6) { etNew.setError("Не короче 6 символов"); return; }
            dialog.dismiss();
            send(ApiClient.get().editPassword(user.getId(), new Requests.EditPassword(current, next)),
                    "Пароль изменён", "Не удалось сменить пароль. Проверьте текущий пароль",
                    null);
        }));
        dialog.show();
    }

    private void showDeleteAccountDialog() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Удалить аккаунт?")
                .setMessage("Аккаунт и все ваши объявления будут удалены без возможности восстановления.")
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Удалить", (d, w) -> {
                    Context app = requireContext().getApplicationContext();
                    Fragment parent = getParentFragment();
                    send(ApiClient.get().deleteUser(user.getId()),
                            "Аккаунт удалён", "Не удалось удалить аккаунт",
                            () -> {
                                Session.logout(app);
                                if (parent instanceof ProfileFragment) ((ProfileFragment) parent).updateUi();
                            });
                })
                .show();
    }

    private void send(Call<StatusResponse> call, String okText, String errorText, @Nullable Runnable onSuccess) {
        call.enqueue(new Callback<StatusResponse>() {
            @Override
            public void onResponse(@NonNull Call<StatusResponse> call, @NonNull Response<StatusResponse> response) {
                if (!isAdded()) return;
                StatusResponse body = response.body();
                if (response.isSuccessful() && body != null && body.isSuccess()) {
                    if (onSuccess != null) onSuccess.run();
                    toast(okText);
                } else {
                    toast(response.isSuccessful() ? errorText : ApiErrors.forCode(response.code(), errorText));
                }
            }

            @Override
            public void onFailure(@NonNull Call<StatusResponse> call, @NonNull Throwable t) {
                if (isAdded()) toast("Нет соединения с сервером");
            }
        });
    }

    // ---------- Аватарка ----------

    private void uploadAvatar(Uri uri) {
        Context app = requireContext().getApplicationContext();
        int userId = user.getId();
        Handler main = new Handler(Looper.getMainLooper());
        new Thread(() -> {
            try {
                ContentResolver cr = app.getContentResolver();
                String mime = cr.getType(uri);
                if (mime == null) mime = "image/jpeg";
                String ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime);
                if (ext == null) ext = "jpg";

                byte[] bytes = readAll(cr, uri);
                if (bytes.length > MAX_AVATAR_BYTES) {
                    main.post(() -> {
                        if (isAdded()) toast("Фото слишком большое (максимум 5 МБ)");
                    });
                    return;
                }
                RequestBody body = RequestBody.create(MediaType.parse(mime), bytes);
                MultipartBody.Part part = MultipartBody.Part.createFormData("image", "avatar." + ext, body);
                ApiClient.get().editAvatar(userId, part).enqueue(new Callback<StatusResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<StatusResponse> call, @NonNull Response<StatusResponse> response) {
                        if (!isAdded()) return;
                        StatusResponse b = response.body();
                        if (response.isSuccessful() && b != null && b.isSuccess()) {
                            avatarVersion = System.currentTimeMillis();
                            toast("Аватарка обновлена");
                            loadProfile();
                        } else {
                            toast("Не удалось загрузить аватарку");
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<StatusResponse> call, @NonNull Throwable t) {
                        if (isAdded()) toast("Нет соединения с сервером");
                    }
                });
            } catch (IOException e) {
                main.post(() -> {
                    if (isAdded()) toast("Не удалось прочитать фото");
                });
            }
        }).start();
    }

    private byte[] readAll(ContentResolver cr, Uri uri) throws IOException {
        try (InputStream in = cr.openInputStream(uri)) {
            if (in == null) throw new IOException("no stream");
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) != -1) {
                out.write(buf, 0, n);
            }
            return out.toByteArray();
        }
    }

    // ---------- Вспомогательное ----------

    private LinearLayout dialogBox() {
        LinearLayout box = new LinearLayout(requireContext());
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (24 * getResources().getDisplayMetrics().density);
        box.setPadding(pad, pad / 2, pad, 0);
        return box;
    }

    private EditText addField(LinearLayout box, String hint, int inputType, String text) {
        EditText et = new EditText(requireContext());
        et.setHint(hint);
        et.setInputType(inputType);
        et.setText(text);
        et.setSingleLine(true);
        box.addView(et, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        return et;
    }

    private void toast(String text) {
        Msg.show(getActivity(), text);
    }
}