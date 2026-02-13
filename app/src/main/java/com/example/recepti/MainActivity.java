package com.example.recepti;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class MainActivity extends AppCompatActivity {

    EditText usernameInput, passwordInput;
    Button btnLogin, btnGuest; // Dodato btnGuest
    TextView btnGoToRegister;
    DatabaseHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        // Inicijalizacija baze
        dbHelper = new DatabaseHelper(this);

        // Povezivanje sa XML-om
        usernameInput = findViewById(R.id.usernameInput);
        passwordInput = findViewById(R.id.passwordInput);
        btnLogin = findViewById(R.id.btnLogin);
        btnGoToRegister = findViewById(R.id.btnGoToRegister);

        // Povezivanje dugmeta za goste
        btnGuest = findViewById(R.id.btnGuestMode);

        // Rešavanje padding-a za EdgeToEdge
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Logika za klik na dugme PRIJAVI SE
        btnLogin.setOnClickListener(v -> {
            String user = usernameInput.getText().toString().trim();
            String pass = passwordInput.getText().toString().trim();

            if (dbHelper.checkUser(user, pass)) {
                String role = dbHelper.getUserRole(user);

                if (role.equals("admin")) {
                    Toast.makeText(this, "Dobrodošao, Admin!", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(this, "Uspešna prijava!", Toast.LENGTH_SHORT).show();
                }

                Intent intent = new Intent(MainActivity.this, HomeActivity.class);
                intent.putExtra("USERNAME", user);
                intent.putExtra("ROLE", role);
                startActivity(intent);
                finish();
            }
            else {
                Toast.makeText(this, "Pogrešno korisničko ime ili lozinka", Toast.LENGTH_SHORT).show();
            }
        });

        //Logika za Gost režim
        btnGuest.setOnClickListener(v -> {
            Toast.makeText(this, "Ulazite kao gost...", Toast.LENGTH_SHORT).show();
            Intent intent = new Intent(MainActivity.this, HomeActivity.class);
            intent.putExtra("USERNAME", "Gost");
            intent.putExtra("ROLE", "guest"); // Šaljemo ulogu 'guest'
            startActivity(intent);
            finish();
        });

        // PRELAZAK NA EKRAN ZA REGISTRACIJU
        btnGoToRegister.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, RegisterActivity.class);
            startActivity(intent);
        });
    }
}