package com.projectapp;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Paint;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** Project list screen. */
public class MainActivity extends Activity {

    private static final int FILTER_ALL = 0, FILTER_ACTIVE = 1, FILTER_DONE = 2;

    private Store store;
    private final List<Project> visible = new ArrayList<>();
    private int filter = FILTER_ALL;
    private Adapter adapter;
    private TextView emptyView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = Store.get(this);
        if (savedInstanceState != null) filter = savedInstanceState.getInt("filter", FILTER_ALL);

        FrameLayout root = new FrameLayout(this);

        ListView list = new ListView(this);
        list.setDivider(new android.graphics.drawable.ColorDrawable(Ui.DIVIDER));
        list.setDividerHeight(1);
        adapter = new Adapter();
        list.setAdapter(adapter);
        root.addView(list, new FrameLayout.LayoutParams(-1, -1));

        emptyView = Ui.text(this, "", 16, Ui.MUTED, false);
        emptyView.setGravity(Gravity.CENTER);
        int pad = Ui.dp(this, 32);
        emptyView.setPadding(pad, pad, pad, pad);
        root.addView(emptyView, new FrameLayout.LayoutParams(-1, -1));
        list.setEmptyView(emptyView);

        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("filter", filter);
    }

    private void refresh() {
        visible.clear();
        for (Project p : store.projects) {
            if (filter == FILTER_ACTIVE && p.done) continue;
            if (filter == FILTER_DONE && !p.done) continue;
            visible.add(p);
        }
        int total = store.projects.size();
        if (total == 0) {
            emptyView.setText("No projects yet.\nTap + NEW to add your first one.");
        } else {
            emptyView.setText(filter == FILTER_DONE ? "No finished projects." : "No active projects.");
        }
        String[] names = {"All", "Active", "Done"};
        setTitle("Projects · " + names[filter]);
        adapter.notifyDataSetChanged();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        menu.add(0, 1, 0, "+ New").setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
        menu.add(0, 10, 1, "Show all");
        menu.add(0, 11, 2, "Show active");
        menu.add(0, 12, 3, "Show done");
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        switch (item.getItemId()) {
            case 1: promptNewProject(); return true;
            case 10: filter = FILTER_ALL; refresh(); return true;
            case 11: filter = FILTER_ACTIVE; refresh(); return true;
            case 12: filter = FILTER_DONE; refresh(); return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void promptNewProject() {
        EditText input = new EditText(this);
        input.setHint("Project name");
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        input.setSingleLine(true);
        FrameLayout wrap = new FrameLayout(this);
        int p = Ui.dp(this, 20);
        wrap.setPadding(p, Ui.dp(this, 8), p, 0);
        wrap.addView(input);

        new AlertDialog.Builder(this)
                .setTitle("New project")
                .setView(wrap)
                .setPositiveButton("Create", (d, w) -> {
                    String name = input.getText().toString().trim();
                    if (name.isEmpty()) name = "Untitled project";
                    Project created = store.create(name);
                    openProject(created);
                })
                .setNegativeButton("Cancel", null)
                .show();
        input.requestFocus();
    }

    private void openProject(Project p) {
        Intent i = new Intent(this, ProjectActivity.class);
        i.putExtra(ProjectActivity.EXTRA_ID, p.id);
        startActivity(i);
    }

    private void confirmDelete(Project p) {
        new AlertDialog.Builder(this)
                .setTitle("Delete project?")
                .setMessage("\"" + p.name + "\" and all its tasks and notes will be removed.")
                .setPositiveButton("Delete", (d, w) -> {
                    store.delete(p);
                    refresh();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private class Adapter extends BaseAdapter {
        @Override public int getCount() { return visible.size(); }
        @Override public Object getItem(int i) { return visible.get(i); }
        @Override public long getItemId(int i) { return visible.get(i).id; }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            Project p = visible.get(position);

            LinearLayout row = new LinearLayout(MainActivity.this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            int pad = Ui.dp(MainActivity.this, 12);
            row.setPadding(pad, pad, Ui.dp(MainActivity.this, 16), pad);
            row.setMinimumHeight(Ui.dp(MainActivity.this, 64));

            CheckBox status = new CheckBox(MainActivity.this);
            status.setChecked(p.done);
            status.setFocusable(false);
            status.setOnClickListener(v -> {
                p.done = status.isChecked();
                store.save();
                refresh();
            });
            row.addView(status);

            LinearLayout texts = new LinearLayout(MainActivity.this);
            texts.setOrientation(LinearLayout.VERTICAL);
            texts.setPadding(Ui.dp(MainActivity.this, 8), 0, 0, 0);

            TextView title = Ui.text(MainActivity.this, p.name.isEmpty() ? "Untitled project" : p.name,
                    17, p.done ? Ui.MUTED : Ui.TEXT, true);
            if (p.done) title.setPaintFlags(title.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            texts.addView(title);

            StringBuilder sub = new StringBuilder();
            sub.append(p.done ? "Done" : "In progress");
            if (!p.tasks.isEmpty()) {
                sub.append(" · ").append(p.doneTaskCount()).append("/").append(p.tasks.size()).append(" tasks");
            }
            if (!p.notes.isEmpty()) {
                sub.append(" · ").append(p.notes.size()).append(p.notes.size() == 1 ? " note" : " notes");
            }
            TextView subtitle = Ui.text(MainActivity.this, sub.toString(), 13,
                    p.done ? Ui.DONE_GREEN : Ui.MUTED, false);
            texts.addView(subtitle);

            row.addView(texts, new LinearLayout.LayoutParams(0, -2, 1f));

            TextView chevron = Ui.text(MainActivity.this, "›", 24, Ui.MUTED, false);
            row.addView(chevron);

            row.setOnClickListener(v -> openProject(p));
            row.setOnLongClickListener(v -> {
                confirmDelete(p);
                return true;
            });
            row.setBackgroundResource(android.R.drawable.list_selector_background);
            return row;
        }
    }
}
