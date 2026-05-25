package com.spring.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.spring.model.SpecialistBean;

@Repository
public class SpecialistRepository {

    @Autowired
    private JdbcTemplate jdbcTemplate;

  
    public int count() {
        String sql = "SELECT COUNT(*) FROM specialist";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class);
        return (count != null) ? count : 0;
    }

    public List<SpecialistBean> getAllSpecialists() {
        String sql = "SELECT * FROM specialist ORDER BY specialist_name ASC";
        return jdbcTemplate.query(sql, (rs, rowNum) -> mapSpecialist(rs));
    }

    public void saveSpecialist(SpecialistBean s) {
        String sql = "INSERT INTO specialist (specialist_name) VALUES (?)";
        jdbcTemplate.update(sql, s.getSpecialistName());
    }

    public List<SpecialistBean> getSpecialistsByDoctorId(int doctorId) {
        String sql = "SELECT s.* FROM specialist s " +
                     "JOIN doctor_specialist ds ON s.specialist_id = ds.specialist_id " +
                     "WHERE ds.doctor_id = ?";
        return jdbcTemplate.query(sql, (rs, rowNum) -> mapSpecialist(rs), doctorId);
    }

    private SpecialistBean mapSpecialist(ResultSet rs) throws SQLException {
        SpecialistBean s = new SpecialistBean();
        s.setSpecialistId(rs.getInt("specialist_id"));
        s.setSpecialistName(rs.getString("specialist_name"));
        return s;
    }
}