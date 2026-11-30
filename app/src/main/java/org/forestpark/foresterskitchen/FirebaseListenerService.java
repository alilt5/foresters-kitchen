package org.forestpark.foresterskitchen;

import android.app.Service;
import android.content.Intent;
import android.os.IBinder;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.firebase.database.ChildEventListener;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class FirebaseListenerService extends Service {

    private final String TAG = "FirebaseListenerService";

    @Override
    public void onCreate() {
        super.onCreate();
        listenForMenuUpdates();
    }

    private void listenForMenuUpdates() {
        DatabaseReference menuRef = FirebaseDatabase.getInstance().getReference("menu");

        menuRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                final long initialItemCount = snapshot.getChildrenCount();
                final long[] childAddedCount = {0}; // Use array to mutate inside listener

                menuRef.addChildEventListener(new ChildEventListener() {
                    @Override
                    public void onChildAdded(@NonNull DataSnapshot snapshot, @Nullable String previousChildName) {
                        childAddedCount[0]++;

                        if (childAddedCount[0] > initialItemCount) {
                            FoodItem newItem = snapshot.getValue(FoodItem.class);
                            if (newItem != null) {
                                try {
                                    double price = newItem.getPrice();
                                    NotificationUtils.sendFoodNotification(
                                            getApplicationContext(),
                                            newItem.getTitle(),
                                            newItem.getIngredients(),
                                            newItem.getFromTime(),
                                            newItem.getToTime(),
                                            price
                                    );
                                } catch (NumberFormatException e) {
                                    e.printStackTrace();
                                }
                            }
                        }
                    }

                    @Override public void onChildChanged(@NonNull DataSnapshot snapshot, @Nullable String previousChildName) {}
                    @Override public void onChildRemoved(@NonNull DataSnapshot snapshot) {}
                    @Override public void onChildMoved(@NonNull DataSnapshot snapshot, @Nullable String previousChildName) {}
                    @Override public void onCancelled(@NonNull DatabaseError error) {}
                });
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e("Firebase", "Initial snapshot failed: " + error.getMessage());
            }
        });

    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
