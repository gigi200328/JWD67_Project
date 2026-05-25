package com.spring.repository;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import com.spring.model.ReviewBean;

@Repository
public class ReviewRepository {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    public List<ReviewBean> getAllReviews() {
        String sql = "SELECT r.*, d.doctor_name, h.hospital_name " + 
                     "FROM review r " +
                     "LEFT JOIN doctor d ON r.doctor_id = d.doctor_id " +
                     "LEFT JOIN hospital h ON r.hospital_id = h.hospital_id " +
                     "WHERE r.is_delete = 0 ORDER BY r.create_at DESC";

        return jdbcTemplate.query(sql, (rs, rowNum) -> mapRowToReview(rs));
    }

    public List<ReviewBean> getReviewsByDoctorId(int doctorId) {
        String sql = "SELECT r.*, d.doctor_name, h.hospital_name " + 
                     "FROM review r " +
                     "LEFT JOIN doctor d ON r.doctor_id = d.doctor_id " +
                     "LEFT JOIN hospital h ON r.hospital_id = h.hospital_id " +
                     "WHERE r.is_delete = 0 AND r.doctor_id = ? " +
                     "ORDER BY r.create_at DESC";

        return jdbcTemplate.query(sql, (rs, rowNum) -> mapRowToReview(rs), doctorId);
    }

    private ReviewBean mapRowToReview(java.sql.ResultSet rs) throws java.sql.SQLException {
        ReviewBean rb = new ReviewBean();
        rb.setReviewId(rs.getInt("review_id"));
        rb.setRating(rs.getInt("rating"));
        rb.setComment(rs.getString("comment"));
        rb.setPatientId(rs.getInt("patient_id"));
        rb.setUserId(rs.getInt("user_id"));
        rb.setDoctorId(rs.getInt("doctor_id"));
        rb.setHospitalId(rs.getInt("hospital_id"));
        rb.setDoctorName(rs.getString("doctor_name"));
        rb.setHospitalName(rs.getString("hospital_name"));
        rb.setStatus(rs.getString("status"));
        rb.setIsDelete(rs.getInt("is_delete"));

        rb.setCreateBy(rs.getObject("create_by") != null ? rs.getInt("create_by") : null);
        if (rs.getTimestamp("create_at") != null) {
            rb.setCreateAt(rs.getTimestamp("create_at").toLocalDateTime());
        }
        rb.setModifyBy(rs.getObject("modify_by") != null ? rs.getInt("modify_by") : null);
        if (rs.getTimestamp("modify_at") != null) {
            rb.setModifyAt(rs.getTimestamp("modify_at").toLocalDateTime());
        }
        
        return rb;
    }

    public int saveReview(ReviewBean review) {
       
        String sql = "INSERT INTO review (rating, comment, status, patient_id, doctor_id, user_id, hospital_id, create_by, create_at, review_date, modify_by, modify_at, is_delete) " +
                     "VALUES (?, ?, 'APPROVED', ?, ?, ?, ?, ?, NOW(), NOW(), ?, NOW(), 0)";
        
       
        Integer hId = (review.getHospitalId() == null || review.getHospitalId() == 0) ? null : review.getHospitalId();

        
        return jdbcTemplate.update(sql, 
            review.getRating(),    
            review.getComment(),   
            review.getPatientId(),  
            review.getDoctorId(),  
            review.getUserId(),     
            hId,                    
            review.getCreateBy(),  
            review.getModifyBy()   
        );
    }
    public int deleteReview(int id, Integer adminId) {
        String sql = "UPDATE review SET is_delete = 1, modify_by = ?, modify_at = NOW() WHERE review_id = ?";
        return jdbcTemplate.update(sql, adminId, id);
    }
}