package com.q17pd.lostfound;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import java.util.ArrayList;
import java.util.List;

public class MyAdAdapter extends RecyclerView.Adapter<MyAdAdapter.Holder> {

    public interface OnAdClick {
        void onClick(Ad ad);
    }

    private final List<Ad> items = new ArrayList<>();
    private final OnAdClick listener;

    public MyAdAdapter(OnAdClick listener) {
        this.listener = listener;
    }

    public void setItems(List<Ad> ads) {
        items.clear();
        items.addAll(ads);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_my_ad, parent, false);
        return new Holder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        Ad ad = items.get(position);
        h.title.setText(ad.getTitle());
        h.contact.setText("указанный контакт: " + ad.getContact());
        h.date.setText(ad.getDate());

        String cover = ad.getCoverUrl();
        if (cover != null) {
            Glide.with(h.photo).load(cover).centerCrop().into(h.photo);
        } else {
            Glide.with(h.photo).clear(h.photo);
            h.photo.setImageDrawable(null);
        }
        h.itemView.setOnClickListener(v -> listener.onClick(ad));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ImageView photo;
        final TextView title, contact, date;

        Holder(@NonNull View v) {
            super(v);
            photo = v.findViewById(R.id.ivMyAdPhoto);
            title = v.findViewById(R.id.tvMyAdTitle);
            contact = v.findViewById(R.id.tvMyAdContact);
            date = v.findViewById(R.id.tvMyAdDate);
        }
    }
}