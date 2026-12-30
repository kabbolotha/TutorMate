package com.tutormate.teacher;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.widget.*;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class ManageActivity extends Activity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        boolean attendance = "attendance".equals(getIntent().getStringExtra("mode"));
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());

        ScrollView scroll = new ScrollView(this);
        scroll.setFitsSystemWindows(true);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(32, 40, 32, 40);
        scroll.addView(box);
        setContentView(scroll);

        TextView title = new TextView(this);
        title.setText(attendance ? "Attendance " + today + "\nTick = present" : "Results\nTap a student");
        title.setTextSize(22);
        box.addView(title);

        FirebaseFirestore.getInstance().collection("teachers")
            .document(FirebaseAuth.getInstance().getCurrentUser().getUid())
            .collection("students").orderBy("studentId").get()
            .addOnSuccessListener(this, snap -> {
                Map<DocumentReference, CheckBox> checks = new HashMap<>();
                for (DocumentSnapshot d : snap.getDocuments()) {
                    String name = d.getString("name") + " (Class " + d.getString("className")
                        + ", Roll " + d.getString("roll") + ")";
                    if (attendance) {
                        CheckBox c = new CheckBox(this);
                        c.setText(name);
                        c.setChecked(!"A".equals(d.getString("attendance." + today)));
                        checks.put(d.getReference(), c);
                        box.addView(c);
                    } else {
                        Button b = new Button(this);
                        b.setText(name);
                        b.setOnClickListener(v -> editMarks(d.getReference()));
                        box.addView(b);
                    }
                }
                if (attendance) {
                    Button save = new Button(this);
                    save.setText("SAVE ATTENDANCE");
                    box.addView(save);
                    save.setOnClickListener(v -> {
                        for (Map.Entry<DocumentReference, CheckBox> e : checks.entrySet())
                            e.getKey().update("attendance." + today, e.getValue().isChecked() ? "P" : "A")
                                .addOnFailureListener(x -> toast("Failed: " + x.getMessage()));
                        toast("Saved");
                        finish();
                    });
                }
            })
            .addOnFailureListener(this, e -> toast("Could not load: " + e.getMessage()));
    }

    private void editMarks(DocumentReference student) {
        student.get().addOnSuccessListener(this, d -> {
            EditText input = new EditText(this);
            input.setHint("Math half-yearly: 78/100");
            input.setMinLines(4);
            input.setText(d.getString("marks"));
            new AlertDialog.Builder(this).setTitle(d.getString("name")).setView(input)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", (a, w) -> student.update("marks", input.getText().toString().trim())
                    .addOnFailureListener(x -> toast("Failed: " + x.getMessage())))
                .show();
        });
    }

    private void toast(String s) {
        Toast.makeText(getApplicationContext(), s, Toast.LENGTH_LONG).show();
    }
}
