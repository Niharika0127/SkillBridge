package com.skillswap.dao;

import com.skillswap.database.DBConnection;
import com.skillswap.model.Proficiency;
import com.skillswap.model.Skill;
import com.skillswap.model.SkillType;
import com.skillswap.model.UserSkill;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/** DAO for the skills table (catalogue) and the user_skills table (teach/learn declarations). */
public class SkillDAO {

    public int insertSkill(Skill skill) throws SQLException {
        String sql = "INSERT INTO skills (skill_name, category) VALUES (?, ?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, skill.getName());
            ps.setString(2, skill.getCategory());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
            throw new SQLException("No generated key returned for skill.");
        }
    }

    public List<Skill> findAllSkills() throws SQLException {
        List<Skill> skills = new ArrayList<>();
        String sql = "SELECT skill_id, skill_name, category FROM skills ORDER BY skill_name";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                skills.add(new Skill(rs.getInt("skill_id"), rs.getString("skill_name"), rs.getString("category")));
            }
        }
        return skills;
    }

    public int insertUserSkill(UserSkill us) throws SQLException {
        String sql = "INSERT INTO user_skills (user_id, skill_id, skill_type, proficiency) VALUES (?,?,?,?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, us.getUserId());
            ps.setInt(2, us.getSkillId());
            ps.setString(3, us.getType().name());
            if (us.getProficiency() == null) {
                ps.setNull(4, Types.VARCHAR);
            } else {
                ps.setString(4, us.getProficiency().name());
            }
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
            throw new SQLException("No generated key returned for user_skill.");
        }
    }

    public List<UserSkill> findAllUserSkills() throws SQLException {
        List<UserSkill> list = new ArrayList<>();
        String sql = "SELECT us.user_skill_id, us.user_id, us.skill_id, s.skill_name, us.skill_type, us.proficiency "
                   + "FROM user_skills us JOIN skills s ON us.skill_id = s.skill_id ORDER BY us.user_skill_id";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String prof = rs.getString("proficiency");
                list.add(new UserSkill(rs.getInt("user_skill_id"), rs.getInt("user_id"), rs.getInt("skill_id"),
                        rs.getString("skill_name"), SkillType.valueOf(rs.getString("skill_type")),
                        prof == null ? null : Proficiency.valueOf(prof)));
            }
        }
        return list;
    }
}
