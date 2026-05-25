package com.spring.repository;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import com.spring.model.HospitalBean;

@Repository 
public class HospitalRepository {

    @Autowired
    private JdbcTemplate jdbcTemplate; 

  
    private final RowMapper<HospitalBean> rowMapper = (rs, rowNum) -> {
        HospitalBean h = new HospitalBean();
        h.setHospitalId(rs.getInt("hospital_id"));
        h.setHospitalName(rs.getString("hospital_name"));
        h.setAddress(rs.getString("address"));
        h.setPhone(rs.getString("phone"));
        h.setImageName(rs.getString("image_name"));
        h.setAvailability(rs.getString("availability"));
        h.setWebsite(rs.getString("website"));
        
       
        h.setCreateBy(rs.getString("create_by")); 

        java.sql.Timestamp createAt = rs.getTimestamp("create_at");
        if (createAt != null) {
            h.setCreateAt(createAt.toLocalDateTime());
        }
        return h;
    };

    public List<HospitalBean> findAll() {
        String sql = "SELECT * FROM hospital WHERE is_delete = 0 OR is_delete IS NULL ORDER BY hospital_id DESC";
        return jdbcTemplate.query(sql, rowMapper);
    }

    public HospitalBean findById(int id) { 
        String sql = "SELECT * FROM hospital WHERE hospital_id = ?";
        try {
            return jdbcTemplate.queryForObject(sql, rowMapper, id);
        } catch (Exception e) {
            return null;
        }
    }

    // --- SAVE (INSERT) ---
    public int save(HospitalBean h, int currentUserId) {
       
        String sql = "INSERT INTO hospital (hospital_name, website, address, phone, availability, image_name, create_by, create_at, is_delete) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, NOW(), 0)";
                     
        return jdbcTemplate.update(sql, 
                h.getHospitalName(), 
                h.getWebsite(), 
                h.getAddress(), 
                h.getPhone(), 
                h.getAvailability(), 
                h.getImageName(),
                currentUserId);
    }

    // --- UPDATE ---
    public int update(HospitalBean h, int currentUserId) {
      
        String sql = "UPDATE hospital SET hospital_name=?, website=?, address=?, phone=?, availability=?, image_name=?, modify_by=?, modify_at=NOW() " +
                     "WHERE hospital_id=?";
                     
        return jdbcTemplate.update(sql, 
                h.getHospitalName(), 
                h.getWebsite(), 
                h.getAddress(), 
                h.getPhone(), 
                h.getAvailability(), 
                h.getImageName(),
                currentUserId, 
                h.getHospitalId());
    }

    public int softDelete(int id) { 
        String sql = "UPDATE hospital SET is_delete = 1 WHERE hospital_id = ?";
        return jdbcTemplate.update(sql, id);
    }

    public List<HospitalBean> findAllDeleted() {
        String sql = "SELECT * FROM hospital WHERE is_delete = 1 ORDER BY hospital_id DESC";
        return jdbcTemplate.query(sql, rowMapper);
    }

    public int restore(int id) { 
        String sql = "UPDATE hospital SET is_delete = 0 WHERE hospital_id = ?";
        return jdbcTemplate.update(sql, id);
    }
}