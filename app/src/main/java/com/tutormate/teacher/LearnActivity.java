package com.tutormate.teacher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.widget.*;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.*;
import java.util.*;

public class LearnActivity extends Activity {
    private DocumentReference teacher;
    private LinearLayout box, list;
    private String tid, mode, uid;
    private boolean isTeacher;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        tid = getIntent().getStringExtra("tid");
        mode = getIntent().getStringExtra("mode");
        isTeacher = getIntent().getBooleanExtra("teacher", false);
        uid = FirebaseAuth.getInstance().getCurrentUser().getUid();
        teacher = FirebaseFirestore.getInstance().collection("teachers").document(tid);

        ScrollView scroll = new ScrollView(this);
        scroll.setFitsSystemWindows(true);
        box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(32, 40, 32, 40);
        scroll.addView(box);
        setContentView(scroll);
        label(box, mode.toUpperCase(Locale.ROOT), 24);

        String quizId = getIntent().getStringExtra("quizId");
        if (quizId == null) showList();
        else if (isTeacher) showResults(quizId);
        else takeQuiz(quizId);
    }

    private TextView label(LinearLayout parent, String s, int size) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setPadding(0, 16, 0, 16);
        parent.addView(t);
        return t;
    }

    private Button button(String s) {
        Button b = new Button(this);
        b.setText(s);
        box.addView(b);
        return b;
    }

    private void toast(String s) {
        Toast.makeText(getApplicationContext(), s, Toast.LENGTH_LONG).show();
    }

    private void showList() {
        boolean quiz = mode.equals("quiz");
        if (isTeacher) button("+ ADD").setOnClickListener(v -> addDialog(quiz));
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        box.addView(list);
        Query q = quiz ? teacher.collection("quizzes")
            : teacher.collection("posts").whereEqualTo("type", mode);
        q.addSnapshotListener(this, (snap, error) -> {
            list.removeAllViews();
            if (error != null) { label(list, "Could not load: " + error.getMessage(), 16); return; }
            List<DocumentSnapshot> docs = new ArrayList<>();
            String mine = getIntent().getStringExtra("cls");
            for (DocumentSnapshot d : snap.getDocuments()) {
                String c = d.getString("className");
                if (isTeacher || c == null || c.isEmpty() || (mine != null && c.equalsIgnoreCase(mine.trim())))
                    docs.add(d);
            }
            if (docs.isEmpty()) label(list, "Nothing yet", 16);
            for (DocumentSnapshot d : docs) {
                String body = quiz ? "" : "\n" + d.getString("body");
                TextView t = label(list, "• " + d.getString("title") + body, 18);
                if (quiz) t.setOnClickListener(v -> startActivity(
                    new Intent(getIntent()).putExtra("quizId", d.getId())));
                if (isTeacher) t.setOnLongClickListener(v -> {
                    new AlertDialog.Builder(this).setTitle("Delete?")
                        .setPositiveButton("Delete", (a, b) -> d.getReference().delete())
                        .setNegativeButton("Cancel", null).show();
                    return true;
                });
            }
        });
    }

    private void addDialog(boolean quiz) {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        EditText title = new EditText(this);
        title.setHint("Title");
        EditText body = new EditText(this);
        body.setHint(quiz ? "One question per line:\nQuestion|A|B|C|D|answer letter" : "Details");
        body.setMinLines(4);
        body.setMaxLines(10);
        EditText cls = new EditText(this);
        cls.setHint("Class (empty = all classes)");
        form.addView(cls);
        form.addView(title);
        form.addView(body);
        new AlertDialog.Builder(this).setView(form)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save", (a, w) -> {
                String name = title.getText().toString().trim();
                String text = body.getText().toString().trim();
                if (name.isEmpty() || text.isEmpty()) { toast("Fill both fields"); return; }
                Map<String, Object> data = new HashMap<>();
                data.put("title", name);
                data.put("className", cls.getText().toString().trim());
                if (!quiz) {
                    data.put("type", mode);
                    data.put("body", text);
                    teacher.collection("posts").add(data);
                    return;
                }
                List<String> questions = new ArrayList<>();
                StringBuilder key = new StringBuilder();
                for (String line : text.split("\n")) {
                    if (line.trim().isEmpty()) continue;
                    String[] p = line.split("\\|");
                    String answer = p.length == 6 ? p[5].trim().toUpperCase(Locale.ROOT) : "";
                    if (!answer.matches("[ABCD]")) { toast("Not saved. Wrong line: " + line); return; }
                    questions.add(line.substring(0, line.lastIndexOf('|')));
                    key.append(answer);
                }
                data.put("questions", questions);
                DocumentReference ref = teacher.collection("quizzes").document();
                WriteBatch batch = teacher.getFirestore().batch();
                batch.set(ref, data);
                batch.set(teacher.collection("keys").document(ref.getId()),
                    Collections.singletonMap("key", key.toString()));
                batch.commit().addOnFailureListener(e -> toast("Failed: " + e.getMessage()));
            }).show();
    }

    private void takeQuiz(String quizId) {
        DocumentReference result = teacher.collection("results").document(quizId + "_" + uid);
        result.get().addOnSuccessListener(this, old -> {
            if (Boolean.TRUE.equals(old.getBoolean("done"))) {
                label(box, "Already submitted", 18);
                return;
            }
            teacher.collection("quizzes").document(quizId).get().addOnSuccessListener(this, quiz -> {
                List<?> questions = (List<?>) quiz.get("questions");
                char[] answers = new char[questions.size()];
                Arrays.fill(answers, '-');
                String saved = old.getString("answers");
                if (saved != null && saved.length() == answers.length) answers = saved.toCharArray();
                final char[] picked = answers;
                Map<String, Object> data = new HashMap<>();
                data.put("uid", uid);
                data.put("quizId", quizId);
                data.put("name", getIntent().getStringExtra("name"));
                data.put("done", false);
                data.put("answers", new String(picked));
                for (int i = 0; i < questions.size(); i++) {
                    String[] p = ((String) questions.get(i)).split("\\|");
                    label(box, (i + 1) + ". " + p[0], 18);
                    RadioGroup group = new RadioGroup(this);
                    for (int j = 0; j < 4; j++) {
                        RadioButton r = new RadioButton(this);
                        r.setText(p[j + 1]);
                        r.setId(j + 1);
                        group.addView(r);
                    }
                    if (picked[i] != '-') group.check(picked[i] - 'A' + 1);
                    final int n = i;
                    group.setOnCheckedChangeListener((g, id) -> {
                        picked[n] = (char) ('A' + id - 1);
                        data.put("answers", new String(picked));
                        result.set(data);
                    });
                    box.addView(group);
                }
                Button submit = button("SUBMIT");
                submit.setOnClickListener(v -> {
                    data.put("done", true);
                    result.set(data).addOnSuccessListener(this, x -> { toast("Submitted"); finish(); })
                        .addOnFailureListener(this, e -> toast("Failed: " + e.getMessage()));
                });
            });
        }).addOnFailureListener(this, e -> label(box, "Could not load: " + e.getMessage(), 16));
    }

    private void showResults(String quizId) {
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        box.addView(list);
        teacher.collection("keys").document(quizId).get().addOnSuccessListener(this, k -> {
            String key = k.getString("key");
            teacher.collection("results").whereEqualTo("quizId", quizId)
                .addSnapshotListener(this, (snap, error) -> {
                    if (error != null || key == null) return;
                    list.removeAllViews();
                    if (snap.isEmpty()) label(list, "No answers yet", 16);
                    for (DocumentSnapshot d : snap.getDocuments()) {
                        String a = d.getString("answers");
                        int score = 0;
                        for (int i = 0; i < key.length() && i < a.length(); i++)
                            if (a.charAt(i) == key.charAt(i)) score++;
                        label(list, d.getString("name") + "  " + score + "/" + key.length()
                            + (Boolean.TRUE.equals(d.getBoolean("done")) ? " (submitted)" : " (answering)")
                            + "\n" + a, 16);
                    }
                });
        });
    }
}
