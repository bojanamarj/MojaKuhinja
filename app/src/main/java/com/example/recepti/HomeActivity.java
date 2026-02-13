package com.example.recepti;

import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.android.volley.Request;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;
import com.bumptech.glide.Glide;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;

public class HomeActivity extends AppCompatActivity {

    private ListView recipeListView;
    private Button btnAddRecipe, btnFetchApi; // Dodato dugme za API
    private DatabaseHelper dbHelper;
    private ArrayList<Recipe> recipeList;
    private String currentUser, userRole;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        // Toolbar setup
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }
        dbHelper = new DatabaseHelper(this);
        recipeListView = findViewById(R.id.recipeListView);
        btnAddRecipe = findViewById(R.id.btnAddRecipe);
        btnFetchApi = findViewById(R.id.btnFetchApi);

        currentUser = getIntent().getStringExtra("USERNAME");
        userRole = getIntent().getStringExtra("ROLE");

        loadRecipes();

        // Logika za gosta
        if ("guest".equals(userRole)) {
            btnAddRecipe.setVisibility(View.GONE);
            if (btnFetchApi != null) btnFetchApi.setVisibility(View.GONE);
        }

        btnAddRecipe.setOnClickListener(v -> showAddRecipeDialog());

        if (btnFetchApi != null) {
            btnFetchApi.setOnClickListener(v -> fetchRandomRecipeFromApi());
        }

        // Klik na stavku liste
        recipeListView.setOnItemClickListener((parent, view, position, id) -> {
            Recipe selectedRecipe = recipeList.get(position);
            if ("guest".equals(userRole)) {
                Toast.makeText(this, "Morate se prijaviti za više detalja!", Toast.LENGTH_LONG).show();
            } else {
                showRecipeOptionsDialog(selectedRecipe);
            }
        });

        // Brisanje na dugi klik (Admin ili Vlasnik)
        recipeListView.setOnItemLongClickListener((parent, view, position, id) -> {
            if ("guest".equals(userRole)) return true;

            Recipe recipe = recipeList.get(position);
            int ownerId = dbHelper.getRecipeOwnerId(recipe);
            int currentUserId = dbHelper.getUserId(currentUser);

            if ("admin".equals(userRole) || ownerId == currentUserId) {
                showDeleteConfirmDialog(recipe);
            } else {
                Toast.makeText(this, "Nemate dozvolu za brisanje!", Toast.LENGTH_SHORT).show();
            }
            return true;
        });
    }

    private void loadRecipes() {
        recipeList = dbHelper.getAllRecipes();

        if (recipeList.isEmpty()) {
            recipeListView.setAdapter(null);
            return;
        }

        // Custom Adapter za prikaz slike, naslova i sastojaka
        ArrayAdapter<Recipe> adapter = new ArrayAdapter<Recipe>(this, R.layout.recipe_item, recipeList) {
            @NonNull
            @Override
            public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
                if (convertView == null) {
                    convertView = getLayoutInflater().inflate(R.layout.recipe_item, parent, false);
                }

                Recipe current = getItem(position);
                TextView tvTitle = convertView.findViewById(R.id.tvRecipeTitleRow);
                TextView tvIng = convertView.findViewById(R.id.tvRecipeIngredientsRow);
                ImageView ivPhoto = convertView.findViewById(R.id.ivRecipeImage);

                if (current != null) {
                    tvTitle.setText(current.getTitle());
                    tvIng.setText(current.getIngredients());

                    // Učitavanje slike sa URL-a

                    Glide.with(getContext())
                            .load(current.getImageUrl())
                            .placeholder(android.R.drawable.ic_menu_gallery)
                            .centerCrop() // Sece sliku da popuni kvadrat
                            .into(ivPhoto);
                }
                return convertView;
            }
        };
        recipeListView.setAdapter(adapter);
    }

    private void fetchRandomRecipeFromApi() {
        String apiKey = "566554242a3242c6ac310b47c81e9f06";
        String url = "https://api.spoonacular.com/recipes/random?number=1&apiKey=" + apiKey;

        StringRequest stringRequest = new StringRequest(Request.Method.GET, url,
                response -> {
                    try {
                        JSONObject jsonObject = new JSONObject(response);
                        JSONArray recipes = jsonObject.getJSONArray("recipes");
                        JSONObject recipeJson = recipes.getJSONObject(0);

                        String title = recipeJson.getString("title");
                        String imageUrl = recipeJson.getString("image");
                        // Čistimo HTML tagove iz instrukcija ako ih ima
                        String instructions = recipeJson.optString("instructions", "No instructions available.")
                                .replaceAll("<[^>]*>", "");

                        int userId = dbHelper.getUserId(currentUser);
                        dbHelper.addRecipe(title, instructions, imageUrl, userId);

                        loadRecipes();
                        Toast.makeText(this, "Dodato sa neta: " + title, Toast.LENGTH_SHORT).show();
                    } catch (JSONException e) {
                        e.printStackTrace();
                    }
                },
                error -> Toast.makeText(this, "API Greška!", Toast.LENGTH_SHORT).show()
        );
        Volley.newRequestQueue(this).add(stringRequest);
    }

    private void showAddRecipeDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_add_recipe, null);
        builder.setView(dialogView);

        EditText etTitle = dialogView.findViewById(R.id.etRecipeTitle);
        EditText etIngredients = dialogView.findViewById(R.id.etRecipeIngredients);
        EditText etImgUrl = dialogView.findViewById(R.id.etRecipeImageUrl);
        Button btnSave = dialogView.findViewById(R.id.btnSaveRecipe);
        AlertDialog dialog = builder.create();
        btnSave.setOnClickListener(v -> {
            String title = etTitle.getText().toString().trim();
            String ingredients = etIngredients.getText().toString().trim();
            String imageUrl = etImgUrl.getText().toString().trim(); // Uzimamo URL
            if (imageUrl.isEmpty()) {
                imageUrl = "";
            }
            if (!title.isEmpty() && !ingredients.isEmpty()) {
                int userId = dbHelper.getUserId(currentUser);

                // Ako je polje za sliku prazno, možemo staviti neku "default" sliku
                // ili ostaviti prazno pa će Glide učitati placeholder
                if (dbHelper.addRecipe(title, ingredients, imageUrl, userId)) {
                    Toast.makeText(this, "Recept dodat!", Toast.LENGTH_SHORT).show();
                    loadRecipes();
                    dialog.dismiss();
                }
            } else {
                Toast.makeText(this, "Naslov i sastojci su obavezni!", Toast.LENGTH_SHORT).show();
            }
        });
        dialog.show();
    }

    private void showRecipeOptionsDialog(Recipe recipe) {
        int currentUserId = dbHelper.getUserId(currentUser);
        ArrayList<String> options = new ArrayList<>();
        options.add("Pogledaj komentare");

        boolean canEdit = "admin".equals(userRole) || recipe.getUserId() == currentUserId;
        if (canEdit) options.add("Izmeni recept");

        new AlertDialog.Builder(this)
                .setTitle(recipe.getTitle())
                .setItems(options.toArray(new String[0]), (dialog, which) -> {
                    String choice = options.get(which);
                    if (choice.equals("Pogledaj komentare")) {
                        Intent intent = new Intent(this, CommentsActivity.class);
                        intent.putExtra("RECIPE_ID", recipe.getId());
                        intent.putExtra("RECIPE_TITLE", recipe.getTitle());
                        intent.putExtra("USERNAME", currentUser);
                        intent.putExtra("ROLE", userRole);
                        startActivity(intent);
                    } else if (choice.equals("Izmeni recept")) {
                        showUpdateRecipeDialog(recipe);
                    }
                }).show();
    }

    private void showUpdateRecipeDialog(Recipe recipe) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_add_recipe, null);
        builder.setView(dialogView);

        EditText etTitle = dialogView.findViewById(R.id.etRecipeTitle);
        EditText etIngredients = dialogView.findViewById(R.id.etRecipeIngredients);
        EditText etImgUrl = dialogView.findViewById(R.id.etRecipeImageUrl);
        Button btnSave = dialogView.findViewById(R.id.btnSaveRecipe);
        TextView tvHeader = dialogView.findViewById(R.id.tvDialogHeader);

        if (tvHeader != null) tvHeader.setText("Izmena recepta");

        // POPUNJAVANJE STARIM PODACIMA
        etTitle.setText(recipe.getTitle());
        etIngredients.setText(recipe.getIngredients());
        etImgUrl.setText(recipe.getImageUrl());

        AlertDialog dialog = builder.create();

        btnSave.setOnClickListener(v -> {
            String newTitle = etTitle.getText().toString().trim();
            String newIngredients = etIngredients.getText().toString().trim();
            String newImageUrl = etImgUrl.getText().toString().trim(); // Uzimamo novi link

            if (!newTitle.isEmpty() && !newIngredients.isEmpty()) {
                // Šaljemo sve podatke u bazu (uključujući i novi link)
                boolean isUpdated = dbHelper.updateRecipe(recipe.getId(), newTitle, newIngredients, newImageUrl);

                if (isUpdated) {
                    Toast.makeText(this, "Uspešno izmenjeno!", Toast.LENGTH_SHORT).show();
                    loadRecipes(); // Osveži listu da se vidi nova slika
                    dialog.dismiss();
                } else {
                    Toast.makeText(this, "Greška pri čuvanju!", Toast.LENGTH_SHORT).show();
                }
            }
        });

        dialog.show();
    }

    private void showDeleteConfirmDialog(Recipe recipe) {
        new AlertDialog.Builder(this)
                .setTitle("Brisanje")
                .setMessage("Obrisati " + recipe.getTitle() + "?")
                .setPositiveButton("Da", (d, w) -> {
                    dbHelper.deleteRecipe(recipe);
                    loadRecipes();
                })
                .setNegativeButton("Ne", null).show();
    }

    private void logout() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);

        MenuItem profileItem = menu.findItem(R.id.action_profile);
        MenuItem usersItem = menu.findItem(R.id.action_users_list);
        MenuItem logoutItem = menu.findItem(R.id.action_logout); // Pronalazimo stavku za Logout

        if ("guest".equals(userRole)) {
            // Sakrivamo profil i listu korisnika
            if (profileItem != null) profileItem.setVisible(false);
            if (usersItem != null) usersItem.setVisible(false);


            if (logoutItem != null) {
                logoutItem.setTitle("Prijavi se");
            }
        } else {
            // Ako je ulogovan korisnik, proveravamo da li je admin za listu korisnika
            if (usersItem != null) {
                usersItem.setVisible("admin".equals(userRole));
            }
        }

        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_logout) { logout(); return true; }
        if (id == R.id.action_profile) { showProfileDialog(); return true; }
        if (id == R.id.action_users_list) { showUsersListDialog(); return true; }
        return super.onOptionsItemSelected(item);
    }
    private void showProfileDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Moj Profil: " + currentUser);

        // Koristim isti layout kao za dodavanje recepta radi jednostavnosti
        View view = getLayoutInflater().inflate(R.layout.dialog_add_recipe, null);

        EditText etUser = view.findViewById(R.id.etRecipeTitle);
        EditText etPass = view.findViewById(R.id.etRecipeIngredients);
        Button btnUpdate = view.findViewById(R.id.btnSaveRecipe);
        TextView tvHeader = view.findViewById(R.id.tvDialogHeader);

        if (tvHeader != null) tvHeader.setText("Ažuriraj profil");
        etUser.setText(currentUser);
        etPass.setHint("Nova lozinka");
        btnUpdate.setText("Sačuvaj izmene");

        builder.setView(view);
        AlertDialog dialog = builder.create();

        btnUpdate.setOnClickListener(v -> {
            String newUser = etUser.getText().toString().trim();
            String newPass = etPass.getText().toString().trim();
            int uid = dbHelper.getUserId(currentUser);

            if (!newUser.isEmpty() && !newPass.isEmpty()) {
                if (dbHelper.updateUser(uid, newUser, newPass)) {
                    Toast.makeText(this, "Ažurirano. Prijavite se ponovo.", Toast.LENGTH_LONG).show();
                    logout();
                }
            } else {
                Toast.makeText(this, "Sva polja moraju biti popunjena!", Toast.LENGTH_SHORT).show();
            }
        });

        builder.setNeutralButton("OBRIŠI NALOG", (d, w) -> {
            new AlertDialog.Builder(this)
                    .setTitle("Potvrda")
                    .setMessage("Da li ste sigurni da želite da obrišete svoj nalog?")
                    .setPositiveButton("Da", (d2, w2) -> {
                        dbHelper.deleteUser(dbHelper.getUserId(currentUser));
                        logout();
                    })
                    .setNegativeButton("Ne", null).show();
        });
        dialog.show();
    }

    private void showUsersListDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Upravljanje korisnicima");

        ArrayList<String> userNames = new ArrayList<>();
        ArrayList<Integer> userIds = new ArrayList<>();

        // Uzimam sve iz baze preko kursora
        Cursor cursor = dbHelper.getAllUsers();
        if (cursor != null) {
            while (cursor.moveToNext()) {
                int id = cursor.getInt(0); // COLUMN_USER_ID
                String name = cursor.getString(1); // COLUMN_USERNAME
                String role = cursor.getString(3); // COLUMN_ROLE

                if (!name.equals(currentUser)) { // Admin ne vidi sebe u listi za brisanje
                    userIds.add(id);
                    userNames.add(name + " (" + role + ")");
                }
            }
            cursor.close();
        }

        builder.setItems(userNames.toArray(new String[0]), (dialog, which) -> {
            int selectedId = userIds.get(which);
            String selectedName = userNames.get(which).split(" ")[0];

            // Opcije za admina nad tim korisnikom
            String[] adminOptions = {"Obriši korisnika"};
            new AlertDialog.Builder(this)
                    .setTitle("Opcije za: " + selectedName)
                    .setItems(adminOptions, (d, opt) -> {
                        if (opt == 0) {
                            dbHelper.deleteUser(selectedId);
                            Toast.makeText(this, "Korisnik obrisan", Toast.LENGTH_SHORT).show();
                        }
                    }).show();
        });

        builder.setPositiveButton("Zatvori", null);
        builder.show();
    }
}