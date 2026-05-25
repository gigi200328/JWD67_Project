package com.spring.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.spring.model.DoctorBean;

@Repository
public class PatientPortalRepository {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private SpecialistRepository specialistRepo;

   
    public List<DoctorBean> searchDoctors(String name, Integer specialistId) {
    
        StringBuilder sql = new StringBuilder(
            "SELECT DISTINCT d.* FROM doctor d " +
            "LEFT JOIN doctor_specialist ds ON d.doctor_id = ds.doctor_id " +
            "WHERE (d.is_delete = 0 OR d.is_delete IS NULL OR d.is_delete = false) "
        );

        List<Object> params = new ArrayList<>();

        if (name != null && !name.trim().isEmpty()) {
            sql.append("AND LOWER(d.doctor_name) LIKE LOWER(?) ");
            params.add("%" + name.trim() + "%"); 
        }

        if (specialistId != null && specialistId > 0) {
            sql.append("AND ds.specialist_id = ? ");
            params.add(specialistId);
        }

        return jdbcTemplate.query(sql.toString(), (rs, rowNum) -> mapDoctor(rs), params.toArray());
    }

   
    public DoctorBean getDoctorDetail(int id) {
        String sql = "SELECT * FROM doctor WHERE doctor_id = ? AND (is_delete = 0 OR d.is_delete IS NULL OR d.is_delete = false)";
        try {
            return jdbcTemplate.queryForObject(sql, (rs, rowNum) -> mapDoctor(rs), id);
        } catch (Exception e) {
          
            return null; 
        }
    }

    
    private DoctorBean mapDoctor(ResultSet rs) throws SQLException {
        DoctorBean d = new DoctorBean();
        d.setDoctorId(rs.getInt("doctor_id"));
        d.setDoctorName(rs.getString("doctor_name"));
        d.setDoctorPhone(rs.getString("doctor_phone"));
        d.setDoctorEmail(rs.getString("doctor_email"));
        d.setDoctorAddress(rs.getString("doctor_address"));
        d.setExperienceYears(rs.getInt("experience_years"));
        d.setBio(rs.getString("bio"));
        d.setImages(rs.getString("images"));
        
       
        d.setSpecialists(specialistRepo.getSpecialistsByDoctorId(d.getDoctorId()));
        
        return d;
    }
}