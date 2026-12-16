package com.skillswap.main;
import com.skillswap.model.*;
import java.time.LocalDateTime;
public class DemoSmokeTest {
    public static void main(String[] a) throws Exception {
        String which = a[0];
        ServiceRulesTest.FUserDAO ud = new ServiceRulesTest.FUserDAO(); ServiceRulesTest.FSkillDAO sd = new ServiceRulesTest.FSkillDAO();
        AppContext ctx = new AppContext(ud, sd, new ServiceRulesTest.FBookingDAO(), new ServiceRulesTest.FReviewDAO(), new com.skillswap.dao.MessageDAO());
        DemoRunner demo = new DemoRunner(ctx);
        if (which.equals("mt")) { demo.runMultithreadingDemo(); return; }
        Student asha = ctx.userService.registerStudent("Asha","asha@college.edu","pass123","CSE","");
        Student rohan = ctx.userService.registerStudent("Rohan","rohan@college.edu","pass123","AIML","");
        Student meera = ctx.userService.registerStudent("Meera","meera@college.edu","pass123","ECE","");
        Student dev = ctx.userService.registerStudent("Dev","dev@college.edu","pass123","IT","");
        Student priya = ctx.userService.registerStudent("Priya","priya@college.edu","pass123","CSE","");
        Skill j = ctx.skillService.addSkill("Java","Programming"), p = ctx.skillService.addSkill("Python","Programming"), s = ctx.skillService.addSkill("SQL","Databases");
        ctx.skillService.declareSkill(asha.getId(), j, SkillType.TEACH, Proficiency.ADVANCED);
        ctx.skillService.declareSkill(dev.getId(), p, SkillType.TEACH, Proficiency.INTERMEDIATE);
        ctx.skillService.declareSkill(priya.getId(), s, SkillType.TEACH, Proficiency.ADVANCED);
        ctx.skillService.declareSkill(dev.getId(), j, SkillType.TEACH, Proficiency.BEGINNER);
        demo.runProducerConsumerDemo();
    }
}
