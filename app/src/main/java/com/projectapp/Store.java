package com.projectapp;

import android.content.Context;

import org.json.JSONArray;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/** Keeps all projects in memory and persists them to a JSON file in app-private storage. */
public class Store {

    private static Store instance;

    private final File file;
    public final List<Project> projects = new ArrayList<>();

    public static synchronized Store get(Context context) {
        if (instance == null) instance = new Store(context.getApplicationContext());
        return instance;
    }

    private Store(Context context) {
        file = new File(context.getFilesDir(), "projects.json");
        load();
    }

    private void load() {
        if (!file.exists()) return;
        try {
            String json = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
            JSONArray arr = new JSONArray(json);
            for (int i = 0; i < arr.length(); i++) {
                projects.add(Project.fromJson(arr.getJSONObject(i)));
            }
        } catch (Exception ignored) {
            // Corrupt or unreadable file: start with whatever loaded.
        }
    }

    public synchronized void save() {
        try {
            JSONArray arr = new JSONArray();
            for (Project p : projects) arr.put(p.toJson());
            File tmp = new File(file.getPath() + ".tmp");
            try (FileOutputStream out = new FileOutputStream(tmp)) {
                out.write(arr.toString().getBytes(StandardCharsets.UTF_8));
                out.getFD().sync();
            }
            if (!tmp.renameTo(file)) {
                try (FileOutputStream out = new FileOutputStream(file)) {
                    out.write(arr.toString().getBytes(StandardCharsets.UTF_8));
                }
                tmp.delete();
            }
        } catch (Exception ignored) {
        }
    }

    public Project find(long id) {
        for (Project p : projects) if (p.id == id) return p;
        return null;
    }

    public Project create(String name) {
        Project p = new Project();
        p.id = System.currentTimeMillis();
        while (find(p.id) != null) p.id++;
        p.name = name;
        p.created = System.currentTimeMillis();
        projects.add(0, p);
        save();
        return p;
    }

    public void delete(Project p) {
        projects.remove(p);
        save();
    }
}
