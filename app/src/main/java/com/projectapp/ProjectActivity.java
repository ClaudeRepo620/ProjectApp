package com.projectapp;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.text.format.DateFormat;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import java.util.Date;

/** Project detail screen: name, status, description, attributes, tasks and notes. */
public class ProjectActivity extends Activity {

    public static final String EXTRA_ID = "project_id";

    private Store store;
    private Project project;

    private LinearLayout attributesBox, tasksBox, notesBox;
    private TextView tasksHeader;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = Store.get(this);
        project = store.find(getIntent().getLongExtra(EXTRA_ID, -1));
        if (project == null) {
            finish();
            return;
        }
        if (getActionBar() != null) getActionBar().setDisplayHomeAsUpEnabled(true);
        updateTitle();

        ScrollView scroll = new ScrollView(this);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        int pad = Ui.dp(this, 16);
        content.setPadding(pad, pad, pad, Ui.dp(this, 48));
        scroll.addView(content);

        // Name
        EditText name = new EditText(this);
        name.setText(project.name);
        name.setHint("Project name");
        name.setTextSize(22);
        name.setSingleLine(true);
        name.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        name.addTextChangedListener(new SimpleWatcher(s -> {
            project.name = s;
            updateTitle();
            store.save();
        }));
        content.addView(name);

        // Status
        Switch status = new Switch(this);
        status.setText("Project done");
        status.setTextSize(16);
        status.setChecked(project.done);
        status.setPadding(Ui.dp(this, 4), Ui.dp(this, 12), Ui.dp(this, 4), Ui.dp(this, 12));
        status.setOnCheckedChangeListener((b, checked) -> {
            project.done = checked;
            store.save();
        });
        content.addView(status);

        // Description
        EditText desc = new EditText(this);
        desc.setText(project.description);
        desc.setHint("Description (optional)");
        desc.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        desc.setMinLines(2);
        desc.setGravity(Gravity.TOP | Gravity.START);
        desc.addTextChangedListener(new SimpleWatcher(s -> {
            project.description = s;
            store.save();
        }));
        content.addView(desc);

        // Attributes
        content.addView(sectionHeader("Attributes", "+ Add", v -> editAttribute(null)));
        attributesBox = vbox();
        content.addView(attributesBox);

        // Tasks
        LinearLayout taskHeaderRow = sectionHeader("Tasks", null, null);
        tasksHeader = (TextView) taskHeaderRow.getChildAt(0);
        content.addView(taskHeaderRow);
        tasksBox = vbox();
        content.addView(tasksBox);
        content.addView(taskInputRow());

        // Notes
        content.addView(sectionHeader("Notes", null, null));
        content.addView(noteInput());
        notesBox = vbox();
        content.addView(notesBox);

        setContentView(scroll);

