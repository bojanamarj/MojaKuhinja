package com.example.recepti;

import static com.example.recepti.DatabaseHelper.COLUMN_COMMENT_ID;
import static com.example.recepti.DatabaseHelper.COLUMN_COMMENT_TEXT;

import android.database.Cursor;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import java.util.ArrayList;

public class CommentsActivity extends AppCompatActivity {

    private DatabaseHelper dbHelper;
    private String recipeTitle, currentUser, userRole;
    private int currentRecipeId; // Globalni id da ne bismo stalno pitali bazu

    private ArrayList<String> commentsList;
    private ArrayList<Integer> commentIds;
    private ArrayAdapter<String> adapter;
    private ListView listView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_comments);

        dbHelper = new DatabaseHelper(this);

        // PRIMANJE PODATAKA IZ INTENTA
        // Koristimo RECIPE_ID da zna cije komentare treba da povuce
        currentRecipeId = getIntent().getIntExtra("RECIPE_ID", -1);
        recipeTitle = getIntent().getStringExtra("RECIPE_TITLE");
        // da znamo ko je trenutno ulogovan
        currentUser = getIntent().getStringExtra("USERNAME");
        userRole = getIntent().getStringExtra("ROLE");

        // Ako ID slučajno nije prošao, nadjemo ga preko naslova
        if (currentRecipeId == -1 && recipeTitle != null) {
            currentRecipeId = dbHelper.getRecipeIdByTitle(recipeTitle);
        }

        // TOOLBAR SETUP
        Toolbar toolbar = findViewById(R.id.toolbarComments);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Komentari");
        }

        // UI SETUP
        TextView tvTitle = findViewById(R.id.tvRecipeTitleComments);
        tvTitle.setText("Komentari za: " + (recipeTitle != null ? recipeTitle : "Recept"));

        listView = findViewById(R.id.commentsListView);
        EditText etComment = findViewById(R.id.etNewComment);
        Button btnSend = findViewById(R.id.btnSendComment);

        loadComments();

        // DUGME ZA SLANJE
        btnSend.setOnClickListener(v -> {
            String text = etComment.getText().toString().trim();

            // Provera da li imamo sve potrebne podatke pre upisa
            if (!text.isEmpty() && currentRecipeId != -1 && currentUser != null) {
                int uId = dbHelper.getUserId(currentUser);

                // "Ime: Tekst"
                boolean success = dbHelper.addComment(currentUser + ": " + text, currentRecipeId, uId);

                if (success) {
                    etComment.setText("");
                    loadComments(); // Osvežava listu
                    Toast.makeText(this, "Komentar dodat", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(this, "Greška pri čuvanju", Toast.LENGTH_SHORT).show();
                }
            } else {
                Toast.makeText(this, "Unesite tekst ili proverite ID", Toast.LENGTH_SHORT).show();
            }
        });

        // BRISANJE (Admin)
        listView.setOnItemLongClickListener((parent, view, position, id) -> {
            if ("admin".equals(userRole) && !commentIds.isEmpty()) {
                int commentIdToDelete = commentIds.get(position);
                showDeleteConfirmation(commentIdToDelete);
            }
            return true;
        });
    }

    private void loadComments() {
        commentsList = new ArrayList<>();
        commentIds = new ArrayList<>();

        Cursor cursor = dbHelper.getCommentsForRecipe(currentRecipeId);

        if (cursor != null) {
            try {
                if (cursor.moveToFirst()) {
                    int idIndex = cursor.getColumnIndexOrThrow(COLUMN_COMMENT_ID);
                    int textIndex = cursor.getColumnIndexOrThrow(COLUMN_COMMENT_TEXT);

                    do {
                        commentIds.add(cursor.getInt(idIndex));
                        commentsList.add(cursor.getString(textIndex));
                    } while (cursor.moveToNext());
                }
            } catch (Exception e) {
                e.printStackTrace();
            } finally {
                cursor.close();
            }
        }

        // Logika za praznu listu
        if (commentsList.isEmpty()) {
            commentsList.add("Još uvek nema komentara.");
            // Onemogućavamo klikove ako je lista prazna
            listView.setEnabled(false);
        } else {
            listView.setEnabled(true);
        }

        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, commentsList);
        listView.setAdapter(adapter); // osvezavamo listu
    }

    private void showDeleteConfirmation(int commentId) {
        new AlertDialog.Builder(this)
                .setTitle("Brisanje komentara")
                .setMessage("Da li ste sigurni da želite da obrišete ovaj komentar?")
                .setPositiveButton("Da", (dialog, which) -> {
                    dbHelper.deleteComment(commentId);
                    loadComments(); // Ponovo učitaj listu nakon brisanja
                    Toast.makeText(this, "Komentar je obrisan", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Otkaži", null)
                .show();
    }

    @Override
    public boolean onSupportNavigateUp() { // dugme za nazad
        onBackPressed();
        return true;
    }
}