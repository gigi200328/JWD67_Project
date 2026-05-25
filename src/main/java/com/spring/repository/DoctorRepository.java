package com.spring.repository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.spring.model.DoctorBean;

@Repository
public class DoctorRepository {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    // ၁။ Dashboard အတွက် ဆရာဝန်အရေအတွက်ကို ရေတွက်ရန်
    public int count() {
        String sql = "SELECT COUNT(*) FROM doctor WHERE is_delete = 0 OR is_delete IS NULL";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class);
        return (count != null) ? count : 0;
    }

    // ၂။ ဆရာဝန်အားလုံးကို ဆွဲထုတ်ရန် (Active ဖြစ်သူများသာ)
    public List<DoctorBean> getAllDoctors() {
      
        String sql = "SELECT d.*, h.hospital_name FROM doctor d " +
                     "LEFT JOIN hospital h ON d.hospital_id = h.hospital_id " +
                     "WHERE d.is_delete = 0 OR d.is_delete IS NULL ORDER BY d.doctor_id DESC";
        return jdbcTemplate.query(sql, (rs, rowNum) -> mapDoctor(rs));
    }

    // ၃။ ID ဖြင့် ဆရာဝန်တစ်ဦးကို ရှာရန်

    public DoctorBean getDoctorById(int id) {
       
        String sql = "SELECT d.*, h.hospital_name FROM doctor d " +
                     "LEFT JOIN hospital h ON d.hospital_id = h.hospital_id " +
                     "WHERE d.doctor_id = ?";
        try {
            return jdbcTemplate.queryForObject(sql, (rs, rowNum) -> mapDoctor(rs), id);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

public int saveDoctor(DoctorBean d, int adminId) { 
        
      
        String sql = "INSERT INTO doctor (doctor_name, doctor_phone, doctor_email, doctor_address, " +
                     "experience_years, bio, images, hospital_id, create_by, create_at, modify_by, modify_at, is_active, is_delete) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, NOW(), ?, NOW(), 1, 0)";
        
        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, d.getDoctorName());
            ps.setString(2, d.getDoctorPhone());
            ps.setString(3, d.getDoctorEmail());
            ps.setString(4, d.getDoctorAddress());
            ps.setInt(5, d.getExperienceYears());
            ps.setString(6, d.getBio());
            ps.setString(7, d.getImages());
            ps.setInt(8, d.getHospitalId());
            ps.setInt(9, adminId);
            ps.setInt(10, adminId); 
            return ps;
        }, keyHolder);

        return (keyHolder.getKey() != null) ? keyHolder.getKey().intValue() : 0;
    }

public void updateDoctor(DoctorBean d, int adminId) {
  
    String sql = "UPDATE doctor SET doctor_name=?, doctor_phone=?, doctor_email=?, doctor_address=?, " +
                 "experience_years=?, bio=?, images=?, hospital_id=?, modify_by=?, modify_at=NOW(), is_delete=0 " +
                 "WHERE doctor_id=?";
    
    jdbcTemplate.update(sql,
        d.getDoctorName(), 
        d.getDoctorPhone(), 
        d.getDoctorEmail(), 
        d.getDoctorAddress(),
        d.getExperienceYears(), 
        d.getBio(), 
        d.getImages(),
        d.getHospitalId(), 
        adminId,          
        d.getDoctorId()    
    );
}
    // ၆။ Specialist Mapping 
    @Transactional
    public void assignSpecialists(int doctorId, List<Integer> specialistIds) {
      
        jdbcTemplate.update("DELETE FROM doctor_specialist WHERE doctor_id = ?", doctorId);
        
        String sql = "INSERT INTO doctor_specialist (doctor_id, specialist_id) VALUES (?, ?)";
        if (specialistIds != null) {
            for (Integer specId : specialistIds) {
                jdbcTemplate.update(sql, doctorId, specId);
            }
        }
    }

    // ၇။ Soft Delete (ယာယီဖျက်သိမ်းခြင်း)
    public void softDeleteDoctor(int id) {
        jdbcTemplate.update("UPDATE doctor SET is_delete=1 WHERE doctor_id=?", id);
    }

    // ၈။ ဖျက်ထားသော ဆရာဝန်စာရင်းကို ကြည့်ရန်
    public List<DoctorBean> getDeletedDoctors() {
        String sql = "SELECT d.*, h.hospital_name FROM doctor d " +
                     "LEFT JOIN hospital h ON d.hospital_id = h.hospital_id " +
                     "WHERE d.is_delete = 1";
        return jdbcTemplate.query(sql, (rs, rowNum) -> mapDoctor(rs));
    }

    // ၉။ ဖျက်ထားသည်ကို ပြန်လည် ထည့်သွင်းရန်
    public void restoreDoctor(int id) {
        jdbcTemplate.update("UPDATE doctor SET is_delete=0 WHERE doctor_id=?", id);
    }

    // ၁၀။ RowMapper (Database Row ကို Java Object သို့ ပြောင်းလဲခြင်း)
    private DoctorBean mapDoctor(ResultSet rs) throws SQLException {
        DoctorBean d = new DoctorBean();
        d.setDoctorId(rs.getInt("doctor_id"));
        d.setDoctorName(rs.getString("doctor_name"));
        d.setHospitalId(rs.getInt("hospital_id"));
        d.setHospitalName(rs.getString("hospital_name"));
        d.setDoctorPhone(rs.getString("doctor_phone"));
        d.setDoctorEmail(rs.getString("doctor_email"));
        d.setDoctorAddress(rs.getString("doctor_address"));
        d.setExperienceYears(rs.getInt("experience_years"));
        d.setBio(rs.getString("bio"));
        d.setImages(rs.getString("images"));
        
        
        d.setIsActive(rs.getObject("is_active") != null ? rs.getInt("is_active") : 1);
        d.setIsDelete(rs.getObject("is_delete") != null ? rs.getInt("is_delete") : 0);
        
        return d;
    }
 // ၁။ Email အသစ် ဟုတ်မဟုတ် စစ်ဆေးရန် 
    public boolean isEmailExists(String email) {
        String sql = "SELECT COUNT(*) FROM doctor WHERE doctor_email = ? AND (is_delete = 0 OR is_delete IS NULL)";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, email);
        return count != null && count > 0;
    }


    public boolean isEmailExistsForUpdate(String email, int doctorId) {
        String sql = "SELECT COUNT(*) FROM doctor WHERE doctor_email = ? AND doctor_id != ? AND (is_delete = 0 OR is_delete IS NULL)";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, email, doctorId);
        return count != null && count > 0;
    }
 
    public boolean isPhoneExists(String phone) {
        String sql = "SELECT COUNT(*) FROM doctor WHERE doctor_phone = ? AND (is_delete = 0 OR is_delete IS NULL)";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, phone);
        return count != null && count > 0;
    }

   
    public boolean isPhoneExistsForUpdate(String phone, int doctorId) {
        String sql = "SELECT COUNT(*) FROM doctor WHERE doctor_phone = ? AND doctor_id != ? AND (is_delete = 0 OR is_delete IS NULL)";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, phone, doctorId);
        return count != null && count > 0;
    }
}