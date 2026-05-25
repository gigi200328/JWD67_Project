package com.spring.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import com.spring.model.TimeSlotBean;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.LocalTime;
import java.util.List;

@Repository
public class TimeSlotRepository {
    private final JdbcTemplate jdbcTemplate;

    public TimeSlotRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

  
    public List<LocalTime> findUnavailableTimes(Integer scheduleId) {
        String sql = "SELECT start_time FROM time_slot " +
                     "WHERE schedule_id = ? " +
                     "AND status IN ('BOOKED', 'PENDING', 'UNAVAILABLE') " +
                     "AND is_delete = 0";
        
        return jdbcTemplate.query(sql, 
            (rs, rowNum) -> rs.getObject("start_time", LocalTime.class), 
            scheduleId
        );
    }

   
    public int saveTimeSlot(Integer scheduleId, LocalTime start, LocalTime end, Integer adminId) {
        // Screenshot အရ create_by column ပါဝင်သောကြောင့် SQL တွင် ထည့်သွင်းထားပါသည်
        String sql = "INSERT INTO time_slot (schedule_id, start_time, end_time, status, create_by, is_delete) " +
                     "VALUES (?, ?, ?, 'AVAILABLE', ?, 0)";
        
        KeyHolder keyHolder = new GeneratedKeyHolder();
        
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setInt(1, scheduleId);
            ps.setObject(2, start);
            ps.setObject(3, end);
            ps.setInt(4, adminId);
            return ps;
        }, keyHolder);

        return (keyHolder.getKey() != null) ? keyHolder.getKey().intValue() : 0;
    }

    /**
     * Slot အများအပြားကို တစ်ခါတည်း batch save လုပ်ရန်
     */
    public void batchSaveTimeSlots(List<TimeSlotBean> slots) {
        String sql = "INSERT INTO time_slot (schedule_id, start_time, end_time, status, create_by, is_delete) " +
                     "VALUES (?, ?, ?, 'AVAILABLE', ?, 0)";
        
        jdbcTemplate.batchUpdate(sql, slots, slots.size(), (ps, slot) -> {
            ps.setInt(1, slot.getScheduleId());
            ps.setObject(2, slot.getStartTime()); 
            ps.setObject(3, slot.getEndTime());
            ps.setInt(4, slot.getCreateBy());
        });
    }

    /**
     * Slot status ကို update လုပ်ရန် (modify_by နှင့် modify_at ပါဝင်သည်)
     */
    public void updateSlotStatus(Integer slotId, String status, Integer adminId) {
      
        String sql = "UPDATE time_slot SET status = ?, modify_by = ?, modify_at = NOW() WHERE time_slot_id = ?";
        jdbcTemplate.update(sql, status, adminId, slotId);
    }

    public List<TimeSlotBean> findByScheduleId(int scheduleId) {
        String sql = "SELECT * FROM time_slot WHERE schedule_id = ? AND is_delete = 0";
        return jdbcTemplate.query(sql, new org.springframework.jdbc.core.BeanPropertyRowMapper<>(TimeSlotBean.class), scheduleId);
    }
}