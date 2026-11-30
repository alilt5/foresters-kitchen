package org.forestpark.foresterskitchen;

import android.Manifest;
import android.app.DatePickerDialog;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.text.SpannableString;
import android.text.style.StrikethroughSpan;
import android.util.Log;
import android.util.TypedValue;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.ChildEventListener;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import com.google.firebase.messaging.FirebaseMessaging;

public class MainActivity extends AppCompatActivity {

    private static final int CART_ITEM_LIMIT = 10;
    private static final long ADD_TO_CART_TIMEOUT = 5000;

    private TextView dateTextViewToday;
    private TextView foodHeaderTextViewToday;
    private TextView foodDescTextViewToday;
    private TextView ingredientsTextViewToday;
    private TextView dateTextViewTomorrow;
    private TextView foodHeaderTextViewTomorrow;
    private TextView foodDescTextViewTomorrow;
    private TextView ingredientsTextViewTomorrow;
    private Button prevButton;
    private Button nextButton;
    private ImageButton selectDateBtn;
    private ImageButton monthRibbonBtn;
    private ImageButton eventPlannerButton;
    private Button confirmButtonToday;
    private Button confirmButtonTomorrow;
    private ImageView cartScreen;
    private LinearLayout cartItemsLayout;
    private ImageButton cartBackButton;
    private ImageButton cartClearButton;
    private TextView emptyCartTextView;
    private ImageButton signOutButton;
    private List<String> allowedEmails;

    private Calendar calendarToday;
    private Calendar calendarTomorrow;
    private SimpleDateFormat dateFormat;
    private String currentFoodTitleToday = null;
    private String currentFoodTitleTomorrow = null;
    private boolean isAddToCartPromptToday = false;
    private boolean isAddToCartPromptTomorrow = false;
    private final Handler handler = new Handler();
    private final List<String> cartItems = new ArrayList<>();
    private Runnable resetPromptRunnableToday;
    private Runnable resetPromptRunnableTomorrow;
    private DatabaseReference databaseReference;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        String allowedEmailsString = getString(R.string.allowed_emails);
        allowedEmails = Arrays.asList(allowedEmailsString.split(",\\s*"));

        eventPlannerButton = findViewById(R.id.HelpButton);

        // Check the current user and decide whether to show the button
        checkUserAndDisplayButton();

        selectDateBtn = findViewById(R.id.DateSelButton);
        dateTextViewToday = findViewById(R.id.Date1);
        foodHeaderTextViewToday = findViewById(R.id.FoodHeader);
        foodDescTextViewToday = findViewById(R.id.FoodDesc);
        ingredientsTextViewToday = findViewById(R.id.Ingredients);
        dateTextViewTomorrow = findViewById(R.id.Date2);
        foodHeaderTextViewTomorrow = findViewById(R.id.FoodHeader2);
        foodDescTextViewTomorrow = findViewById(R.id.FoodDesc2);
        ingredientsTextViewTomorrow = findViewById(R.id.Ingredients2);
        prevButton = findViewById(R.id.PrevBtn);
        nextButton = findViewById(R.id.NextBtn);
        monthRibbonBtn = findViewById(R.id.MonthRibbonBtn);
        confirmButtonToday = findViewById(R.id.ConfirmButton);
        confirmButtonTomorrow = findViewById(R.id.ConfirmButton2);
        cartScreen = findViewById(R.id.CartScreen);
        cartItemsLayout = findViewById(R.id.CartItems);
        cartBackButton = findViewById(R.id.CartBackButton);
        cartClearButton = findViewById(R.id.CartClearButton);
        emptyCartTextView = findViewById(R.id.EmptyCartText);
        signOutButton = findViewById(R.id.RefreshButton);

