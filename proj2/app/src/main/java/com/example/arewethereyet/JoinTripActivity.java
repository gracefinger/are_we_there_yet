package com.example.arewethereyet;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class JoinTripActivity extends AppCompatActivity {

    private EditText tripCodeEditText;
    private Button joinTripButton;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_join_trip);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        tripCodeEditText = findViewById(R.id.tripCodeEditText);
        joinTripButton = findViewById(R.id.joinTripButton);

        joinTripButton.setOnClickListener(v -> {
            String tripCode = tripCodeEditText.getText().toString().trim();
            // TODO: Handle join trip logic here
        });
    }
}