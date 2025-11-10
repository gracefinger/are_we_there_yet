package com.example.arewethereyet;

import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.RecyclerView;

public class ISpySpy extends AppCompatActivity {

    private Spinner colorSpinner;
    private RecyclerView recyclerView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.i_spy_spy);

        colorSpinner=findViewById(R.id.colorSpinner);
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                this,
                R.array.colors,
                android.R.layout.simple_spinner_item
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        colorSpinner.setAdapter(adapter);

        colorSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String selected = parent.getItemAtPosition(position).toString();
                int colorResId;
                switch (selected) {
                    case "red":
                        colorResId = R.color.red;
                        break;
                    case "orange":
                        colorResId = R.color.orange;
                        break;
                    case "yellow":
                        colorResId = R.color.yellow;
                        break;
                    case "green":
                        colorResId = R.color.green;
                        break;
                    case "blue":
                        colorResId = R.color.blue;
                        break;
                    case "purple":
                        colorResId = R.color.purple;
                        break;
                    case "black":
                        colorResId = R.color.black;
                        break;
                    case "white":
                        colorResId = R.color.white;
                        break;
                    case "gray":
                        colorResId = R.color.gray;
                        break;
                    default:
                        colorResId = android.R.color.transparent;
                        break;
                }
                colorSpinner.setBackgroundColor(getResources().getColor(colorResId));
                //Toast.makeText(getApplicationContext(), "Selected: " + selected, Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) { }
        });

        recyclerView = findViewById(R.id.recycler_guesses);
    }

}
