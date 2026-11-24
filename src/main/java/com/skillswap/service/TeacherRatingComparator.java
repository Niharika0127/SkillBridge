package com.skillswap.service;

import com.skillswap.model.Student;

import java.util.Comparator;

/** Comparator: highest rating first; equal ratings are ordered by name A-Z. */
public class TeacherRatingComparator implements Comparator<Student> {
    @Override
    public int compare(Student a, Student b) {
        int byRating = Double.compare(b.getAverageRating(), a.getAverageRating());   // b vs a => descending
        if (byRating != 0) {
            return byRating;
        }
        return a.getName().compareToIgnoreCase(b.getName());
    }
}
