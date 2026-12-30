
package com.tutormate.teacher;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.*;

import com.google.firebase.auth.FirebaseAuth;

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
            showDashboard();
        } else {
            showLogin();
        }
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
            "TEACHER LOGIN", 16, blue);
        subtitle.setGravity(Gravity.CENTER);
        layout.addView(subtitle);

        EditText email = new EditText(this);
        email.setHint("Email Address");
        email.setSingleLine(true);
        email.setInputType(33);
        email.setBackground(shape(Color.WHITE));
        email.setPadding(20, 12, 20, 12);

        LinearLayout.LayoutParams fieldParams =
            new LinearLayout.LayoutParams(-1, 58);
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
            new LinearLayout.LayoutParams(-1, 58);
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

            auth.signInWithEmailAndPassword(e, p)
                .addOnCompleteListener(task -> {
                    login.setEnabled(true);

                    if (task.isSuccessful()) {
                        showDashboard();
                    } else {
                        status.setText(
                            "Login failed. Check your details.");
                    }
                });
        });

        setContentView(layout);
    }

    private void showDashboard() {
        ScrollView scroll = new ScrollView(this);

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
        card.setPadding(20, 16, 20, 16);
        card.setBackground(shape(Color.WHITE));

        TextView h = text(heading, 19, navy);
        h.setTypeface(null, Typeface.BOLD);
        card.addView(h);

        TextView d = text(description, 14, Color.DKGRAY);
        card.addView(d);

        LinearLayout.LayoutParams params =
            new LinearLayout.LayoutParams(-1, 100);
        params.setMargins(0, 14, 0, 0);
        root.addView(card, params);
    }
}
