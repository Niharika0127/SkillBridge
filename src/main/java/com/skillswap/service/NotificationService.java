package com.skillswap.service;

import com.skillswap.dao.NotificationDAO;
import java.sql.SQLException;
import java.util.List;

public class NotificationService {
    private final NotificationDAO dao;

    public NotificationService(NotificationDAO d) {
        dao = d;
    }

    public void send(int user, String type, String body) throws SQLException {
        dao.add(user, type, body);
    }

    public List<String> history(int user) throws SQLException {
        return dao.list(user);
    }

    public void markRead(int id, int user) throws SQLException {
        dao.markRead(id, user);
    }
}
