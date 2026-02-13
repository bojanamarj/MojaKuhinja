package com.example.recepti;

public class Recipe {
    private int id; // sva polja su private, pristup samo iz metoda
    private String title;
    private String ingredients;
    private String imageUrl;
    private int userId;

    public Recipe(int id, String title, String ingredients, String imageUrl, int userId) {
        // konstruktor se pozove uvek kad povucemo podatke iz baze
        this.id = id;
        this.title = title;
        this.ingredients = ingredients;
        this.imageUrl = imageUrl; // adresa slike
        this.userId = userId;
    }

    // Getteri da bi procitali te podatke u bilo kojim delovima aplikacije
    public int getId() { return id; }
    public String getTitle() { return title; }
    public String getIngredients() { return ingredients; }
    public String getImageUrl() { return imageUrl; } // NOVO
    public int getUserId() { return userId; }
}