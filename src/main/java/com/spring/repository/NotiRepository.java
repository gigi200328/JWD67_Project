package com.spring.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import com.spring.model.NotiBean;

@Repository
public class NotiRepository {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    // ၁။ Patient စာရင်းအားလုံးကို ဆွဲထုတ်ခြင်း (Admin side notification ပို့ရန်အတွက်)
    public List<NotiBean> getAllPatients() {
        String sql = "SELECT user_name, email FROM user WHERE role = 'ROLE_PATIENT' AND is_delete = 0";
        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            NotiBean bean = new NotiBean();
            bean.setName(rs.getString("user_name"));
            bean.setEmail(rs.getString("email"));
            return bean;
        });
    }

    // ၂။ Email နှင့် Name သုံးပြီး User ID ကို ရှာဖွေခြင်း
    public Long getUserIdByEmailAndName(String email, String name) {
        String sql = "SELECT user_id FROM user WHERE email = ? AND user_name = ? AND role = 'ROLE_PATIENT' AND is_delete = 0";
        try {
            return jdbcTemplate.queryForObject(sql, Long.class, email, name);
        } catch (EmptyResultDataAccessException e) {
            return null;
        }
    }

    // ၃။ Notification အသစ်သိမ်းဆည်းခြင်း (Title ပါဝင်သည်)
    public void saveNotificationDirect(Long userId, String title, String message, int adminId) {
        String sql = "INSERT INTO notification (user_id, title, message, is_read, is_delete, create_by, create_at, modify_by, modify_at) " +
                     "VALUES (?, ?, ?, 0, 0, ?, NOW(), ?, NOW())";
        jdbcTemplate.update(sql, userId, title, message, adminId, adminId);
    }

    // ၄။ User ID အလိုက် Notification list ကို ဆွဲထုတ်ခြင်း (User UI အတွက်)
    public List<NotiBean> findByUserId(Long userId) {
        String sql = "SELECT n.*, u.user_name FROM notification n " +
                     "JOIN user u ON n.user_id = u.user_id " +
                     "WHERE n.user_id = ? AND n.is_delete = 0 ORDER BY n.create_at DESC";
        return jdbcTemplate.query(sql, (rs, rowNum) -> mapRow(rs), userId);
    }

    // ၅။ Email အလိုက် Notification list ကို ဆွဲထုတ်ခြင်း
    public List<NotiBean> findByEmail(String email) {
        String sql = "SELECT n.*, u.user_name, u.email FROM notification n " +
                     "JOIN user u ON n.user_id = u.user_id " +
                     "WHERE u.email = ? AND n.is_delete = 0 " +
                     "ORDER BY n.is_read ASC, n.create_at DESC";
        
        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            NotiBean n = mapRow(rs);
            n.setEmail(rs.getString("email")); 
            n.setIsRead(rs.getInt("is_read"));
            return n;
        }, email);
    }

    // ၆။ Notification ကို ဖတ်ပြီးကြောင်း Status ပြောင်းခြင်း
    public void updateAsRead(String email) {
        String sql = "UPDATE notification n " +
                     "JOIN user u ON n.user_id = u.user_id " +
                     "SET n.is_read = 1 WHERE u.email = ?";
        jdbcTemplate.update(sql, email);
    }

    // ၇။ ပို့ထားသမျှ Notification အားလုံးကို ပြန်ကြည့်ခြင်း
    public List<NotiBean> getAllSentNotifications() {
        String sql = "SELECT n.*, u.user_name FROM notification n " +
                     "JOIN user u ON n.user_id = u.user_id " +
                     "ORDER BY n.create_at DESC";
        return jdbcTemplate.query(sql, (rs, rowNum) -> mapRow(rs));
    }

    // Bean mapping အတွက် Helper Method
    private NotiBean mapRow(ResultSet rs) throws SQLException {
        NotiBean n = new NotiBean();
        n.setName(rs.getString("user_name"));
        n.setTitle(rs.getString("title"));
        n.setMessage(rs.getString("message"));
        
        java.sql.Timestamp timestamp = rs.getTimestamp("create_at");
        if (timestamp != null) {
            n.setCreateAt(timestamp.toLocalDateTime());
        }
        return n;
    }
}