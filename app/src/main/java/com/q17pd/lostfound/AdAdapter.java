package com.q17pd.lostfound;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import java.util.ArrayList;
import java.util.List;

public class AdAdapter extends RecyclerView.Adapter<AdAdapter.Holder> {

    public interface Listener {
        void onContact(Ad ad);   //"Связаться"
        void onPhotos(Ad ad);    //открыть альбом
        void onShare(Ad ad);     // «Поделиться»
    }
    private final List<Ad> items = new ArrayList<>();
    private final Listener listener;

    public AdAdapter(Listener listener) {
        this.listener = listener;
    }
    public void submit(List<Ad> list) {
        items.clear();
        items.addAll(list);
        notifyDataSetChanged();
    }
    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_ad, parent, false);
        return new Holder(v);
    }
    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        Ad ad = items.get(position);

        h.title.setText(ad.getTitle());
        h.title.setVisibility(ad.getTitle().isEmpty() ? View.GONE : View.VISIBLE);
        h.description.setText(ad.getDescription());
        h.location.setText(ad.getLocation());
        h.location.setVisibility(ad.getLocation().isEmpty() ? View.GONE : View.VISIBLE);
        h.date.setText(ad.getDate());

        String cover = ad.getCoverUrl();
        boolean hasPhotos = cover != null;
        if (hasPhotos) {
            h.photo.setVisibility(View.VISIBLE);
            h.placeholder.setVisibility(View.GONE);
            Glide.with(h.photo).load(cover).centerCrop().into(h.photo);
            h.photoCount.setVisibility(View.VISIBLE);
            h.photoCount.setText(ad.getPhotos().size() + " фото");
        } else {
            Glide.with(h.photo).clear(h.photo);
            h.photo.setVisibility(View.GONE);
            h.placeholder.setVisibility(View.VISIBLE);
            h.photoCount.setVisibility(View.GONE);
        }
        h.photoFrame.setOnClickListener(v -> listener.onPhotos(ad));
        h.photoFrame.setClickable(hasPhotos);
        h.contact.setOnClickListener(v -> listener.onContact(ad));
        h.share.setOnClickListener(v -> listener.onShare(ad));
    }
    @Override
    public int getItemCount() {
        return items.size();
    }
    static class Holder extends RecyclerView.ViewHolder {
        final View photoFrame;
        final ImageView photo, placeholder;
        final TextView title, description, location, date, photoCount;
        final Button contact, share;
        Holder(@NonNull View v) {
            super(v);
            photoFrame = v.findViewById(R.id.flAdPhoto);
            photo = v.findViewById(R.id.ivAdPhoto);
            placeholder = v.findViewById(R.id.ivAdPlaceholder);
            photoCount = v.findViewById(R.id.tvAdPhotoCount);
            title = v.findViewById(R.id.tvAdTitle);
            description = v.findViewById(R.id.tvAdDescription);
            location = v.findViewById(R.id.tvAdLocation);
            date = v.findViewById(R.id.tvAdDate);
            contact = v.findViewById(R.id.btnAdContact);
            share = v.findViewById(R.id.btnAdShare);
        }
    }
}