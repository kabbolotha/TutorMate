package com.tutormate.teacher;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.View;
import android.widget.*;

import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.*;

import java.util.*;

public class StudentsActivity extends Activity {

    static final String STUDENT_DOMAIN = "@tutormate.example";

    private final int navy = Color.rgb(24, 48, 82);
    private final int blue = Color.rgb(48, 105, 180);

    private static final String[] KEYS =
        {"name", "className", "roll", "guardian", "mobile", "address", "admissionDate"};
    private static final String[] LABELS =
        {"Student Name *", "Class", "Roll", "Guardian Name", "Mobile", "Address", "Admission Date"};

    private DocumentReference teacher;
    private ListenerRegistration listener;
    private final List<DocumentSnapshot> students = new ArrayList<>();
    private LinearLayout list;
    private TextView info;
    private String query = "";
    private boolean formOpen = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            finish();
            return;
        }
        teacher = FirebaseFirestore.getInstance()
            .collection("teachers").document(user.getUid());
        showList();
        listener = teacher.collection("students").orderBy("studentId")
            .addSnapshotListener((snap, error) -> {
                if (error != null) {
                    if (info != null) info.setText("Could not load: " + error.getMessage());
                    return;
                }
                students.clear();
                students.addAll(snap.getDocuments());
                if (!formOpen) render();
            });
    }

    @Override
    protected void onDestroy() {
        if (listener != null) listener.remove();
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        if (formOpen) showList();
        else super.onBackPressed();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private GradientDrawable shape(int color) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(dp(12));
        return bg;
    }

    private TextView text(String value, int size, int color) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        return t;
    }

    private Button button(String value, int color) {
        Button b = new Button(this);
        b.setText(value);
        b.setTextColor(Color.WHITE);
        b.setBackground(shape(color));
        return b;
    }

    private void add(LinearLayout parent, View child, int top) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, dp(top), 0, 0);
        parent.addView(child, p);
    }

    private LinearLayout page(String heading) {
        ScrollView scroll = new ScrollView(this);
        scroll.setFitsSystemWindows(true);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(Color.rgb(244, 247, 252));
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(20), dp(16), dp(20));
        TextView title = text(heading, 26, navy);
        title.setTypeface(null, Typeface.BOLD);
        box.addView(title);
        scroll.addView(box);
        setContentView(scroll);
        return box;
    }

    private void showList() {
        formOpen = false;
        LinearLayout box = page("Students");

        Button addNew = button("+ ADD STUDENT", navy);
        addNew.setOnClickListener(v -> showForm(null));
        add(box, addNew, 12);

        EditText search = new EditText(this);
        search.setHint("Search name, ID, class or mobile");
        search.setSingleLine(true);
        search.setText(query);
        search.setBackground(shape(Color.WHITE));
        search.setPadding(dp(14), dp(12), dp(14), dp(12));
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {}
            public void afterTextChanged(Editable s) {
                query = s.toString();
                render();
            }
        });
        add(box, search, 10);

        info = text("", 14, blue);
        add(box, info, 10);

        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        box.addView(list);
        render();
    }

    private String value(DocumentSnapshot d, String key) {
        String v = d.getString(key);
        return v == null ? "" : v;
    }

    private void render() {
        list.removeAllViews();
        String q = query.trim().toLowerCase(Locale.ROOT);
        int shown = 0;
        for (DocumentSnapshot d : students) {
            String all = (value(d, "studentId") + " " + value(d, "name") + " "
                + value(d, "className") + " " + value(d, "mobile")).toLowerCase(Locale.ROOT);
            if (!all.contains(q)) continue;
            shown++;

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(16), dp(14), dp(16), dp(14));
            card.setBackground(shape(Color.WHITE));

            TextView name = text(value(d, "name"), 18, navy);
            name.setTypeface(null, Typeface.BOLD);
            card.addView(name);
            card.addView(text(value(d, "studentId"), 14, blue));
            card.addView(text("Class: " + value(d, "className")
                + "   Roll: " + value(d, "roll"), 14, Color.DKGRAY));
            if (!value(d, "mobile").isEmpty())
                card.addView(text(value(d, "mobile"), 14, Color.DKGRAY));

            card.setOnClickListener(v -> showForm(d));
            add(list, card, 10);
        }
        info.setText(shown == 0 ? "No students found" : "Total: " + shown);
    }

    private void showForm(DocumentSnapshot student) {
        formOpen = true;
        LinearLayout box = page(student == null ? "Add Student" : "Edit Student");
        if (student != null) add(box, text(value(student, "studentId"), 16, blue), 4);

        EditText[] fields = new EditText[KEYS.length];
        for (int i = 0; i < KEYS.length; i++) {
            add(box, text(LABELS[i], 13, Color.DKGRAY), 12);
            EditText e = new EditText(this);
            e.setSingleLine(!KEYS[i].equals("address"));
            e.setBackground(shape(Color.WHITE));
            e.setPadding(dp(14), dp(12), dp(14), dp(12));
            if (KEYS[i].equals("roll")) e.setInputType(InputType.TYPE_CLASS_NUMBER);
            if (KEYS[i].equals("mobile")) e.setInputType(InputType.TYPE_CLASS_PHONE);
            if (student != null) e.setText(value(student, KEYS[i]));
            if (KEYS[i].equals("admissionDate")) {
                e.setFocusable(false);
                e.setOnClickListener(v -> pickDate(e));
            }
            fields[i] = e;
            add(box, e, 4);
        }

        Button save = button("SAVE", navy);
        add(box, save, 20);
        save.setOnClickListener(v -> {
            Map<String, Object> data = new HashMap<>();
            for (int i = 0; i < KEYS.length; i++)
                data.put(KEYS[i], fields[i].getText().toString().trim());
            if (((String) data.get("name")).isEmpty()) {
                fields[0].setError("Name is required");
                fields[0].requestFocus();
                return;
            }
            if (student == null) {
                create(data, save);
            } else {
                // Works offline too, so do not wait for the server
                student.getReference().update(data)
                    .addOnFailureListener(e -> toast("Save failed: " + e.getMessage()));
                showList();
            }
        });

        if (student != null) {
            Button account = button("CREATE LOGIN", blue);
            add(box, account, 10);
            account.setOnClickListener(v -> askPassword(student));

            Button delete = button("DELETE", Color.rgb(190, 45, 45));
            add(box, delete, 10);
            delete.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("Delete student?")
                .setMessage(value(student, "name") + " (" + value(student, "studentId") + ")")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) -> {
                    student.getReference().delete()
                        .addOnFailureListener(e -> toast("Delete failed: " + e.getMessage()));
                    showList();
                })
                .show());
        }

        Button back = new Button(this);
        back.setText("BACK");
        back.setOnClickListener(v -> showList());
        add(box, back, 10);
    }

    private void askPassword(DocumentSnapshot student) {
        EditText input = new EditText(this);
        input.setHint("Password (min 6)");
        new AlertDialog.Builder(this)
            .setTitle("Login for " + value(student, "studentId"))
            .setView(input)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Create", (dialog, which) -> {
                String password = input.getText().toString().trim();
                if (password.length() < 6) toast("Password needs 6 characters");
                else createLogin(student, password);
            })
            .show();
    }

    // A second Firebase app is used so the teacher stays signed in
    private void createLogin(DocumentSnapshot student, String password) {
        FirebaseApp second = null;
        for (FirebaseApp app : FirebaseApp.getApps(this))
            if (app.getName().equals("creator")) second = app;
        if (second == null)
            second = FirebaseApp.initializeApp(getApplicationContext(),
                FirebaseApp.getInstance().getOptions(), "creator");
        FirebaseAuth creator = FirebaseAuth.getInstance(second);
        String email = value(student, "studentId").toLowerCase(Locale.ROOT) + STUDENT_DOMAIN;

        creator.createUserWithEmailAndPassword(email, password)
            .addOnSuccessListener(result -> {
                Map<String, Object> link = new HashMap<>();
                link.put("teacherId", teacher.getId());
                link.put("studentDocId", student.getId());
                FirebaseFirestore.getInstance().collection("studentAccounts")
                    .document(result.getUser().getUid()).set(link)
                    .addOnSuccessListener(x -> toast("Login created"))
                    .addOnFailureListener(e -> toast("Link failed: " + e.getMessage()));
                creator.signOut();
            })
            .addOnFailureListener(e -> toast("Failed: " + e.getMessage()));
    }

    // The counter and the student are written together, so IDs never repeat
    private void create(Map<String, Object> data, Button save) {
        save.setEnabled(false);
        save.setText("SAVING...");
        DocumentReference student = teacher.collection("students").document();
        int year = Calendar.getInstance().get(Calendar.YEAR);
        FirebaseFirestore.getInstance().runTransaction(t -> {
            Long last = t.get(teacher).getLong("lastStudentNo");
            long next = (last == null ? 0 : last) + 1;
            String id = String.format(Locale.US, "TM-%d-%04d", year, next);
            Map<String, Object> record = new HashMap<>(data);
            record.put("studentId", id);
            record.put("createdAt", FieldValue.serverTimestamp());
            t.set(teacher, Collections.singletonMap("lastStudentNo", next), SetOptions.merge());
            t.set(student, record);
            return id;
        }).addOnSuccessListener(this, id -> {
            toast("Saved: " + id);
            showList();
        }).addOnFailureListener(this, e -> {
            save.setEnabled(true);
            save.setText("SAVE");
            toast("Save failed. Check internet. " + e.getMessage());
        });
    }

    private void pickDate(EditText target) {
        Calendar c = Calendar.getInstance();
        new DatePickerDialog(this, (picker, y, m, d) ->
            target.setText(String.format(Locale.US, "%02d/%02d/%d", d, m + 1, y)),
            c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void toast(String message) {
        Toast.makeText(getApplicationContext(), message, Toast.LENGTH_LONG).show();
    }
}
