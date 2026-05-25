package com.spring.repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import com.spring.model.PatientBean;

@Repository
public class PatientRepository {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    public void savePatientWithId(int userId, String name, String phone, String address, String dob, String gender) {
        
       
        String sql = "INSERT INTO patient (user_id, patient_name, phone, address, date_of_birth, gender, create_at, is_delete) " +
                     "VALUES (?, ?, ?, ?, ?, ?, NOW(), 0)";
        
    
        String finalDob = (dob == null || dob.isEmpty()) ? "1900-01-01" : dob;
        String finalGender = (gender == null || gender.isEmpty()) ? "Unknown" : gender;

        jdbcTemplate.update(sql, userId, name, phone, address, finalDob, finalGender);
    }

   
    public int savePatient(String name, String phone, String dob, String gender, String address) {
        
        String sql = "INSERT INTO patient (patient_name, phone, date_of_birth, gender, address, create_at, is_delete) " +
                     "VALUES (?, ?, ?, ?, ?, NOW(), 0)";
        
     
        String finalDob = (dob == null || dob.isEmpty()) ? "1900-01-01" : dob;
        
        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, name);
            ps.setString(2, phone);
            ps.setString(3, finalDob); 
            ps.setString(4, gender);
            ps.setString(5, address);
            return ps;
        }, keyHolder);

       
        Number key = keyHolder.getKey();
        return (key != null) ? key.intValue() : 0; 
    }
    public List<PatientBean> getPatientsByUserId(int userId) {
        String sql = "SELECT * FROM patient WHERE user_id = ? AND is_delete = 0";
        return jdbcTemplate.query(sql, new BeanPropertyRowMapper<>(PatientBean.class), userId);
    }
    public PatientBean findByName(String name, Integer userId) {
        String sql = "SELECT * FROM patient WHERE patient_name = ? AND user_id = ? LIMIT 1";
        try {
            return jdbcTemplate.queryForObject(sql, new BeanPropertyRowMapper<>(PatientBean.class), name, userId);
        } catch (Exception e) {
            return null;
        }
    }
}