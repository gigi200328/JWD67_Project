package com.spring.repository;

import com.spring.model.ScheduleBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.LocalTime;
import java.util.List;

@Repository
public class ScheduleRepository {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    public boolean checkDuplicate(int doctorId, String availableDay) {
      
        String sql = "SELECT COUNT(*) FROM schedule WHERE doctor_id = ? AND TRIM(available_day) = TRIM(?) AND is_delete = 0";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, doctorId, availableDay);
        return count != null && count > 0;
    }

  
    @Transactional
    public void saveScheduleAndSlots(ScheduleBean schedule) {
        long scheduleId;

    
        if (schedule.getScheduleId() != null && schedule.getScheduleId() > 0) {
            
            scheduleId = schedule.getScheduleId();
            String sqlUpdate = "UPDATE schedule SET doctor_id=?, available_day=?, hospital_id=?, start_time=?, end_time=?, modify_by=?, modify_at=NOW() WHERE schedule_id=?";
            jdbcTemplate.update(sqlUpdate, 
                schedule.getDoctorId(), schedule.getAvailableDay(), schedule.getHospitalId(),
                schedule.getStartTime().toString(), schedule.getEndTime().toString(),
                schedule.getModifyBy(), scheduleId);

            jdbcTemplate.update("DELETE FROM time_slot WHERE schedule_id = ?", scheduleId);
        } else {
            // --- INSERT CASE ---
            String sqlSchedule = "INSERT INTO schedule (doctor_id, available_day, hospital_id, start_time, end_time, create_by, create_at, modify_by, modify_at, is_delete) " +
                                 "VALUES (?, ?, ?, ?, ?, ?, NOW(), ?, NOW(), 0)";
            
            KeyHolder keyHolder = new GeneratedKeyHolder();
            jdbcTemplate.update(connection -> {
                PreparedStatement ps = connection.prepareStatement(sqlSchedule, Statement.RETURN_GENERATED_KEYS);
                ps.setInt(1, schedule.getDoctorId());
                ps.setString(2, schedule.getAvailableDay());
                ps.setInt(3, schedule.getHospitalId());
                ps.setString(4, schedule.getStartTime().toString());
                ps.setString(5, schedule.getEndTime().toString());
                ps.setInt(6, schedule.getCreateBy()); 
                ps.setInt(7, schedule.getModifyBy());
                return ps;
            }, keyHolder);

            scheduleId = keyHolder.getKey().longValue();
        }

        // --- GENERATE TIME SLOTS ---
        LocalTime current = schedule.getStartTime();
        LocalTime end = schedule.getEndTime();
        LocalTime lunchStart = LocalTime.of(12, 0);
        LocalTime lunchEnd = LocalTime.of(13, 0);

        while (current.isBefore(end)) {
            LocalTime nextSlot = current.plusMinutes(20);
            if (!((current.equals(lunchStart) || current.isAfter(lunchStart)) && current.isBefore(lunchEnd))) {
                if (nextSlot.isAfter(end)) break;

                String sqlSlot = "INSERT INTO time_slot (schedule_id, start_time, end_time, status, is_delete, create_by, create_at, modify_by, modify_at) " +
                                 "VALUES (?, ?, ?, 'AVAILABLE', 0, ?, NOW(), ?, NOW())";
                
                jdbcTemplate.update(sqlSlot, scheduleId, current.toString(), nextSlot.toString(), 
                                   schedule.getCreateBy(), schedule.getCreateBy());
            }
            current = nextSlot;
        }
    }
    
    public ScheduleBean getScheduleById(int id) {
        
        String sql = "SELECT s.*, h.hospital_name " +
                     "FROM schedule s " +
                     "JOIN hospital h ON s.hospital_id = h.hospital_id " +
                     "WHERE s.schedule_id = ? AND s.is_delete = 0";
        try {
            return jdbcTemplate.queryForObject(sql, new BeanPropertyRowMapper<>(ScheduleBean.class), id);
        } catch (Exception e) {
            return null;
        }
    }

 

    public List<ScheduleBean> getAllSchedules() {
        String sql = "SELECT s.*, d.doctor_name, h.hospital_name " +
                     "FROM schedule s " +
                     "JOIN doctor d ON s.doctor_id = d.doctor_id " +
                     "JOIN hospital h ON s.hospital_id = h.hospital_id " +
                     "WHERE s.is_delete = 0 ORDER BY s.schedule_id DESC";
        return jdbcTemplate.query(sql, new BeanPropertyRowMapper<>(ScheduleBean.class));
    }

    @Transactional
    public void deleteSchedule(int scheduleId) {
        int defaultAdminId = 1; 
        String sqlSlot = "UPDATE time_slot SET is_delete = 1, modify_by = ?, modify_at = NOW() WHERE schedule_id = ?";
        jdbcTemplate.update(sqlSlot, defaultAdminId, scheduleId);
        String sqlSchedule = "UPDATE schedule SET is_delete = 1, modify_by = ?, modify_at = NOW() WHERE schedule_id = ?";
        jdbcTemplate.update(sqlSchedule, defaultAdminId, scheduleId);
    }
 
    public ScheduleBean getScheduleByDoctorAndDay(int doctorId, String availableDay) {
        String sql = "SELECT s.*, h.hospital_name " +
                     "FROM schedule s " +
                     "JOIN hospital h ON s.hospital_id = h.hospital_id " +
                     "WHERE s.doctor_id = ? AND s.available_day = ? AND s.is_delete = 0";
        try {
            return jdbcTemplate.queryForObject(sql, new BeanPropertyRowMapper<>(ScheduleBean.class), doctorId, availableDay);
        } catch (Exception e) {
            return null;
        }
    }
    public boolean checkDuplicateWithHospital(int doctorId, String availableDay, int hospitalId) {
      
        String sql = "SELECT COUNT(*) FROM schedule WHERE doctor_id = ? AND TRIM(available_day) = TRIM(?) AND hospital_id = ? AND is_delete = 0";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, doctorId, availableDay, hospitalId);
        return count != null && count > 0;
    }
    
 
    public List<ScheduleBean> findSchedulesByDoctorAndDay(int doctorId, String availableDay) {
        String sql = "SELECT * FROM schedule WHERE doctor_id = ? AND available_day = ? AND is_delete = 0";
        return jdbcTemplate.query(sql, new BeanPropertyRowMapper<>(ScheduleBean.class), doctorId, availableDay);
    }
}