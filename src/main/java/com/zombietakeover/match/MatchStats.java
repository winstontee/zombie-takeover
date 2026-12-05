package com.zombietakeover.match;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Who is on which team, and the kill leaderboard. Free of Minecraft types. */
public final class MatchStats {
    public record Entry(UUID id, String name, Team team, int kills, int deaths) {}

    private static final class Row {
        String name;
        Team team = Team.NONE;
        int kills, deaths;
        Row(String name) { this.name = name; }
    }

    private final Map<UUID, Row> rows = new LinkedHashMap<>();
    private int infections;
    private int zombiesDestroyed;
    private int cures;

    public void join(UUID id, String name) {
        rows.computeIfAbsent(id, k -> new Row(name)).name = name;
    }

    public Team team(UUID id) {
        Row r = rows.get(id);
        return r == null ? Team.NONE : r.team;
    }

    public void setTeam(UUID id, Team team) {
        Row r = rows.get(id);
        if (r != null) r.team = team;
    }

    /** Moves a human player to the zombies; false if they weren't a human player. */
    public boolean infect(UUID id) {
        Row r = rows.get(id);
        if (r == null || r.team != Team.HUMAN) return false;
        r.team = Team.ZOMBIE;
        return true;
    }

    /** Moves a zombie player back to the humans (an antidote); false if they weren't a zombie player. */
    public boolean cure(UUID id) {
        Row r = rows.get(id);
        if (r == null || r.team != Team.ZOMBIE) return false;
        r.team = Team.HUMAN;
        return true;
    }

    public void addKill(UUID id) { Row r = rows.get(id); if (r != null) r.kills++; }

    public void addDeath(UUID id) { Row r = rows.get(id); if (r != null) r.deaths++; }

    public void countInfection() { infections++; }

    public void countZombieDestroyed() { zombiesDestroyed++; }

    public void countCure() { cures++; }

    public int cures() { return cures; }

    public int infections() { return infections; }

    public int zombiesDestroyed() { return zombiesDestroyed; }

    /** Players who picked a side: most kills first, then fewest deaths, then name. */
    public List<Entry> leaderboard() {
        return rows.entrySet().stream()
                .filter(e -> e.getValue().team != Team.NONE)
                .map(e -> new Entry(e.getKey(), e.getValue().name, e.getValue().team, e.getValue().kills, e.getValue().deaths))
                .sorted(Comparator.comparingInt(Entry::kills).reversed()
                        .thenComparingInt(Entry::deaths)
                        .thenComparing(Entry::name, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    // --- persistence ---
    public List<Entry> all() {
        return rows.entrySet().stream()
                .map(e -> new Entry(e.getKey(), e.getValue().name, e.getValue().team, e.getValue().kills, e.getValue().deaths))
                .toList();
    }

    public void restore(List<Entry> entries, int infections, int zombiesDestroyed, int cures) {
        rows.clear();
        for (Entry e : entries) {
            Row r = new Row(e.name());
            r.team = e.team();
            r.kills = e.kills();
            r.deaths = e.deaths();
            rows.put(e.id(), r);
        }
        this.infections = infections;
        this.zombiesDestroyed = zombiesDestroyed;
        this.cures = cures;
    }
}
