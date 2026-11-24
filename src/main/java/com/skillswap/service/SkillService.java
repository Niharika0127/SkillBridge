package com.skillswap.service;

import com.skillswap.dao.SkillDAO;
import com.skillswap.exception.BusinessRuleException;
import com.skillswap.exception.DuplicateRecordException;
import com.skillswap.model.Proficiency;
import com.skillswap.model.Skill;
import com.skillswap.model.SkillType;
import com.skillswap.model.UserSkill;
import com.skillswap.util.InputValidator;

import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Skill catalogue and TEACH/LEARN declarations (collections cache + MySQL via SkillDAO). */
public class SkillService {
    private final SkillDAO skillDAO;
    private final List<Skill> skills = new ArrayList<>();
    private final Map<String, Skill> skillsByName = new HashMap<>();     // key = lower-case name
    private final Map<Integer, Skill> skillsById = new HashMap<>();
    private final List<UserSkill> userSkills = new ArrayList<>();

    public SkillService(SkillDAO skillDAO) {
        this.skillDAO = skillDAO;
    }

    public void loadFromDatabase() throws SQLException {
        skills.clear();
        skillsByName.clear();
        skillsById.clear();
        for (Skill s : skillDAO.findAllSkills()) {
            cache(s);
        }
        userSkills.clear();
        userSkills.addAll(skillDAO.findAllUserSkills());
    }

    private void cache(Skill s) {
        skills.add(s);
        skillsByName.put(s.getName().toLowerCase(), s);
        skillsById.put(Integer.valueOf(s.getId()), s);
    }

    public Skill addSkill(String name, String category) throws BusinessRuleException, DuplicateRecordException, SQLException {
        String n = InputValidator.normalizeSkillName(name);
        if (skillsByName.containsKey(n.toLowerCase())) {
            throw new DuplicateRecordException("Skill already exists: " + skillsByName.get(n.toLowerCase()).getName());
        }
        Skill skill = new Skill(0, n, InputValidator.normalizeCategory(category));
        try {
            skill.setId(skillDAO.insertSkill(skill));
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new DuplicateRecordException("Skill already exists (rejected by database): " + n);
        }
        cache(skill);
        return skill;
    }

    /** @return the skill or null when there is no skill with that name. */
    public Skill findByName(String name) {
        return name == null ? null : skillsByName.get(name.trim().toLowerCase());
    }

    public Skill findById(int id) {
        return skillsById.get(Integer.valueOf(id));
    }

    public List<Skill> getAllSkills() {
        return new ArrayList<>(skills);
    }

    /** A user can TEACH and LEARN the same skill, but not declare the same type twice. */
    public UserSkill declareSkill(int userId, Skill skill, SkillType type, Proficiency proficiency)
            throws DuplicateRecordException, SQLException {
        for (UserSkill existing : userSkills) {
            if (existing.getUserId() == userId && existing.getSkillId() == skill.getId() && existing.getType() == type) {
                throw new DuplicateRecordException("You already declared " + skill.getName() + " as " + type + ".");
            }
        }
        Proficiency level = (type == SkillType.TEACH) ? (proficiency == null ? Proficiency.BEGINNER : proficiency) : null;
        UserSkill us = new UserSkill(0, userId, skill.getId(), skill.getName(), type, level);
        try {
            us.setId(skillDAO.insertUserSkill(us));
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new DuplicateRecordException("You already declared " + skill.getName() + " as " + type + ".");
        }
        userSkills.add(us);
        return us;
    }

    public List<UserSkill> getUserSkills(int userId) {
        List<UserSkill> result = new ArrayList<>();
        for (UserSkill us : userSkills) {
            if (us.getUserId() == userId) {
                result.add(us);
            }
        }
        return result;
    }

    public List<UserSkill> getTeachEntries(int skillId) {
        List<UserSkill> result = new ArrayList<>();
        for (UserSkill us : userSkills) {
            if (us.getSkillId() == skillId && us.getType() == SkillType.TEACH) {
                result.add(us);
            }
        }
        return result;
    }

    public boolean teaches(int userId, int skillId) {
        for (UserSkill us : userSkills) {
            if (us.getUserId() == userId && us.getSkillId() == skillId && us.getType() == SkillType.TEACH) {
                return true;
            }
        }
        return false;
    }

    public boolean isTeacher(int userId) {
        for (UserSkill us : userSkills) {
            if (us.getUserId() == userId && us.getType() == SkillType.TEACH) {
                return true;
            }
        }
        return false;
    }

    public Proficiency proficiencyOf(int userId, int skillId) {
        for (UserSkill us : userSkills) {
            if (us.getUserId() == userId && us.getSkillId() == skillId && us.getType() == SkillType.TEACH) {
                return us.getProficiency();
            }
        }
        return null;
    }
}
