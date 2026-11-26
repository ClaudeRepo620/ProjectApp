package com.projectapp;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** A single project with attributes, tasks, notes and a done/not-done status. */
public class Project {

    public static class Attribute {
        public String key;
        public String value;

        public Attribute(String key, String value) {
            this.key = key;
            this.value = value;
        }
    }

    public static class Task {
        public String text;
        public boolean done;

        public Task(String text, boolean done) {
            this.text = text;
            this.done = done;
        }
    }

    public static class Note {
        public String text;
        public long time;

        public Note(String text, long time) {
            this.text = text;
            this.time = time;
        }
    }

    public long id;
    public String name = "";
    public String description = "";
    public boolean done;
    public long created;
    public final List<Attribute> attributes = new ArrayList<>();
    public final List<Task> tasks = new ArrayList<>();
    public final List<Note> notes = new ArrayList<>();

    public int doneTaskCount() {
        int n = 0;
        for (Task t : tasks) if (t.done) n++;
        return n;
    }

    public JSONObject toJson() throws JSONException {
        JSONObject o = new JSONObject();
        o.put("id", id);
        o.put("name", name);
        o.put("description", description);
        o.put("done", done);
        o.put("created", created);

        JSONArray attrs = new JSONArray();
        for (Attribute a : attributes) {
            attrs.put(new JSONObject().put("key", a.key).put("value", a.value));
        }
        o.put("attributes", attrs);

        JSONArray ts = new JSONArray();
        for (Task t : tasks) {
            ts.put(new JSONObject().put("text", t.text).put("done", t.done));
        }
        o.put("tasks", ts);

        JSONArray ns = new JSONArray();
        for (Note n : notes) {
            ns.put(new JSONObject().put("text", n.text).put("time", n.time));
        }
        o.put("notes", ns);
        return o;
    }

    public static Project fromJson(JSONObject o) {
        Project p = new Project();
        p.id = o.optLong("id");
        p.name = o.optString("name", "");
        p.description = o.optString("description", "");
        p.done = o.optBoolean("done", false);
        p.created = o.optLong("created", System.currentTimeMillis());

        JSONArray attrs = o.optJSONArray("attributes");
        if (attrs != null) {
            for (int i = 0; i < attrs.length(); i++) {
                JSONObject a = attrs.optJSONObject(i);
                if (a != null) p.attributes.add(new Attribute(a.optString("key"), a.optString("value")));
            }
        }
        JSONArray ts = o.optJSONArray("tasks");
        if (ts != null) {
            for (int i = 0; i < ts.length(); i++) {
                JSONObject t = ts.optJSONObject(i);
                if (t != null) p.tasks.add(new Task(t.optString("text"), t.optBoolean("done")));
            }
        }
        JSONArray ns = o.optJSONArray("notes");
        if (ns != null) {
            for (int i = 0; i < ns.length(); i++) {
                JSONObject n = ns.optJSONObject(i);
                if (n != null) p.notes.add(new Note(n.optString("text"), n.optLong("time")));
            }
        }
        return p;
    }
}
