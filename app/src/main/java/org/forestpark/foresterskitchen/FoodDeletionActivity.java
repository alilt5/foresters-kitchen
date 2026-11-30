package org.forestpark.foresterskitchen;

import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import java.util.ArrayList;
import java.util.List;

public class FoodDeletionActivity extends AppCompatActivity {

    private ListView foodListView;
    private ArrayAdapter<String> foodAdapter;
    private List<String> foodTitles = new ArrayList<>();
    private List<String> foodKeys = new ArrayList<>();  // To store the keys (dates) for deletion
    private DatabaseReference menuRef;
    private Button backBtn;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_food_deletion);

        foodListView = findViewById(R.id.foodListView);

        backBtn = findViewById(R.id.EPBackBtn);

        menuRef = FirebaseDatabase.getInstance().getReference("menu"); // Reference to the menu data

        // Load food items from Firebase and display them in the ListView
        loadFoodItems();

        backBtn.setOnClickListener(v -> {
            Intent intent = new Intent(FoodDeletionActivity.this, EventPlanner.class);
            startActivity(intent);
            finish();
        });

        // Set click listener to handle food item clicks
        foodListView.setOnItemClickListener((parent, view, position, id) -> {
            String selectedFoodTitle = foodTitles.get(position);
            showDeleteConfirmationDialog(selectedFoodTitle, foodKeys.get(position));
        });
    }

    // Load food items from Firebase
    private void loadFoodItems() {
        menuRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                foodTitles.clear(); // Clear the list before adding new items
                foodKeys.clear(); // Clear the keys as well

                // Get food titles from Firebase
                for (DataSnapshot dateSnapshot : snapshot.getChildren()) {
                    String dateKey = dateSnapshot.getKey();  // This is the date, e.g., "04-20"
                    String foodTitle = dateSnapshot.child("title").getValue(String.class);  // Get the title (food name)

                    if (foodTitle != null) {
                        foodTitles.add(foodTitle);  // Add the title to the list
                        foodKeys.add(dateKey);  // Add the date key to the list for deletion
                    }
                }

                // Set up the adapter to display food titles in the ListView
                foodAdapter = new ArrayAdapter<>(FoodDeletionActivity.this, android.R.layout.simple_list_item_1, foodTitles);
                foodListView.setAdapter(foodAdapter);
            }

            @Override
            public void onCancelled(DatabaseError error) {
                Toast.makeText(FoodDeletionActivity.this, "Failed to load food items.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    // Show the delete confirmation dialog
    private void showDeleteConfirmationDialog(final String foodTitle, final String foodKey) {
        new AlertDialog.Builder(this)
                .setMessage("Are you sure you want to delete " + foodTitle + "?")
                .setCancelable(false)
                .setPositiveButton("Yes", (dialog, id) -> deleteFoodItem(foodKey))
                .setNegativeButton("No", (dialog, id) -> dialog.dismiss())
                .show();
    }

    // Delete the food item from Firebase
    private void deleteFoodItem(String foodKey) {
        DatabaseReference foodItemRef = menuRef.child(foodKey); // Use the date as the key to delete the entire food entry

        foodItemRef.removeValue().addOnSuccessListener(aVoid -> {
            Toast.makeText(FoodDeletionActivity.this, "Food item deleted successfully", Toast.LENGTH_SHORT).show();
            loadFoodItems(); // Reload the list to reflect the changes
        }).addOnFailureListener(e -> {
            Toast.makeText(FoodDeletionActivity.this, "Failed to delete food item", Toast.LENGTH_SHORT).show();
        });
    }
}
