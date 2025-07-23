package org.example.model;

import java.time.LocalDate;

public class Plant {
    private int id;
    private String name;
    private String species;
    private LocalDate purchaseDate;
    private String photoPath;

    public Plant() {}

    public Plant(int id, String name, String species, LocalDate purchaseDate, String photoPath) {
        this.id = id;
        this.name = name;
        this.species = species;
        this.purchaseDate = purchaseDate;
        this.photoPath = photoPath;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getSpecies() { return species; }
    public void setSpecies(String species) { this.species = species; }
    public LocalDate getPurchaseDate() { return purchaseDate; }
    public void setPurchaseDate(LocalDate purchaseDate) { this.purchaseDate = purchaseDate; }
    public String getPhotoPath() { return photoPath; }
    public void setPhotoPath(String photoPath) { this.photoPath = photoPath; }
}