        FirebaseMessaging.getInstance().subscribeToTopic("all")
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Log.d("FCM", "Subscribed to topic");
                    } else {
                        Log.e("FCM", "Subscription failed");
                    }
                });

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    "food_notifications",
                    "Food Alerts",
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("Notifies when a new food item is added");

            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }


        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
            }
        }


        databaseReference = FirebaseDatabase.getInstance().getReference("menu");
        setMonthImage();

        calendarToday = Calendar.getInstance();
        calendarTomorrow = Calendar.getInstance();
        calendarTomorrow.add(Calendar.DAY_OF_YEAR, 1);
        dateFormat = new SimpleDateFormat("MM-dd", Locale.getDefault());
        updateDateDisplay();
        updateFoodDisplay(dateFormat.format(calendarToday.getTime()), true);
        updateFoodDisplay(dateFormat.format(calendarTomorrow.getTime()), false);

        toggleCartVisibility(false);
        cartBackButton.setOnClickListener(v -> toggleCartVisibility(false));
        cartClearButton.setOnClickListener(v -> clearCart());
        cartItemsLayout.removeAllViews();
        updateCartDisplay();

        selectDateBtn.setOnClickListener(v -> { showDatePickerDialog();
        });

        // Set up the Sign-Out button click listener
        signOutButton.setOnClickListener(v -> {
            signOut();
        });

        eventPlannerButton.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, EventPlanner.class);
            startActivity(intent);
        });

        prevButton.setOnClickListener(v -> {
            if (!isAddToCartPromptToday && !isAddToCartPromptTomorrow) {
                if (resetPromptRunnableToday != null)
                    handler.removeCallbacks(resetPromptRunnableToday);
                if (resetPromptRunnableTomorrow != null)
                    handler.removeCallbacks(resetPromptRunnableTomorrow);
                calendarToday.add(Calendar.DAY_OF_YEAR, -1);
                calendarTomorrow.add(Calendar.DAY_OF_YEAR, -1);
                setMonthImage();
                updateDateDisplay();
                updateFoodDisplay(dateFormat.format(calendarToday.getTime()), true);
                updateFoodDisplay(dateFormat.format(calendarTomorrow.getTime()), false);
            } else {
                Toast.makeText(this, "Please confirm or wait for the add to cart prompt to time out.", Toast.LENGTH_SHORT).show();
            }
        });

        nextButton.setOnClickListener(v -> {
            if (!isAddToCartPromptToday && !isAddToCartPromptTomorrow) {
                if (resetPromptRunnableToday != null)
                    handler.removeCallbacks(resetPromptRunnableToday);
                if (resetPromptRunnableTomorrow != null)
                    handler.removeCallbacks(resetPromptRunnableTomorrow);
                calendarToday.add(Calendar.DAY_OF_YEAR, 1);
                calendarTomorrow.add(Calendar.DAY_OF_YEAR, 1);
                setMonthImage();
                updateDateDisplay();
                updateFoodDisplay(dateFormat.format(calendarToday.getTime()), true);
                updateFoodDisplay(dateFormat.format(calendarTomorrow.getTime()), false);
            } else {
                Toast.makeText(this, "Please confirm or wait for the add to cart prompt to time out.", Toast.LENGTH_SHORT).show();
            }
        });

        confirmButtonToday.setOnClickListener(v -> handleAddToCartPrompt(true));
        confirmButtonTomorrow.setOnClickListener(v -> handleAddToCartPrompt(false));

        cartBackButton.setOnClickListener(v -> toggleCartVisibility(false));
        cartClearButton.setOnClickListener(v -> clearCart());

        cartItemsLayout.removeAllViews();
        updateCartDisplay();
    }

    private void updateDateDisplay() {
        // Format the date for display with a slash (MM/dd)
        SimpleDateFormat displayFormat = new SimpleDateFormat("MM/dd", Locale.getDefault());
        dateTextViewToday.setText(displayFormat.format(calendarToday.getTime()));
        dateTextViewTomorrow.setText(displayFormat.format(calendarTomorrow.getTime()));
    }


    private void updateFoodDisplay(String date, boolean isToday) {
        Log.d("MainActivity", "updateFoodDisplay() called for date: " + date + ", isToday: " + isToday);

        TextView headerTextView = isToday ? foodHeaderTextViewToday : foodHeaderTextViewTomorrow;
        TextView descTextView = isToday ? foodDescTextViewToday : foodDescTextViewTomorrow;
        TextView ingredientsTextView = isToday ? ingredientsTextViewToday : ingredientsTextViewTomorrow;

        // Use hyphenated date for Firebase queries
        DatabaseReference dateReference = databaseReference.child(date);
        dateReference.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot dataSnapshot) {
                if (dataSnapshot.exists()) {
                    FoodItem foodItem = dataSnapshot.getValue(FoodItem.class);

                    if (foodItem != null) {
                        headerTextView.setText(foodItem.getTitle());
                        descTextView.setText("Time: " + foodItem.getFromTime() + " - " + foodItem.getToTime() + "\nPrice: $" + String.format("%.2f", foodItem.getPrice()));
                        ingredientsTextView.setText("Ingredients: " + foodItem.getIngredients());
                        ingredientsTextView.setVisibility(View.VISIBLE);
                        if (isToday) {
                            currentFoodTitleToday = foodItem.getTitle();
                            isAddToCartPromptToday = false;
                        } else {
                            currentFoodTitleTomorrow = foodItem.getTitle();
                            isAddToCartPromptTomorrow = false;
                        }
                    } else {
                        setNoFoodMessage(headerTextView, descTextView, isToday);
                        if (isToday) {
                            currentFoodTitleToday = null;
                            isAddToCartPromptToday = false;
                        } else {
                            currentFoodTitleTomorrow = null;
                            isAddToCartPromptTomorrow = false;
                        }
                    }
                } else {
                    setNoFoodMessage(headerTextView, descTextView, isToday);
                    if (isToday) {
                        currentFoodTitleToday = null;
                        isAddToCartPromptToday = false;
                    } else {
                        currentFoodTitleTomorrow = null;
                        isAddToCartPromptTomorrow = false;
                    }
                }
            }

            @Override
            public void onCancelled(DatabaseError databaseError) {
                Log.e("MainActivity", "Firebase data retrieval cancelled: " + databaseError.getMessage());
                setNoFoodMessage(headerTextView, descTextView, isToday);
                if (isToday) {
                    currentFoodTitleToday = null;
                    isAddToCartPromptToday = false;
                } else {
                    currentFoodTitleTomorrow = null;
                    isAddToCartPromptTomorrow = false;
                }
            }
        });
    }

    private void setNoFoodMessage(TextView headerTextView, TextView descTextView, boolean isToday) {
        if (isToday) {
            headerTextView.setText("No Food");
            descTextView.setText("Check the calendar\nfor other days!");
            ingredientsTextViewToday.setText("");
        } else {
            headerTextView.setText("No Food");
            descTextView.setText("Check the calendar\nfor other days!");
            ingredientsTextViewTomorrow.setText("");
        }
    }


    private void handleAddToCartPrompt(boolean isToday) {
        TextView headerTextView = isToday ? foodHeaderTextViewToday : foodHeaderTextViewTomorrow;
        TextView descTextView = isToday ? foodDescTextViewToday : foodDescTextViewTomorrow;
        String foodTitleToAdd = isToday ? currentFoodTitleToday : currentFoodTitleTomorrow;
        boolean isPromptActive = isToday ? isAddToCartPromptToday : isAddToCartPromptTomorrow;
        String date = dateFormat.format(isToday ? calendarToday.getTime() : calendarTomorrow.getTime());

        if (foodTitleToAdd != null) {
            if (isPromptActive) {
                if (cartItems.size() < CART_ITEM_LIMIT) {
                    cartItems.add(foodTitleToAdd);
                    updateCartDisplay();
                    toggleCartVisibility(true); // Show cart when an item is added
                    if (isToday) isAddToCartPromptToday = false;
                    else isAddToCartPromptTomorrow = false;
                    updateFoodDisplay(date, isToday); // Reset display
                    // Cancel any pending prompt reset for this day
                    if (isToday && resetPromptRunnableToday != null)
                        handler.removeCallbacks(resetPromptRunnableToday);
                    if (!isToday && resetPromptRunnableTomorrow != null)
                        handler.removeCallbacks(resetPromptRunnableTomorrow);
                } else {
                    Toast.makeText(this, "Cart is full (maximum " + CART_ITEM_LIMIT + " items)", Toast.LENGTH_SHORT).show();
                }
            } else {
                headerTextView.setText("Add To Cart?");
                descTextView.setText("Press Add To Cart\nagain to add item to cart");
                if (isToday) {
                    ingredientsTextViewToday.setVisibility(View.INVISIBLE);
                } else {
                    ingredientsTextViewTomorrow.setVisibility(View.INVISIBLE);
                }
                if (isToday) isAddToCartPromptToday = true;
                else isAddToCartPromptTomorrow = true;

                // Create and store the Runnable
                final TextView finalHeaderTextView = headerTextView;
                final TextView finalDescTextView = descTextView;
                final String finalDate = date;
                final boolean finalIsToday = isToday;

                Runnable resetRunnable = new Runnable() {
                    @Override
                    public void run() {
                        updateFoodDisplay(finalDate, finalIsToday);
                        if (finalIsToday) {
                            ingredientsTextViewToday.setVisibility(View.VISIBLE);
                        } else {
                            ingredientsTextViewTomorrow.setVisibility(View.VISIBLE);
                        }

                        if (finalIsToday) resetPromptRunnableToday = null;
                        else resetPromptRunnableTomorrow = null;
                    }
                };

                if (isToday) {
                    resetPromptRunnableToday = resetRunnable;
                    handler.postDelayed(resetPromptRunnableToday, ADD_TO_CART_TIMEOUT);
                } else {
                    resetPromptRunnableTomorrow = resetRunnable;
                    handler.postDelayed(resetPromptRunnableTomorrow, ADD_TO_CART_TIMEOUT);
                }
            }
        }
    }

    private void addToCartPrompt() {
        Toast.makeText(this, "Add to cart prompt displayed", Toast.LENGTH_SHORT).show();
    }

    private void toggleCartVisibility(boolean show) {
        int visibility = show ? View.VISIBLE : View.INVISIBLE;
        cartScreen.setVisibility(visibility);
        cartItemsLayout.setVisibility(visibility);
        cartBackButton.setVisibility(visibility);
        cartClearButton.setVisibility(visibility);
        emptyCartTextView.setVisibility(show && cartItems.isEmpty() ? View.VISIBLE : View.GONE);

        // Set visibility of confirm buttons based on cart visibility
        confirmButtonToday.setVisibility(show ? View.GONE : View.VISIBLE);
        confirmButtonTomorrow.setVisibility(show ? View.GONE : View.VISIBLE);

        prevButton.setVisibility(visibility == View.VISIBLE ? View.INVISIBLE : View.VISIBLE);
        nextButton.setVisibility(visibility == View.VISIBLE ? View.INVISIBLE : View.VISIBLE);
    }

    private void clearCart() {
        cartItems.clear();
        updateCartDisplay();
        toggleCartVisibility(true); // Keep cart visible, empty text will show
    }

    private void updateCartDisplay() {
        cartItemsLayout.removeAllViews();
        if (cartItems.isEmpty() && cartScreen.getVisibility() == View.VISIBLE) {
            emptyCartTextView.setVisibility(View.VISIBLE);
        } else {
            emptyCartTextView.setVisibility(View.GONE);
            for (int i = 0; i < cartItems.size(); i++) {
                TextView itemTextView = new TextView(this);
                String itemName = "- " + cartItems.get(i);
                SpannableString spannableString = new SpannableString(itemName);

                itemTextView.setText(spannableString);
                itemTextView.setTextSize(18);
                itemTextView.setPadding(16, 8, 16, 8);
                itemTextView.setClickable(true);
                itemTextView.setFocusable(true);
                itemTextView.setTextColor(getResources().getColor(R.color.green));
                Typeface customFont = ResourcesCompat.getFont(this, R.font.aktivgroteskbi);
                itemTextView.setTypeface(customFont);
                itemTextView.setTextSize(TypedValue.COMPLEX_UNIT_PX, 100);

                final String itemToRemove = cartItems.get(i);

                itemTextView.setOnClickListener(v -> {
                    SpannableString struckString = new SpannableString(itemName);
                    struckString.setSpan(new StrikethroughSpan(), 0, itemName.length(), 0);
                    ((TextView) v).setText(struckString);

                    cartItems.remove(itemToRemove);
                    updateCartDisplay();

                    if (cartItems.isEmpty() && cartScreen.getVisibility() == View.VISIBLE) {
                        toggleCartVisibility(true);
                    }
                });
                cartItemsLayout.addView(itemTextView);
            }
        }
    }

    private void signOut() {
        FirebaseAuth mAuth = FirebaseAuth.getInstance();

        // Sign out the current user
        mAuth.signOut();

        // Show confirmation message
        Toast.makeText(MainActivity.this, "Signed out successfully", Toast.LENGTH_SHORT).show();

        // Redirect to the WelcomeActivity (or Login screen)
        Intent intent = new Intent(MainActivity.this, WelcomeActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK); // Clears back stack
        startActivity(intent);
        finish(); // Close the current activity to prevent users from navigating back
    }

    @Override
    public void onStart() {
        super.onStart();
        if (!isInternetAvailable()) {
            Toast.makeText(this, "No internet connection. You cannot use the app without internet.", Toast.LENGTH_LONG).show();

            // Optional: Close the app or redirect to an info screen
            finishAffinity(); // closes the app completely
        }
        checkUserAndDisplayButton();
        // Check if user is signed in (non-null) and update UI accordingly
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) {
            // If the user is not logged in, go to the welcome screen
            Intent intent = new Intent(MainActivity.this, WelcomeActivity.class);
            startActivity(intent);
            finish();
        }
    }

    private void checkUserAndDisplayButton() {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();

        if (currentUser != null) {
            String userEmail = currentUser.getEmail();
            if (allowedEmails.contains(userEmail)) {
                // If the user's email is allowed, show the button
                eventPlannerButton.setVisibility(View.VISIBLE);

                // Set an onClickListener to navigate to EventPlanner when the button is clicked
                eventPlannerButton.setOnClickListener(v -> {
                    // Navigate to EventPlanner
                    // For example, you can start an Intent to the EventPlanner activity:
                    Intent intent = new Intent(MainActivity.this, EventPlanner.class);
                    startActivity(intent);
                    Toast.makeText(MainActivity.this, "Navigating to Event Planner...", Toast.LENGTH_SHORT).show();
                });
            } else {
                // If the user's email is not in the allowed list, ensure the button is hidden
                eventPlannerButton.setVisibility(View.GONE);
            }
        } else {
            // If the user is not logged in, ensure the button is hidden
            eventPlannerButton.setVisibility(View.GONE);
        }
    }

    private void setMonthImage() {
        // Get the current month (1 = January, 2 = February, ..., 12 = December)
        int currentMonth = Calendar.getInstance().get(Calendar.MONTH) + 1;

        // Map the month to the corresponding image resource
        int imageResId = getMonthImageResId(currentMonth);

        // Set the image for the ImageView
        monthRibbonBtn.setImageResource(imageResId);
    }

    private int getMonthImageResId(int month) {
        // Map each month to the corresponding image resource ID
        switch (month) {
            case 1:
                return R.drawable.bgjanribbon;
            case 2:
                return R.drawable.bgfebribbon;
            case 3:
                return R.drawable.bgmarribbon;
            case 4:
                return R.drawable.bgaprribbon;
            case 5:
                return R.drawable.bgmayribbon;
            case 6:
                return R.drawable.bgjunribbon;
            case 7:
                return R.drawable.bgjulribbon;
            case 8:
                return R.drawable.bgaugribbon;
            case 9:
                return R.drawable.bgsepribbon;
            case 10:
                return R.drawable.bgoctribbon;
            case 11:
                return R.drawable.bgnovribbon;
            case 12:
                return R.drawable.bgdecribbon;
            default:
                return R.drawable.bgmonthribbon; // Default image
        }
    }

    private boolean isInternetAvailable() {
        ConnectivityManager connectivityManager = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (connectivityManager != null) {
            NetworkInfo networkInfo = connectivityManager.getActiveNetworkInfo();
            return networkInfo != null && networkInfo.isConnected();
        }
        return false;
    }

    private void showDatePickerDialog() {
        // Get today's date for the default value in the picker
        Calendar calendar = Calendar.getInstance();
        int year = calendar.get(Calendar.YEAR);
        int month = calendar.get(Calendar.MONTH); // January = 0, so we adjust
        int day = calendar.get(Calendar.DAY_OF_MONTH);

        // Create and show the date picker dialog
        DatePickerDialog datePickerDialog = new DatePickerDialog(
                MainActivity.this,
                (view, selectedYear, selectedMonth, selectedDay) -> {
                    // Adjust month (since DatePicker starts from 0 for January)
                    String selectedDate = String.format("%02d/%02d", selectedMonth + 1, selectedDay);

                    // Show a toast with the selected date
                    Toast.makeText(MainActivity.this, "Selected Date: " + selectedDate, Toast.LENGTH_SHORT).show();

                    // Update the TextView with the selected date
                    dateTextViewToday.setText(selectedDate);

                    // Now you can proceed to load and display the data for the selected date
                    loadDataForSelectedDate(selectedDate);
                },
                year, month, day
        );
        datePickerDialog.show();
    }

    private void loadDataForSelectedDate(String date) {
        updateFoodDisplay(date, true);
        updateFoodDisplay(date, false);
        // Example: Display a Toast with the selected date
        Toast.makeText(this, "Loading data for " + date, Toast.LENGTH_SHORT).show();
    }
}
