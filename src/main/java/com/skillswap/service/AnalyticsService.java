package com.skillswap.service;

import com.skillswap.model.*;
import java.util.*;
import java.util.stream.Collectors;

/** Database-backed application cache analytics using Streams, lambdas and maps. */
public class AnalyticsService {
 private final UserService users; private final SkillService skills; private final BookingService bookings; private final MatchingService matching;
 public AnalyticsService(UserService u, SkillService s, BookingService b, MatchingService m){users=u;skills=s;bookings=b;matching=m;}
 public String dashboard(){
  List<User> all=users.getAllUsers(); List<Student> students=users.getStudents(); List<Booking> bs=bookings.getAll();
  Map<BookingStatus,Long> status=bs.stream().collect(Collectors.groupingBy(Booking::getStatus,()->new EnumMap<>(BookingStatus.class),Collectors.counting()));
  Map<String,Long> dept=students.stream().collect(Collectors.groupingBy(x->safe(x.getDepartment()),TreeMap::new,Collectors.counting()));
  Map<String,Long> popular=skills.getAllSkills().stream().collect(Collectors.toMap(Skill::getName,x->(long)skills.getTeachEntries(x.getId()).size(),(a,b)->a,TreeMap::new));
  StringBuilder out=new StringBuilder("\n========== SKILLBRIDGE ANALYTICS ==========\n");
  out.append("Registered students: ").append(students.size()).append("\nTeachers: ").append(students.stream().filter(x->!skills.getUserSkills(x.getId()).stream().filter(y->y.getType()==SkillType.TEACH).toList().isEmpty()).count()).append("\nAvailable skills: ").append(skills.getAllSkills().size()).append("\nTotal bookings: ").append(bs.size()).append("\n");
  for(BookingStatus st:BookingStatus.values()) out.append(st).append(" bookings: ").append(status.getOrDefault(st,0L)).append("\n");
  out.append("\nPOPULAR SKILLS (teacher declarations)\n"); popular.entrySet().stream().sorted(Map.Entry.<String,Long>comparingByValue().reversed()).limit(5).forEach(e->out.append(e.getKey()).append(" : ").append(e.getValue()).append("\n"));
  out.append("\nTOP 5 TEACHERS\n").append(matching.topRatedTeachers(5).stream().map(x->x.getName()+" | "+x.ratingText()).collect(Collectors.joining("\n")));
  out.append("\n\nMOST ACTIVE LEARNERS\n"); bs.stream().collect(Collectors.groupingBy(Booking::getLearnerName,Collectors.counting())).entrySet().stream().sorted(Map.Entry.<String,Long>comparingByValue().reversed()).limit(5).forEach(e->out.append(e.getKey()).append(" : ").append(e.getValue()).append(" bookings\n"));
  out.append("\nDEPARTMENT-WISE STUDENTS\n"); dept.forEach((k,v)->out.append(k).append(" : ").append(v).append("\n")); return out.toString();
 }
 private String safe(String s){return s==null||s.isBlank()?"Not specified":s;}
}
