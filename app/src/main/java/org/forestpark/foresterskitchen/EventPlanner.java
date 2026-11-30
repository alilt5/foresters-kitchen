package org.forestpark.foresterskitchen;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

public class EventPlanner extends AppCompatActivity {

        private EditText foodTitleText;
        private EditText ingredientsText;
        private Spinner fromDD;
        private Spinner toDD;
        private EditText priceText;
        private EditText dateText;
        private TextView redWarning;
        private DatabaseReference databaseReference;
        private FirebaseAuth mAuth;

        @Override
        protected void onCreate(Bundle savedInstanceState) {
                super.onCreate(savedInstanceState);
                setContentView(R.layout.activity_event_planner);

                foodTitleText = findViewById(R.id.FoodTitleText);
                ingredientsText = findViewById(R.id.IngredientsText);
                fromDD = findViewById(R.id.FromDD);
                toDD = findViewById(R.id.ToDD);
                priceText = findViewById(R.id.PriceText);
                dateText = findViewById(R.id.DateText);
                ImageButton submitBtn = findViewById(R.id.SubmitBtn);
                ImageButton backBtn = findViewById(R.id.BackBtn);

                databaseReference = FirebaseDatabase.getInstance().getReference("menu");
                mAuth = FirebaseAuth.getInstance();

                ArrayAdapter<CharSequence> fromAdapter = ArrayAdapter.createFromResource(this, R.array.FromDrDw, R.layout.spinner_list);
                fromAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                fromDD.setAdapter(fromAdapter);

                ArrayAdapter<CharSequence> toAdapter = ArrayAdapter.createFromResource(this, R.array.ToDrDw, R.layout.spinner_list);
                toAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                toDD.setAdapter(toAdapter);

                ImageButton fDBtn = findViewById(R.id.FDBtn);
                fDBtn.setOnClickListener(v -> {
                        Intent intent = new Intent(EventPlanner.this, FoodDeletionActivity.class);
                        startActivity(intent);
                });

                backBtn.setOnClickListener(v -> {
                        Intent intent = new Intent(EventPlanner.this, MainActivity.class);
                        startActivity(intent);
                        finish();
                });

                submitBtn.setOnClickListener(v -> {
                        String foodTitle = foodTitleText.getText().toString().trim();
                        String ingredients = ingredientsText.getText().toString().trim();
                        String fromTime = fromDD.getSelectedItem().toString();
                        String toTime = toDD.getSelectedItem().toString();
                        String priceStr = priceText.getText().toString().trim();
                        String date = dateText.getText().toString().trim();

                        if (TextUtils.isEmpty(foodTitle)) {
                                Toast.makeText(EventPlanner.this, "Please enter a food title", Toast.LENGTH_SHORT).show();
                                return;
                        }

                        if (TextUtils.isEmpty(ingredients)) {
                                Toast.makeText(EventPlanner.this, "Please enter ingredients", Toast.LENGTH_SHORT).show();
                                return;
                        }

                        if (TextUtils.isEmpty(priceStr)) {
                                Toast.makeText(EventPlanner.this, "Please enter a price", Toast.LENGTH_SHORT).show();
                                return;
                        }

                        if (TextUtils.isEmpty(date)) {
                                Toast.makeText(EventPlanner.this, "Please enter a date (MM/DD)", Toast.LENGTH_SHORT).show();
                                return;
                        }

                        if (!date.matches("^(0[1-9]|1[0-2])/(0[1-9]|[12][0-9]|3[01])$")) {
                                Toast.makeText(EventPlanner.this, "Date must be in MM/DD format", Toast.LENGTH_SHORT).show();
                                return;
                        }

                        double price;
                        try {
                                price = Double.parseDouble(priceStr);
                        } catch (NumberFormatException e) {
                                Toast.makeText(EventPlanner.this, "Invalid price format", Toast.LENGTH_SHORT).show();
                                return;
                        }

                        FirebaseUser user = mAuth.getCurrentUser();
                        if (user != null) {
                                String formattedDate = date.replace("/", "-");
                                FoodItem newFoodItem = new FoodItem(foodTitle, ingredients, fromTime, toTime, price);

                                databaseReference.child(formattedDate).setValue(newFoodItem)
                                        .addOnSuccessListener(aVoid -> {
                                                Toast.makeText(EventPlanner.this, "Food item added successfully", Toast.LENGTH_SHORT).show();
                                                Intent intent = new Intent(EventPlanner.this, MainActivity.class);
                                                startActivity(intent);
                                                finish();
                                        })
                                        .addOnFailureListener(e -> {
                                                Log.e("EventPlanner", "Failed to add food item", e);
                                                Toast.makeText(EventPlanner.this, "Failed to add food item: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                        });
                        } else {
                                Toast.makeText(EventPlanner.this, "You must be signed in to add food items.", Toast.LENGTH_SHORT).show();
                        }
                });

        }
}
