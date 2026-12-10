package com.q17pd.lostfound;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
public class FeedFragment extends Fragment {

    private AdAdapter adapter;
    private TextView tvEmpty;

    private final List<Ad> all = new ArrayList<>();
    private String query = "";
    private boolean loading = false;
    private String error = null;

    public FeedFragment() {
        super(R.layout.fragment_feed);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        RecyclerView recyclerView = view.findViewById(R.id.recyclerViewFeed);
        tvEmpty = view.findViewById(R.id.tvFeedEmpty);
        EditText etSearch = view.findViewById(R.id.etSearch);

        adapter = new AdAdapter(new AdAdapter.Listener() {
            @Override
            public void onContact(Ad ad) {
                showContact(ad);
            }

            @Override
            public void onShare(Ad ad) {
                share(ad);
            }
            @Override
            public void onPhotos(Ad ad) {
                if (!ad.getPhotos().isEmpty()) {
                    PhotoAlbumDialog.newInstance(ad.getPhotos(), 0)
                            .show(getChildFragmentManager(), "album");
                }
            }
        });
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerView.setAdapter(adapter);
        // Поиск работает по мере ввода, по уже загруженным объявлениям
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }

            @Override
            public void afterTextChanged(Editable s) {
                query = s.toString();
                render();
            }
        });
        tvEmpty.setOnClickListener(v -> {
            if (error != null) load();
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        if (loading) return;
        loading = true;
        error = null;
        render();

        AdRepository.load(new AdRepository.Listener() {
            @Override
            public void onLoaded(List<Ad> ads) {
                loading = false;
                if (!isAdded()) return;
                all.clear();
                all.addAll(ads);
                render();
            }

            @Override
            public void onError(String message) {
                loading = false;
                if (!isAdded()) return;
                error = message;
                render();
                if (!all.isEmpty()) {
                    error = null;
                    toast(message);
                }
            }
        });
    }

    private void render() {
        List<Ad> list = AdRepository.filter(all, query);
        adapter.submit(list);

        if (!list.isEmpty()) {
            tvEmpty.setVisibility(View.GONE);
            return;
        }

        tvEmpty.setVisibility(View.VISIBLE);
        if (loading && all.isEmpty()) {
            tvEmpty.setText("Загружаем объявления…");
        } else if (error != null) {
            tvEmpty.setText(error + "\nНажмите, чтобы повторить");
        } else if (!query.trim().isEmpty()) {
            tvEmpty.setText("Ничего не найдено.\nПопробуйте другое слово.");
        } else {
            tvEmpty.setText("Пока нет объявлений.\nНашли вещь? Добавьте её на вкладке «+».");
        }
    }
    private void showContact(Ad ad) {
        AdContactDialog.show(this, ad);
    }
    private void share(Ad ad) {
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_TEXT, "Найдена вещь: " + ad.getTitle() + "\n" + ad.getShareUrl());
        startActivity(Intent.createChooser(send, "Поделиться объявлением"));
    }
    private void toast(String text) {
        Msg.show(getActivity(), text);
    }
}