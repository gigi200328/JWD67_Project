package com.spring.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.PreparedStatement;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import com.spring.model.AppointmentBean;
import com.spring.model.UserBean;

@Repository
public class AppointmentRepository {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    // --- USER OPERATIONS ---
    public UserBean findUserByName(String name) {
        String sql = "SELECT `user_id`, `user_name`, `email`, `phone`, `address`, `gender`, `date_of_birth` " +
                     "FROM `user` WHERE `user_name` = ? AND `is_delete` = 0";
        try {
            return jdbcTemplate.queryForObject(sql, new UserRowMapper(), name);
        } catch (Exception e) {
            System.err.println("User fetch error: " + e.getMessage());
            return null;
        }
    }

    // --- PATIENT OPERATIONS ---
    public Integer findPatientByPhone(String phone) {
        String sql = "SELECT `patient_id` FROM `patient` WHERE `phone` = ? AND `is_delete` = 0 LIMIT 1";
        try {
            return jdbcTemplate.queryForObject(sql, Integer.class, phone);
        } catch (Exception e) {
            return null;
        }
    }

    public int savePatient(AppointmentBean appointment, Integer userId) {
        String sql = "INSERT INTO `patient` (`patient_name`, `phone`, `date_of_birth`, `gender`, `address`, `user_id`, " +
                     "`create_by`, `create_at`, `modify_by`, `modify_at`, `is_delete`) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, NOW(), ?, NOW(), 0)";
        
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, appointment.getPatientName());
            ps.setString(2, appointment.getPhone());
            ps.setString(3, appointment.getDateOfBirth());
            ps.setString(4, appointment.getGender());
            ps.setString(5, appointment.getAddress());
            ps.setInt(6, userId);
            ps.setInt(7, userId);
            ps.setInt(8, userId); 
            return ps;
        }, keyHolder);
        
        return (keyHolder.getKey() != null) ? keyHolder.getKey().intValue() : 0;
    }

    // --- APPOINTMENT OPERATIONS ---
    public void saveAppointment(int patientId, int doctorId, int hospitalId, String date, int slotId, int userId, String blood) {
        String sql = "INSERT INTO `appointment` (" +
                     "`patient_id`, `doctor_id`, `hospital_id`, `appointment_date`, `time_slot_id`, " +
                     "`user_id`, `blood_type`, `status`, `flag`, `patient_record_date`, " +
                     "`create_by`, `create_at`, `modify_by`, `modify_at`, `is_delete`" +
                     ") VALUES (?, ?, ?, ?, ?, ?, ?, 'PENDING', 0, NOW(), ?, NOW(), ?, NOW(), 0)";

        jdbcTemplate.update(sql, patientId, doctorId, hospitalId, date, slotId, userId, blood, userId, userId);
    }

    public AppointmentBean findById(int id) {
        String sql = "SELECT a.*, p.`patient_name` AS patientName, d.`doctor_name` AS doctorName, p.`phone`, h.`hospital_name` AS hospitalName " +
                     "FROM `appointment` a " +
                     "JOIN `patient` p ON a.`patient_id` = p.`patient_id` " +
                     "LEFT JOIN `doctor` d ON a.`doctor_id` = d.`doctor_id` " +
                     "LEFT JOIN `hospital` h ON a.`hospital_id` = h.`hospital_id` " +
                     "WHERE a.`appointment_id` = ? AND a.`is_delete` = 0";
        try {
            return jdbcTemplate.queryForObject(sql, new AppointmentRowMapper(), id);
        } catch (Exception e) {
            return null;
        }
    }

    public List<AppointmentBean> getAllAppointments() {
        String sql = "SELECT a.*, p.`patient_name` as patientName, d.`doctor_name` as doctorName, p.`phone`, h.`hospital_name` AS hospitalName " +
                     "FROM `appointment` a " +
                     "LEFT JOIN `patient` p ON a.`patient_id` = p.`patient_id` " +
                     "LEFT JOIN `doctor` d ON a.`doctor_id` = d.`doctor_id` " +
                     "LEFT JOIN `hospital` h ON a.`hospital_id` = h.`hospital_id` " +
                     "WHERE a.`is_delete` = 0 ORDER BY a.`appointment_id` DESC";
        return jdbcTemplate.query(sql, new AppointmentRowMapper());
    }

    public void updateStatus(int id, String status) {
        String sql = "UPDATE `appointment` SET `status` = ?, `modify_at` = NOW() WHERE `appointment_id` = ?";
        jdbcTemplate.update(sql, status, id);
    }

    public int countByStatus(String status) {
        String sql = "SELECT COUNT(*) FROM `appointment` WHERE `status` = ? AND `is_delete` = 0";
        try {
            Integer count = jdbcTemplate.queryForObject(sql, Integer.class, status);
            return (count != null) ? count : 0;
        } catch (Exception e) {
            return 0;
        }
    }

    // --- UPDATED METHOD ---
    public void update(AppointmentBean appointment) {
        String sql = "UPDATE `appointment` SET `appointment_date` = ?, `status` = ?, `modify_at` = NOW() WHERE `appointment_id` = ?";
        jdbcTemplate.update(sql, 
            appointment.getAppointmentDate(), 
            appointment.getStatus(), 
            appointment.getAppointmentId()
        );
    }
}

// --- ROW MAPPERS

class AppointmentRowMapper implements RowMapper<AppointmentBean> {
    @Override
    public AppointmentBean mapRow(ResultSet rs, int rowNum) throws SQLException {
        AppointmentBean bean = new AppointmentBean();
        bean.setAppointmentId(rs.getInt("appointment_id"));
        bean.setAppointmentDate(rs.getString("appointment_date"));
        bean.setStatus(rs.getString("status"));
        bean.setUserId(rs.getInt("user_id"));
        
        // [အရေးကြီးသည်] - ဒီနေရာမှာ Time Slot ID ကို ထည့်ပေးရပါမယ်
        bean.setTimeSlotId(rs.getInt("time_slot_id")); 

        try { bean.setPatientName(rs.getString("patientName")); } catch (SQLException e) { }
        try { bean.setDoctorName(rs.getString("doctorName")); } catch (SQLException e) { }
        try { bean.setPhone(rs.getString("phone")); } catch (SQLException e) { }
        try { bean.setHospitalName(rs.getString("hospitalName")); } catch (SQLException e) { }

        return bean;
    }
}
class UserRowMapper implements RowMapper<UserBean> {
    @Override
    public UserBean mapRow(ResultSet rs, int rowNum) throws SQLException {
        UserBean user = new UserBean();
        user.setUserId(rs.getInt("user_id"));
        user.setUserName(rs.getString("user_name"));
        user.setPhone(rs.getString("phone"));
        user.setAddress(rs.getString("address"));
        user.setGender(rs.getString("gender")); 
        
        java.sql.Date dob = rs.getDate("date_of_birth");
        if (dob != null) {
            user.setDateOfBirth(dob.toLocalDate());
        }
        return user;
    }
}