        renderAttributes();
        renderTasks();
        renderNotes();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (project != null) store.save();
    }

    private void updateTitle() {
        setTitle(project.name.isEmpty() ? "Untitled project" : project.name);
    }

    // ---------- Menu ----------

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        menu.add(0, 1, 0, "Delete project");
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        if (item.getItemId() == 1) {
            new AlertDialog.Builder(this)
                    .setTitle("Delete project?")
                    .setMessage("This removes the project with all its tasks and notes.")
                    .setPositiveButton("Delete", (d, w) -> {
                        store.delete(project);
                        project = null;
                        finish();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    // ---------- Attributes ----------

    private void renderAttributes() {
        attributesBox.removeAllViews();
        if (project.attributes.isEmpty()) {
            attributesBox.addView(hint("e.g. Client: Acme, Due: 15 Dec, Priority: High"));
            return;
        }
        for (Project.Attribute a : project.attributes) {
            LinearLayout row = itemRow();
            TextView key = Ui.text(this, a.key, 15, Ui.MUTED, true);
            key.setPadding(0, 0, Ui.dp(this, 12), 0);
            row.addView(key, new LinearLayout.LayoutParams(Ui.dp(this, 110), -2));
            TextView value = Ui.text(this, a.value, 15, Ui.TEXT, false);
            row.addView(value, new LinearLayout.LayoutParams(0, -2, 1f));
            row.addView(deleteButton(v -> {
                project.attributes.remove(a);
                store.save();
                renderAttributes();
            }));
            row.setOnClickListener(v -> editAttribute(a));
            attributesBox.addView(row);
        }
    }

    private void editAttribute(Project.Attribute existing) {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        int p = Ui.dp(this, 20);
        form.setPadding(p, Ui.dp(this, 8), p, 0);
        EditText key = new EditText(this);
        key.setHint("Name (e.g. Priority)");
        key.setSingleLine(true);
        key.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        EditText value = new EditText(this);
        value.setHint("Value (e.g. High)");
        value.setSingleLine(true);
        value.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        if (existing != null) {
            key.setText(existing.key);
            value.setText(existing.value);
        }
        form.addView(key);
        form.addView(value);

        new AlertDialog.Builder(this)
                .setTitle(existing == null ? "Add attribute" : "Edit attribute")
                .setView(form)
                .setPositiveButton("Save", (d, w) -> {
                    String k = key.getText().toString().trim();
                    String v = value.getText().toString().trim();
                    if (k.isEmpty() && v.isEmpty()) return;
                    if (existing == null) {
                        project.attributes.add(new Project.Attribute(k, v));
                    } else {
                        existing.key = k;
                        existing.value = v;
                    }
                    store.save();
                    renderAttributes();
                })
                .setNegativeButton("Cancel", null)
                .show();
        key.requestFocus();
    }

    // ---------- Tasks ----------

    private void renderTasks() {
        tasksBox.removeAllViews();
        tasksHeader.setText(project.tasks.isEmpty() ? "Tasks"
                : "Tasks  (" + project.doneTaskCount() + "/" + project.tasks.size() + " done)");
        for (Project.Task t : project.tasks) {
            LinearLayout row = itemRow();
            row.setPadding(0, 0, 0, 0);
            CheckBox box = new CheckBox(this);
            box.setText(t.text);
            box.setTextSize(15);
            box.setChecked(t.done);
            styleTask(box, t.done);
            box.setOnCheckedChangeListener((b, checked) -> {
                t.done = checked;
                styleTask(box, checked);
                store.save();
                tasksHeader.setText("Tasks  (" + project.doneTaskCount() + "/" + project.tasks.size() + " done)");
            });
            box.setOnLongClickListener(v -> {
                editTask(t);
                return true;
            });
            row.addView(box, new LinearLayout.LayoutParams(0, -2, 1f));
            row.addView(deleteButton(v -> {
                project.tasks.remove(t);
                store.save();
                renderTasks();
            }));
            tasksBox.addView(row);
        }
    }

    private void styleTask(CheckBox box, boolean done) {
        box.setTextColor(done ? Ui.MUTED : Ui.TEXT);
        if (done) box.setPaintFlags(box.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
        else box.setPaintFlags(box.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG);
    }

    private View taskInputRow() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        EditText input = new EditText(this);
        input.setHint("New task");
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        input.setImeOptions(EditorInfo.IME_ACTION_DONE);
        row.addView(input, new LinearLayout.LayoutParams(0, -2, 1f));
        Button add = new Button(this);
        add.setText("Add");
        Runnable addTask = () -> {
            String text = input.getText().toString().trim();
            if (text.isEmpty()) return;
            project.tasks.add(new Project.Task(text, false));
            input.setText("");
            store.save();
            renderTasks();
        };
        add.setOnClickListener(v -> addTask.run());
        input.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                addTask.run();
                return true;
            }
            return false;
        });
        row.addView(add);
        return row;
    }

    private void editTask(Project.Task t) {
        EditText input = new EditText(this);
        input.setText(t.text);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        LinearLayout wrap = new LinearLayout(this);
        int p = Ui.dp(this, 20);
        wrap.setPadding(p, Ui.dp(this, 8), p, 0);
        wrap.addView(input, new LinearLayout.LayoutParams(-1, -2));
        new AlertDialog.Builder(this)
                .setTitle("Edit task")
                .setView(wrap)
                .setPositiveButton("Save", (d, w) -> {
                    String text = input.getText().toString().trim();
                    if (text.isEmpty()) return;
                    t.text = text;
                    store.save();
                    renderTasks();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ---------- Notes ----------

    private View noteInput() {
        LinearLayout box = vbox();
        EditText input = new EditText(this);
        input.setHint("Write a note…");
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        input.setMinLines(2);
        input.setGravity(Gravity.TOP | Gravity.START);
        box.addView(input);
        Button add = new Button(this);
        add.setText("Add note");
        add.setOnClickListener(v -> {
            String text = input.getText().toString().trim();
            if (text.isEmpty()) return;
            project.notes.add(0, new Project.Note(text, System.currentTimeMillis()));
            input.setText("");
            store.save();
            renderNotes();
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.gravity = Gravity.END;
        box.addView(add, lp);
        return box;
    }

    private void renderNotes() {
        notesBox.removeAllViews();
        java.text.DateFormat date = DateFormat.getMediumDateFormat(this);
        java.text.DateFormat time = DateFormat.getTimeFormat(this);
        for (Project.Note n : project.notes) {
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setBackgroundColor(Color.parseColor("#FFF8E1"));
            int p = Ui.dp(this, 12);
            card.setPadding(p, p, Ui.dp(this, 4), p);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.topMargin = Ui.dp(this, 8);
            card.setLayoutParams(lp);

            LinearLayout texts = vbox();
            Date d = new Date(n.time);
            texts.addView(Ui.text(this, date.format(d) + " · " + time.format(d), 12, Ui.MUTED, false));
            TextView body = Ui.text(this, n.text, 15, Ui.TEXT, false);
            body.setTextIsSelectable(true);
            texts.addView(body);
            card.addView(texts, new LinearLayout.LayoutParams(0, -2, 1f));
            card.addView(deleteButton(v -> new AlertDialog.Builder(this)
                    .setMessage("Delete this note?")
                    .setPositiveButton("Delete", (dlg, w) -> {
                        project.notes.remove(n);
                        store.save();
                        renderNotes();
                    })
                    .setNegativeButton("Cancel", null)
                    .show()));
            notesBox.addView(card);
        }
    }

    // ---------- View helpers ----------

    private LinearLayout sectionHeader(String title, String action, View.OnClickListener onAction) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, Ui.dp(this, 24), 0, Ui.dp(this, 4));
        TextView t = Ui.text(this, title, 18, Ui.ACCENT, true);
        row.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        if (action != null) {
            TextView a = Ui.text(this, action, 15, Ui.ACCENT, true);
            int p = Ui.dp(this, 8);
            a.setPadding(p, p, p, p);
            a.setOnClickListener(onAction);
            row.addView(a);
        }
        return row;
    }

    private LinearLayout vbox() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        return box;
    }

    private LinearLayout itemRow() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 6));
        row.setMinimumHeight(Ui.dp(this, 44));
        return row;
    }

    private TextView hint(String s) {
        TextView t = Ui.text(this, s, 14, Ui.MUTED, false);
        t.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 4));
        return t;
    }

    private ImageButton deleteButton(View.OnClickListener l) {
        ImageButton b = new ImageButton(this);
        b.setImageResource(android.R.drawable.ic_menu_delete);
        b.setBackgroundColor(Color.TRANSPARENT);
        b.setContentDescription("Delete");
        b.setAlpha(0.6f);
        b.setOnClickListener(l);
        return b;
    }

    /** TextWatcher that only cares about the final text. */
    private static class SimpleWatcher implements TextWatcher {
        interface OnText { void on(String s); }
        private final OnText cb;
        SimpleWatcher(OnText cb) { this.cb = cb; }
        @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
        @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
        @Override public void afterTextChanged(Editable s) { cb.on(s.toString()); }
    }
}
