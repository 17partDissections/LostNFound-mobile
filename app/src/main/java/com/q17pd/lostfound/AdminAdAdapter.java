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

public class AdminAdAdapter extends RecyclerView.Adapter<AdminAdAdapter.Holder> {

    public interface Listener {
        void onEdit(Ad ad);
        void onDelete(Ad ad);
    }

    private final List<Ad> items = new ArrayList<>();
    private final Listener listener;

    public AdminAdAdapter(Listener listener) {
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
        return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_admin_ad, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        Ad ad = items.get(position);
        h.title.setText(ad.getTitle());
        String cover = ad.getCoverUrl();
        if (cover != null) {
            Glide.with(h.photo).load(cover).centerCrop().into(h.photo);
        } else {
            Glide.with(h.photo).clear(h.photo);
            h.photo.setImageDrawable(null);
        }
        h.edit.setOnClickListener(v -> listener.onEdit(ad));
        h.delete.setOnClickListener(v -> listener.onDelete(ad));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ImageView photo;
        final TextView title;
        final View edit, delete;

        Holder(@NonNull View v) {
            super(v);
            photo = v.findViewById(R.id.adAdmPhoto);
            title = v.findViewById(R.id.adAdmTitle);
            edit = v.findViewById(R.id.adAdmBtn1);
            delete = v.findViewById(R.id.adAdmBtn2);
        }
    }
}