//package com.spring.repository;
//
//import java.sql.ResultSet;
//import java.sql.SQLException;
//import org.springframework.jdbc.core.RowMapper;
//import com.spring.model.AppointmentBean;
//import com.spring.model.UserBean;
//
//// Appointment Mapping
//class AppointmentRowMapper implements RowMapper<AppointmentBean> {
//    @Override
//    public AppointmentBean mapRow(ResultSet rs, int rowNum) throws SQLException {
//        AppointmentBean bean = new AppointmentBean();
//        bean.setAppointmentId(rs.getInt("appointment_id"));
//        bean.setAppointmentDate(rs.getString("appointment_date"));
//        bean.setStatus(rs.getString("status"));
//        try {
//            bean.setPatientName(rs.getString("patientName"));
//            bean.setDoctorName(rs.getString("doctorName"));
//            bean.setPhone(rs.getString("phone"));
//            bean.setHospitalName(rs.getString("hospitalName")); 
//        } catch (SQLException e) { }
//        return bean;
//    }
//}
//
//// User Mapping (LocalDate support ပါဝင်သည်)
//class UserRowMapper implements RowMapper<UserBean> {
//    @Override
//    public UserBean mapRow(ResultSet rs, int rowNum) throws SQLException {
//        UserBean user = new UserBean();
//        user.setUserId(rs.getInt("user_id"));
//        user.setUserName(rs.getString("user_name"));
//        user.setPhone(rs.getString("phone"));
//        user.setAddress(rs.getString("address"));
//        user.setGender(rs.getString("gender"));
//        
//        java.sql.Date dob = rs.getDate("date_of_birth");
//        if (dob != null) {
//            user.setDateOfBirth(dob.toLocalDate());
//        }
//        return user;
//    }
//}