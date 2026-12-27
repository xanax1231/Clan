package ru.myclans.model;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

public final class Clan {

    private final String id;
    private String name;
    private String color;
    private UUID owner;
    private final Set<UUID> members;

    public Clan(String id, String name, String color, UUID owner, Set<UUID> members) {
        this.id = id;
        this.name = name;
        this.color = color;
        this.owner = owner;
        this.members = new LinkedHashSet<>(members);
        this.members.add(owner);
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getColor() { return color; }
    public UUID getOwner() { return owner; }
    public Set<UUID> getMembers() { return Collections.unmodifiableSet(members); }

    public void setName(String name) { this.name = name; }
    public void setColor(String color) { this.color = color; }
    public boolean addMember(UUID uuid) { return members.add(uuid); }
    public boolean removeMember(UUID uuid) { return members.remove(uuid); }
    public boolean isMember(UUID uuid) { return members.contains(uuid); }
    public void setOwner(UUID owner) {
        this.owner = owner;
        members.add(owner);
    }
}
