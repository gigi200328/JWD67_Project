package com.spring.repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;
import com.spring.model.UserBean;
import com.spring.model.PatientBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class UserRepository {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    public UserBean findByUsername(String username) {
        String sql = "SELECT * FROM user WHERE user_name = ? AND is_delete = 0";
        try {
            return jdbcTemplate.queryForObject(sql, new BeanPropertyRowMapper<>(UserBean.class), username);
        } catch (EmptyResultDataAccessException e) {
            return null;
        }
    }

   
    @Transactional 
    public int save(PatientBean patient) {
      
        String userSql = "INSERT INTO user (user_name, email, phone, password, address, gender, date_of_birth, role, is_active, is_delete, created_at) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, 'ROLE_PATIENT', 1, 0, NOW())";

        String patientSql = "INSERT INTO patient (user_id, patient_name, phone, address, date_of_birth, gender, is_delete, create_at, create_by, modify_by, modify_at) " +
                           "VALUES (?, ?, ?, ?, ?, ?, 0, NOW(), ?, ?, NOW())";

        // Date formatting logic
        String dob = (patient.getDobYear() > 0 && patient.getDobMonth() > 0 && patient.getDobDay() > 0) 
                   ? String.format("%d-%02d-%02d", patient.getDobYear(), patient.getDobMonth(), patient.getDobDay()) 
                   : null; 

        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(userSql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, patient.getUserName());
            ps.setString(2, patient.getEmail());
            ps.setString(3, patient.getPhone());
            ps.setString(4, patient.getPassword());
            ps.setString(5, patient.getAddress());
            ps.setString(6, patient.getGender());     
            ps.setString(7, dob);                      
            return ps;
        }, keyHolder);

        Number key = keyHolder.getKey();
        int userId = (key != null) ? key.intValue() : 0;

        if (userId > 0) {
            Integer creatorId = (patient.getCreatedBy() == null || patient.getCreatedBy() == 0) 
                                ? userId : patient.getCreatedBy();

            // Audit columns update
            jdbcTemplate.update("UPDATE user SET created_by = ?, modify_by = ?, modify_at = NOW() WHERE user_id = ?", 
                                creatorId, creatorId, userId);

            // 2. patient table ထဲသို့ data သွင်းခြင်း
            jdbcTemplate.update(patientSql, 
                userId, 
                patient.getUserName(), 
                patient.getPhone(), 
                patient.getAddress(),
                dob,
                patient.getGender(),
                creatorId,
                creatorId
            );
        }
        return userId;
    }
    
    @Transactional
    public int updateUser(UserBean user) {
        
        String userSql = "UPDATE user SET user_name = ?, email = ?, phone = ?, address = ?, " +
                         "gender = ?, date_of_birth = ?, role = ?, " +
                         "modify_at = NOW(), modify_by = ? WHERE user_id = ? AND is_delete = 0";
        
        int userResult = jdbcTemplate.update(userSql, 
            user.getUserName(), 
            user.getEmail(), 
            user.getPhone(), 
            user.getAddress(), 
            user.getGender(),     
            user.getDateOfBirth(), 
            user.getRole(),
            user.getModifyBy(), 
            user.getUserId()   
        );

      
        String patientSql = "UPDATE patient SET patient_name = ?, phone = ?, address = ?, " +
                            "gender = ?, date_of_birth = ?, " +
                            "modify_at = NOW(), modify_by = ? WHERE user_id = ?";
        
        int patientResult = jdbcTemplate.update(patientSql,
            user.getUserName(),
            user.getPhone(),
            user.getAddress(),
            user.getGender(),     
            user.getDateOfBirth(),
            user.getModifyBy(), 
            user.getUserId()    
        );

        return userResult;
    }
    
    
    public List<UserBean> getUsersByRole(String role) {
        String sql = "SELECT * FROM user WHERE role = ? AND is_delete = 0";
        return jdbcTemplate.query(sql, new BeanPropertyRowMapper<>(UserBean.class), role);
    }

    public List<UserBean> getAllUsers() {
        String sql = "SELECT * FROM user WHERE is_delete = 0";
        return jdbcTemplate.query(sql, new BeanPropertyRowMapper<>(UserBean.class));
    }

    public UserBean getUserById(Long id) {
      
        String sql = "SELECT u.*, p.gender, p.date_of_birth as dob FROM user u " +
                     "LEFT JOIN patient p ON u.user_id = p.user_id " +
                     "WHERE u.user_id = ? AND u.is_delete = 0";
        try {
            return jdbcTemplate.queryForObject(sql, new BeanPropertyRowMapper<>(UserBean.class), id);
        } catch (EmptyResultDataAccessException e) {
            return null; 
        }
    }

    public int deleteById(int id) {
        String sql = "UPDATE user SET is_delete = 1 WHERE user_id = ?";
        return jdbcTemplate.update(sql, id);
    }

    public UserBean findByEmail(String email) {
        String sql = "SELECT * FROM user WHERE email = ? AND is_delete = 0";
        try {
            return jdbcTemplate.queryForObject(sql, new BeanPropertyRowMapper<>(UserBean.class), email);
        } catch (EmptyResultDataAccessException e) {
            return null; 
        }
    }
    public int countByRole(String role) {
        String sql = "SELECT COUNT(*) FROM user WHERE role = ? AND is_delete = 0";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, role);
        return (count != null) ? count : 0;
    }

    public int countSpecialists() {
        String sql = "SELECT COUNT(*) FROM user WHERE role = 'DOCTOR' AND specialization IS NOT NULL AND is_delete = 0"; 
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class);
        return (count != null) ? count : 0;
    }

    public boolean existsByEmail(String email) {
        String sql = "SELECT COUNT(*) FROM user WHERE email = ? AND is_delete = 0";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, email);
        return count != null && count > 0;
    }

    public boolean existsByPhone(String phone) {
        String sql = "SELECT COUNT(*) FROM user WHERE phone = ? AND is_delete = 0";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, phone);
        return count != null && count > 0;
    }
    public boolean existsByUserName(String userName) {
        String sql = "SELECT COUNT(*) FROM user WHERE user_name = ? AND is_delete = 0";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, userName);
        return count != null && count > 0;
    }
}