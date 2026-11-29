package com.q17pd.lostfound.api;

import java.util.ArrayList;
import java.util.List;
public class AdDto {

    private int id;
    private int owner;
    private String title;
    private String description;
    private String contact;
    private String date;
    private List<String> image;
    private Integer archive;

    public int getId() { return id; }
    public int getOwner() { return owner; }
    public String getTitle() { return title == null ? "" : title; }
    public String getDescription() { return description == null ? "" : description; }
    public String getContact() { return contact == null ? "" : contact; }
    public String getDate() { return date == null ? "" : date; }
    public List<String> getImage() { return image == null ? new ArrayList<>() : image; }
    public boolean isArchived() { return archive != null && archive == 1; }
}
