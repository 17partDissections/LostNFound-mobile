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

public class AdminUserAdapter extends RecyclerView.Adapter<AdminUserAdapter.Holder> {

    public interface Listener {
        void onDetails(UserListItem user);
        void onDelete(UserListItem user);
    }

    private final List<UserListItem> items = new ArrayList<>();
    private final Listener listener;

    public AdminUserAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submit(List<UserListItem> list) {
        items.clear();
        items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_admin_user, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        UserListItem u = items.get(position);
        h.title.setText(u.getFullName().isEmpty() ? "id " + u.getId() : u.getFullName());

        h.photo.setTag(u.getId());
        Glide.with(h.photo).clear(h.photo);
        h.photo.setImageResource(R.drawable.ic_person_outline);
        UserCache.get(u.getId(), user -> {
            if (user == null || !Integer.valueOf(u.getId()).equals(h.photo.getTag())) return;
            String url = user.getAvatarUrl();
            if (url != null) {
                Glide.with(h.photo).load(url).centerCrop()
                        .placeholder(R.drawable.ic_person_outline)
                        .error(R.drawable.ic_person_outline)
                        .into(h.photo);
            }
        });

        h.details.setOnClickListener(v -> listener.onDetails(u));
        h.delete.setOnClickListener(v -> listener.onDelete(u));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ImageView photo;
        final TextView title;
        final View details, delete;

        Holder(@NonNull View v) {
            super(v);
            photo = v.findViewById(R.id.usrAdmPhoto);
            title = v.findViewById(R.id.usrAdmTitle);
            details = v.findViewById(R.id.usrAdmBtn1);
            delete = v.findViewById(R.id.usrAdmBtn2);
        }
    }
}