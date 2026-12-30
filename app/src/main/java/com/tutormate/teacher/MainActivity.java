
package com.tutormate.teacher;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.*;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

public class MainActivity extends Activity {

    private FirebaseAuth auth;
    private LinearLayout root;
    private int navy = Color.rgb(24, 48, 82);
    private int blue = Color.rgb(48, 105, 180);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        auth = FirebaseAuth.getInstance();

        if (auth.getCurrentUser() != null) {
            openHome();
        } else {
            showLogin();
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private GradientDrawable shape(int color) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(24);
        return bg;
    }

    private TextView text(String value, int size, int color) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER_VERTICAL);
        return t;
    }

    private void showLogin() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        layout.setPadding(28, 30, 28, 30);
        layout.setBackgroundColor(Color.rgb(244, 247, 252));

        TextView title = text("TutorMate", 34, navy);
        title.setTypeface(null, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        layout.addView(title);

        TextView subtitle = text(
            "TEACHER / STUDENT LOGIN", 16, blue);
        subtitle.setGravity(Gravity.CENTER);
        layout.addView(subtitle);

        EditText email = new EditText(this);
        email.setHint("Email or Student ID");
        email.setSingleLine(true);
        email.setInputType(33);
        email.setBackground(shape(Color.WHITE));
        email.setPadding(20, 12, 20, 12);

        LinearLayout.LayoutParams fieldParams =
            new LinearLayout.LayoutParams(-1, dp(56));
        fieldParams.setMargins(0, 35, 0, 14);
        layout.addView(email, fieldParams);

        EditText password = new EditText(this);
        password.setHint("Password");
        password.setSingleLine(true);
        password.setInputType(129);
        password.setBackground(shape(Color.WHITE));
        password.setPadding(20, 12, 20, 12);
        layout.addView(password, fieldParams);

        Button login = new Button(this);
        login.setText("LOGIN");
        login.setTextColor(Color.WHITE);
        login.setBackground(shape(navy));

        LinearLayout.LayoutParams btnParams =
            new LinearLayout.LayoutParams(-1, dp(56));
        btnParams.setMargins(0, 25, 0, 0);
        layout.addView(login, btnParams);

        TextView status = text("", 14, Color.RED);
        status.setGravity(Gravity.CENTER);
        layout.addView(status);

        login.setOnClickListener(v -> {
            String e = email.getText().toString().trim();
            String p = password.getText().toString();

            if (e.isEmpty() || p.isEmpty()) {
                status.setText("Enter email and password");
                return;
            }

            login.setEnabled(false);
            status.setText("Signing in...");

            String loginEmail = e.contains("@") ? e
                : e.toLowerCase(java.util.Locale.ROOT) + StudentsActivity.STUDENT_DOMAIN;

            auth.signInWithEmailAndPassword(loginEmail, p)
                .addOnCompleteListener(task -> {
                    login.setEnabled(true);

                    if (task.isSuccessful()) {
                        openHome();
                    } else {
                        status.setText(
                            "Login failed. Check your details.");
                    }
                });
        });

        setContentView(layout);
    }

    private void openHome() {
        String email = auth.getCurrentUser().getEmail();
        if (email != null && email.endsWith(StudentsActivity.STUDENT_DOMAIN)) {
            showStudent();
        } else {
            showDashboard();
        }
    }

    private void showStudent() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFitsSystemWindows(true);
        scroll.setBackgroundColor(Color.rgb(244, 247, 252));
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(20), dp(16), dp(20));
        box.addView(text("My Profile", 26, navy));
        TextView info = text("Loading...", 18, Color.DKGRAY);
        box.addView(info);
        Button logout = new Button(this);
        logout.setText("LOG OUT");
        logout.setOnClickListener(v -> {
            auth.signOut();
            showLogin();
        });
        box.addView(logout);
        scroll.addView(box);
        setContentView(scroll);

        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.collection("studentAccounts").document(auth.getCurrentUser().getUid()).get()
            .addOnSuccessListener(this, account -> {
                String teacherId = account.getString("teacherId");
                String docId = account.getString("studentDocId");
                if (teacherId == null || docId == null) {
                    info.setText("Account not linked. Contact your teacher.");
                    return;
                }
                db.collection("teachers").document(teacherId)
                    .collection("students").document(docId).get()
                    .addOnSuccessListener(this, d -> {
                        if (!d.exists()) {
                            info.setText("Record not found. Contact your teacher.");
                            return;
                        }
                        info.setText("Name: " + d.getString("name")
                            + "\nID: " + d.getString("studentId")
                            + "\nClass: " + d.getString("className")
                            + "\nRoll: " + d.getString("roll"));
                    })
                    .addOnFailureListener(this, x -> info.setText("Could not load: " + x.getMessage()));
            })
            .addOnFailureListener(this, x -> info.setText("Could not load: " + x.getMessage()));
    }

    private void showDashboard() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFitsSystemWindows(true);
        scroll.setBackgroundColor(Color.rgb(244, 247, 252));

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(20, 25, 20, 25);
        root.setBackgroundColor(Color.rgb(244, 247, 252));

        TextView title = text("TutorMate", 30, navy);
        title.setTypeface(null, Typeface.BOLD);
        root.addView(title);

        TextView welcome = text(
            "Teacher Dashboard", 17, blue);
        root.addView(welcome);

        addCard("👨‍🎓  Students",
                "Manage and add students");
        addCard("📅  Attendance",
                "Daily student attendance");
        addCard("📝  Examinations",
                "Create and manage exams");
        addCard("📊  Results",
                "Marks and progress reports");
        addCard("📚  Study Materials",
                "Notes, sheets and PDFs");
        addCard("📢  Notices",
                "Send notices to students");
        addCard("📋  Assignments",
                "Homework and submissions");
        addCard("⚙️  Settings",
                "App and account settings");

        Button logout = new Button(this);
        logout.setText("LOG OUT");
        root.addView(logout);

        logout.setOnClickListener(v -> {
            auth.signOut();
            showLogin();
        });

        scroll.addView(root);
        setContentView(scroll);
    }

    private void addCard(String heading, String description) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(20), dp(16), dp(20), dp(16));
        card.setBackground(shape(Color.WHITE));

        TextView h = text(heading, 19, navy);
        h.setTypeface(null, Typeface.BOLD);
        card.addView(h);

        TextView d = text(description, 14, Color.DKGRAY);
        card.addView(d);

        LinearLayout.LayoutParams params =
            new LinearLayout.LayoutParams(-1, -2);
        params.setMargins(0, 14, 0, 0);
        root.addView(card, params);

        if (heading.endsWith("Students")) {
            card.setOnClickListener(v ->
                startActivity(new Intent(this, StudentsActivity.class)));
        } else {
            card.setOnClickListener(v ->
                Toast.makeText(this, "Coming soon", Toast.LENGTH_SHORT).show());
        }
    }
}
