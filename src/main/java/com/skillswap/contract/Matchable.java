package com.skillswap.contract;

import com.skillswap.model.Skill;
import com.skillswap.model.Student;
import java.util.List;

/**
 * Matching CONTRACT (interface = abstraction). Anything that can find teachers for a skill
 * implements it; MatchingService is the implementation. (Package is "contract" because
 * "interface" is a reserved word and cannot be used as a Java package name.)
 */
public interface Matchable {
    /** @return students who teach the given skill, best-rated first. */
    List<Student> findTeachers(Skill skill);
}
