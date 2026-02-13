package com.example.recepti;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "RecipeApp.db";
    private static final int DATABASE_VERSION = 2;

    // Tabela Korisnici
    public static final String TABLE_USERS = "users";
    public static final String COLUMN_USER_ID = "id";
    public static final String COLUMN_USERNAME = "username";
    public static final String COLUMN_PASSWORD = "password";
    public static final String COLUMN_ROLE = "role";

    // Tabela Recepti
    public static final String TABLE_RECIPES = "recipes";
    public static final String COLUMN_RECIPE_ID = "id";
    public static final String COLUMN_TITLE = "title";
    public static final String COLUMN_INGREDIENTS = "ingredients";
    public static final String COLUMN_IMAGE = "image_url";
    public static final String COLUMN_USER_FK = "user_id";

    // NOVO: Tabela Komentari
    public static final String TABLE_COMMENTS = "comments";
    public static final String COLUMN_COMMENT_ID = "id";
    public static final String COLUMN_COMMENT_TEXT = "comment_text";
    public static final String COLUMN_RECIPE_COMMENT_FK = "recipe_id";
    public static final String COLUMN_USER_COMMENT_FK = "user_id";

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        // Kreiranje tabela
        String createUsersTable = "CREATE TABLE " + TABLE_USERS + " (" +
                COLUMN_USER_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COLUMN_USERNAME + " TEXT, " +
                COLUMN_PASSWORD + " TEXT, " +
                COLUMN_ROLE + " TEXT)";

        String createRecipesTable = "CREATE TABLE " + TABLE_RECIPES + " (" +
                COLUMN_RECIPE_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COLUMN_TITLE + " TEXT, " +
                COLUMN_INGREDIENTS + " TEXT, " +
                COLUMN_IMAGE + " TEXT, " +
                COLUMN_USER_FK + " INTEGER, " +
                "FOREIGN KEY(" + COLUMN_USER_FK + ") REFERENCES " + TABLE_USERS + "(" + COLUMN_USER_ID + "))";

        String createCommentsTable = "CREATE TABLE " + TABLE_COMMENTS + " (" +
                COLUMN_COMMENT_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COLUMN_COMMENT_TEXT + " TEXT, " +
                COLUMN_RECIPE_COMMENT_FK + " INTEGER, " +
                COLUMN_USER_COMMENT_FK + " INTEGER, " +
                "FOREIGN KEY(" + COLUMN_RECIPE_COMMENT_FK + ") REFERENCES " + TABLE_RECIPES + "(" + COLUMN_RECIPE_ID + "), " +
                "FOREIGN KEY(" + COLUMN_USER_COMMENT_FK + ") REFERENCES " + TABLE_USERS + "(" + COLUMN_USER_ID + "))";

        db.execSQL(createUsersTable);
        db.execSQL(createRecipesTable);
        db.execSQL(createCommentsTable);

        // Admin nalog
        db.execSQL("INSERT INTO " + TABLE_USERS + " (username, password, role) VALUES ('admin', 'admin123', 'admin')");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_USERS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_RECIPES);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_COMMENTS);
        onCreate(db);
    }

    //KORISNIČKE METODE

    public boolean addUser(String username, String password, String role) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_USERNAME, username);
        values.put(COLUMN_PASSWORD, password);
        values.put(COLUMN_ROLE, role);

        long result = db.insert(TABLE_USERS, null, values);
        return result != -1;
    }

    public boolean checkUser(String username, String password) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM " + TABLE_USERS + " WHERE " +
                        COLUMN_USERNAME + "=? AND " + COLUMN_PASSWORD + "=?",
                new String[]{username, password});
        boolean exists = cursor.getCount() > 0;
        cursor.close();
        return exists;
    }

    public String getUserRole(String username) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT " + COLUMN_ROLE + " FROM " + TABLE_USERS + " WHERE " + COLUMN_USERNAME + "=?", new String[]{username});
        String role = "user";
        if (cursor != null && cursor.moveToFirst()) {
            role = cursor.getString(0);
            cursor.close();
        }
        return role;
    }

    public int getUserId(String username) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT " + COLUMN_USER_ID + " FROM " + TABLE_USERS + " WHERE " + COLUMN_USERNAME + "=?", new String[]{username});
        int id = -1;
        if (cursor != null && cursor.moveToFirst()) {
            id = cursor.getInt(0);
            cursor.close();
        }
        return id;
    }

    // Brisanje i Izmena naloga
    public void deleteUser(int userId) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_USERS, COLUMN_USER_ID + "=?", new String[]{String.valueOf(userId)});
    }

    public boolean updateUser(int userId, String newUsername, String newPassword) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_USERNAME, newUsername);
        values.put(COLUMN_PASSWORD, newPassword);
        return db.update(TABLE_USERS, values, COLUMN_USER_ID + "=?", new String[]{String.valueOf(userId)}) > 0;
    }

    public Cursor getAllUsers() {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery("SELECT * FROM " + TABLE_USERS, null);
    }

    // RECEPTI METODE

    public boolean addRecipe(String title, String ingredients, String imageUrl, int userId) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_TITLE, title);
        values.put(COLUMN_INGREDIENTS, ingredients);
        values.put(COLUMN_IMAGE, imageUrl); // NOVO
        values.put(COLUMN_USER_FK, userId);
        long result = db.insert(TABLE_RECIPES, null, values);
        db.close();
        return result != -1;
    }

    public ArrayList<Recipe> getAllRecipes() {
        ArrayList<Recipe> recipeList = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();

        // Upit nad tabelom
        Cursor cursor = db.rawQuery("SELECT * FROM " + TABLE_RECIPES, null);

        try {
            if (cursor.moveToFirst()) {
                do {
                    // Izvlačenje podataka koristeći konstruktor:
                    // (int id, String title, String ingredients, int userId)
                    int id = cursor.getInt(cursor.getColumnIndexOrThrow("id"));
                    String title = cursor.getString(cursor.getColumnIndexOrThrow("title"));
                    String ingredients = cursor.getString(cursor.getColumnIndexOrThrow("ingredients"));
                    int userId = cursor.getInt(cursor.getColumnIndexOrThrow("user_id"));

                    // Kreiranje objekta i dodavanje u listu
                    String imageUrl = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_IMAGE));
                    Recipe recipe = new Recipe(id, title, ingredients, imageUrl, userId);
                    recipeList.add(recipe);

                } while (cursor.moveToNext());
            }
        } catch (Exception e) {
            e.printStackTrace(); // U slučaju da neka kolona ne postoji
        } finally {
            // Zatvaranje kursora je obavezno radi performansi
            if (cursor != null && !cursor.isClosed()) {
                cursor.close();
            }
            db.close();
        }

        return recipeList;
    }
    public void deleteRecipe(Recipe recipe) {
        SQLiteDatabase db = this.getWritableDatabase();

        //  ID iz objekta jer je on jedinstven
        db.delete(TABLE_RECIPES, COLUMN_RECIPE_ID + " = ?",
                new String[]{String.valueOf(recipe.getId())});

        db.close();
    }

    public boolean updateRecipe(int id, String newTitle, String newIngredients, String newImageUrl) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_TITLE, newTitle);
        values.put(COLUMN_INGREDIENTS, newIngredients);
        values.put(COLUMN_IMAGE, newImageUrl);

        int result = db.update(TABLE_RECIPES, values, COLUMN_RECIPE_ID + "=?", new String[]{String.valueOf(id)});
        db.close();
        return result > 0;
    }

    // Metoda za vlasnika recepta
    public int getRecipeOwnerId(Recipe recipe) {
        SQLiteDatabase db = this.getReadableDatabase();
        int ownerId = -1;

        // Koristimo ID recepta jer je on nepogrešiv
        Cursor cursor = db.rawQuery("SELECT " + COLUMN_USER_FK + " FROM " + TABLE_RECIPES +
                        " WHERE " + COLUMN_RECIPE_ID + "=?",
                new String[]{String.valueOf(recipe.getId())});

        if (cursor != null) {
            if (cursor.moveToFirst()) {
                ownerId = cursor.getInt(0);
            }
            cursor.close();
        }
        return ownerId;
    }

    // KOMENTARI METODE

    public boolean addComment(String text, int recipeId, int userId) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_COMMENT_TEXT, text);
        values.put(COLUMN_RECIPE_COMMENT_FK, recipeId);
        values.put(COLUMN_USER_COMMENT_FK, userId);

        long result = db.insert(TABLE_COMMENTS, null, values);
        db.close(); // Veoma važno da se zatvori kako bi se podaci upisali
        return result != -1;
    }

    public Cursor getCommentsForRecipe(int recipeId) {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery("SELECT * FROM " + TABLE_COMMENTS + " WHERE " + COLUMN_RECIPE_COMMENT_FK + "=?", new String[]{String.valueOf(recipeId)});
    }

    public void deleteComment(int commentId) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_COMMENTS, COLUMN_COMMENT_ID + "=?", new String[]{String.valueOf(commentId)});
    }

    public String getIngredients(String title) {
        SQLiteDatabase db = this.getReadableDatabase();
        // Tražimo samo kolonu sa sastojcima (npr. COLUMN_INGREDIENTS)
        Cursor cursor = db.rawQuery("SELECT ingredients FROM recipes WHERE title = ?", new String[]{title});

        if (cursor != null && cursor.moveToFirst()) {
            String ingredients = cursor.getString(0);
            cursor.close();
            return ingredients;
        }
        return "";
    }

    public int getRecipeIdByTitle(String title) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT " + COLUMN_RECIPE_ID + " FROM " + TABLE_RECIPES + " WHERE " + COLUMN_TITLE + "=?", new String[]{title});
        int id = -1;
        if (cursor != null && cursor.moveToFirst()) {
            id = cursor.getInt(0);
            cursor.close();
        }
        return id;
    }

    public String getRecipeAuthorName(String recipeTitle) {
        SQLiteDatabase db = this.getReadableDatabase();
        // Spajamo tabele RECEPTI i USERS da vidimo da li korisnik i dalje postoji
        String query = "SELECT u." + COLUMN_USERNAME + " FROM " + TABLE_USERS + " u " +
                "JOIN " + TABLE_RECIPES + " r ON u." + COLUMN_USER_ID + " = r." + COLUMN_USER_FK +
                " WHERE r." + COLUMN_TITLE + "=?";

        Cursor cursor = db.rawQuery(query, new String[]{recipeTitle});

        if (cursor != null && cursor.moveToFirst()) {
            String name = cursor.getString(0);
            cursor.close();
            return name;
        }

        if (cursor != null) cursor.close();
        return "Nalog obrisan"; // Ako nema rezultata, znači da korisnik ne postoji
    }
}