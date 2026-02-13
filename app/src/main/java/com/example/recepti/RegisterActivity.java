package com.example.recepti;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public class RegisterActivity extends AppCompatActivity {

    EditText usernameInput, passwordInput;
    Button btnRegister;
    DatabaseHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.register_activity);

        // Inicijalizacija baze
        dbHelper = new DatabaseHelper(this);

        // Povezivanje elemenata sa XML-om
        usernameInput = findViewById(R.id.regUsernameInput);
        passwordInput = findViewById(R.id.regPasswordInput);
        btnRegister = findViewById(R.id.btnRegisterFinal);
        TextView btnBack = findViewById(R.id.btnBackToLogin);

        btnBack.setOnClickListener(v -> {
            // finish() samo zatvara trenutnu aktivnost i vraća na prethodnu (MainActivity)
            finish();
        });

        btnRegister.setOnClickListener(v -> {
            String user = usernameInput.getText().toString().trim();
            String pass = passwordInput.getText().toString().trim();

            // 1. Provera da li su polja prazna
            if (user.isEmpty() || pass.isEmpty()) {
                Toast.makeText(this, "Molimo popunite sva polja!", Toast.LENGTH_SHORT).show();
            }
            // 2. Provera kompleksnosti lozinke
            else if (!isPasswordValid(pass)) {
                Toast.makeText(this, "Lozinka: min 6 karaktera, početno veliko slovo i bar jedan broj!", Toast.LENGTH_LONG).show();
            }
            else {
                // 3. Pozivamo metodu za upis u SQLite bazu (dodajemo podrazumevanu ulogu "user")
                boolean isInserted = dbHelper.addUser(user, pass, "user");
                if (isInserted) {
                    Toast.makeText(this, "Registracija uspešna!", Toast.LENGTH_SHORT).show();
                    finish(); // Vraća na Login
                } else {
                    Toast.makeText(this, "Greška! Korisničko ime je zauzeto.", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    // METODA Provera pravila za lozinku
    private boolean isPasswordValid(String password) {
        // Pravilo 1 - Minimalno 6 karaktera
        if (password.length() < 6) return false;

        // Pravilo 2 - Prvo slovo mora biti veliko
        if (!Character.isUpperCase(password.charAt(0))) return false;

        // Pravilo 3 - Mora sadržati bar jedan broj
        boolean hasDigit = false;
        for (char c : password.toCharArray()) {
            if (Character.isDigit(c)) {
                hasDigit = true;
                break;
            }
        }
        return hasDigit;
    }
}