package com.skillswap.service;

import com.skillswap.contract.Matchable;
import com.skillswap.model.Proficiency;
import com.skillswap.model.Skill;
import com.skillswap.model.Student;
import com.skillswap.model.User;
import com.skillswap.model.UserSkill;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Finds and ranks teachers. Implements the Matchable interface. */
public class MatchingService implements Matchable {
    private final UserService userService;
    private final SkillService skillService;
    private final TeacherRatingComparator comparator = new TeacherRatingComparator();

    public MatchingService(UserService userService, SkillService skillService) {
        this.userService = userService;
        this.skillService = skillService;
    }

    @Override
    public List<Student> findTeachers(Skill skill) {
        List<Student> teachers = new ArrayList<>();
        for (UserSkill entry : skillService.getTeachEntries(skill.getId())) {
            User user = userService.findById(entry.getUserId());
            if (user instanceof Student) {
                teachers.add((Student) user);
            }
        }
        Collections.sort(teachers, comparator);           // rating DESC, then name
        return teachers;
    }

    public String proficiencyText(Student teacher, Skill skill) {
        Proficiency p = skillService.proficiencyOf(teacher.getId(), skill.getId());
        return p == null ? "-" : p.name();
    }

    /** Teachers (students who teach at least one skill) sorted by rating, limited to the first N. */
    public List<Student> topRatedTeachers(int limit) {
        List<Student> teachers = new ArrayList<>();
        for (Student s : userService.getStudents()) {
            if (skillService.isTeacher(s.getId())) {
                teachers.add(s);
            }
        }
        Collections.sort(teachers, comparator);
        return teachers.size() > limit ? new ArrayList<>(teachers.subList(0, limit)) : teachers;
    }

    public int countEligibleTeachers(Skill skill) {
        return findTeachers(skill).size();
    }
}
