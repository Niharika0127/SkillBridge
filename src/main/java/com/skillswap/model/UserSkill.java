package com.skillswap.model;

/** Links a user to a skill as TEACH (with proficiency) or LEARN. Resolves the many-to-many relation. */
public class UserSkill {
    private int id;
    private final int userId;
    private final int skillId;
    private final String skillName;      // copied from the skills table for display
    private final SkillType type;
    private final Proficiency proficiency; // null for LEARN

    public UserSkill(int id, int userId, int skillId, String skillName, SkillType type, Proficiency proficiency) {
        this.id = id;
        this.userId = userId;
        this.skillId = skillId;
        this.skillName = skillName;
        this.type = type;
        this.proficiency = proficiency;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getUserId() { return userId; }
    public int getSkillId() { return skillId; }
    public String getSkillName() { return skillName; }
    public SkillType getType() { return type; }
    public Proficiency getProficiency() { return proficiency; }

    @Override
    public String toString() {
        return String.format("%-6s %-20s %s", type, skillName, proficiency == null ? "-" : proficiency.name());
    }
}
