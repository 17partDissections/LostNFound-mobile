package com.q17pd.lostfound;

import com.q17pd.lostfound.api.AdDto;
import com.q17pd.lostfound.api.ApiClient;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
public class Ad {
    private static final String SITE_ADS_URL = "https://1566lostnfound.ru/ads/";
    private static final String LOCATION_MARK = "Где найдено: ";
    private final int id;
    private final int ownerId;
    private final String title;
    private final String description;
    private final String location;
    private final String contact;
    private final String date;
    private final List<String> photos;
    private Ad(int id, int ownerId, String title, String description, String location,
               String contact, String date, List<String> photos) {
        this.id = id;
        this.ownerId = ownerId;
        this.title = title;
        this.description = description;
        this.location = location;
        this.contact = contact;
        this.date = date;
        this.photos = Collections.unmodifiableList(photos);
    }
    public static Ad from(AdDto dto) {
        String desc = dto.getDescription();
        String loc = "";
        int i = desc.lastIndexOf(LOCATION_MARK);
        if (i >= 0) {
            loc = desc.substring(i + LOCATION_MARK.length()).trim();
            desc = desc.substring(0, i).trim();
        }
        List<String> urls = new ArrayList<>();
        for (String path : dto.getImage()) {
            if (path == null || path.isEmpty()) continue;
            urls.add(path.startsWith("http") ? path : ApiClient.BASE_URL + path);
        }
        return new Ad(dto.getId(), dto.getOwner(), dto.getTitle(), desc, loc,
                dto.getContact(), dto.getDate(), urls);
    }
    public static String buildDescription(String description, String location) {
        return description + "\n\n" + LOCATION_MARK + location;
    }
    public int getId() { return id; }
    public int getOwnerId() { return ownerId; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getLocation() { return location; }
    public String getContact() { return contact; }
    public String getDate() { return date; }
    public List<String> getPhotos() { return photos; }
    public String getShareUrl() {
        return SITE_ADS_URL + id;
    }
    public boolean isPhoneContact() {
        return contact.replaceAll("[\\s()\\-]", "").matches("\\+?\\d{10,15}");
    }
    public String getDialNumber() {
        return contact.replaceAll("[^+\\d]", "");
    }
    public String getCoverUrl() {
        return photos.isEmpty() ? null : photos.get(0);
    }
    public static String photoLabel(int index) {
        return "Фото " + (index + 1);
    }
}