package com.skillswap.concurrency;

import com.skillswap.model.Skill;
import com.skillswap.service.MatchingService;

import java.util.concurrent.Callable;

/**
 * A Callable (unlike Runnable) RETURNS a result and may throw checked exceptions.
 * The result is fetched later with Future.get().
 */
public class EligibleTeacherCountTask implements Callable<Integer> {
    private final MatchingService matchingService;
    private final Skill skill;

    public EligibleTeacherCountTask(MatchingService matchingService, Skill skill) {
        this.matchingService = matchingService;
        this.skill = skill;
    }

    @Override
    public Integer call() throws Exception {
        System.out.println("[" + Thread.currentThread().getName() + "] Counting eligible teachers for " + skill.getName());
        Thread.sleep(300);                                          // simulate a slower calculation
        return matchingService.findTeachers(skill).size();          // autoboxed to Integer
    }
}
